package com.hanmaum.dn.mobile.core.network

import com.hanmaum.dn.mobile.BuildKonfig
import com.hanmaum.dn.mobile.core.domain.model.ApiErrorResponse
import com.hanmaum.dn.mobile.core.domain.repository.TokenStorage
import com.hanmaum.dn.mobile.core.security.MobileAuthConfig
import com.hanmaum.dn.mobile.core.security.accessTokenScope
import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.call.save
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.client.plugins.auth.*
import io.ktor.client.plugins.auth.providers.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.forms.submitForm
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow


@Serializable
private data class RefreshTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
)

/**
 * Forces Ktor's BearerAuthProvider to drop its cached BearerTokens so the next
 * outbound request re-invokes `loadTokens` and picks up whatever is currently
 * in TokenStorage. Call this right after writing fresh tokens (e.g. after a
 * successful login) to avoid the provider replaying stale tokens that were
 * cached at app startup.
 */
fun HttpClient.invalidateBearerCache() {
    authProviders
        .filterIsInstance<BearerAuthProvider>()
        .forEach { provider -> provider.clearToken() }
}

/**
 * Whether a request goes to the configured backend **origin**: same scheme,
 * host and port. Host alone is not enough — the same host over plain http or
 * on another port is a different server as far as the token is concerned.
 * A blank host means the relative-URL branch of defaultRequest is about to
 * rewrite it to the backend.
 */
internal fun isBackendOrigin(protocol: URLProtocol, host: String, port: Int, backend: Url): Boolean =
    host.isBlank() || (
        protocol.name.equals(backend.protocol.name, ignoreCase = true) &&
            host.equals(backend.host, ignoreCase = true) &&
            port == backend.port
        )

internal fun isBackendOrigin(url: Url, backend: Url): Boolean =
    isBackendOrigin(url.protocol, url.host, url.port, backend)

// A URLBuilder reports port 0 (DEFAULT_PORT) until one is set explicitly;
// Url already resolves that to the scheme's default.
internal fun isBackendOrigin(url: URLBuilder, backend: Url): Boolean =
    isBackendOrigin(
        url.protocol, url.host,
        if (url.port == DEFAULT_PORT) url.protocol.defaultPort else url.port,
        backend,
    )

/**
 * Whether the access token a request was sent with still belongs to the stored
 * session. A rotated token of the same member and realm counts; another member,
 * a cleared session, or a token without readable identity that is no longer the
 * stored one does not.
 */
internal fun sameSession(sentAccess: String?, storedAccess: String?): Boolean {
    if (sentAccess == null || storedAccess == null) return false
    if (sentAccess == storedAccess) return true
    val scope = accessTokenScope(sentAccess) ?: return false
    return scope == accessTokenScope(storedAccess)
}

/**
 * Whether the Keycloak bearer may ride along on this request.
 *
 * Scoped by **origin**, not by path: the app also talks to googleapis.com and S3,
 * and handing them a church access token both leaks it and breaks those APIs
 * (they reject a foreign Authorization header). Extracted from the plugin so
 * the rule can be tested without standing up a client.
 */
internal fun shouldSendBearer(isBackendOrigin: Boolean, requestPath: String): Boolean {
    val isAuthEndpoint = requestPath.contains("register") || requestPath.contains("openid-connect")
    return isBackendOrigin && !isAuthEndpoint
}

internal fun shouldSendBearer(url: Url, backend: Url): Boolean =
    shouldSendBearer(isBackendOrigin(url, backend), url.encodedPath)

internal fun shouldSendBearer(url: URLBuilder, backend: Url): Boolean =
    shouldSendBearer(isBackendOrigin(url, backend), url.encodedPath)

/**
 * Whether a call may appear in the INFO log (method, URL, status).
 *
 * Only backend calls, never Keycloak, the profile-image endpoint or the
 * device-token endpoints. Avatar images are fetched through this client from
 * the storage host with signed URLs, and `me/device-tokens/{token}` carries the
 * push token in the path. Header sanitising hides neither — so those are not
 * logged at all, nor are foreign hosts.
 */
internal fun shouldLogRequest(url: URLBuilder, backend: Url): Boolean =
    isBackendOrigin(url, backend) &&
        !url.encodedPath.contains("openid-connect") && !url.encodedPath.contains("profile-image") &&
        !url.encodedPath.contains("device-tokens")


/**
 * Fires when the backend answers a call outside the consents endpoints with 403 `CONSENT_REQUIRED`
 * (server#373), so the session can drop into the consent lock screen instead of a generic error.
 */
class ConsentRequiredSignal {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<Unit> = _events.asSharedFlow()
    internal fun emit() { _events.tryEmit(Unit) }
}

private val consentErrorJson = Json { ignoreUnknownKeys = true; isLenient = true }

internal fun isConsentRequiredCandidate(status: HttpStatusCode, url: Url, backend: Url): Boolean =
    status == HttpStatusCode.Forbidden && isBackendOrigin(url, backend) &&
        !url.encodedPath.contains("/consents") && !url.encodedPath.contains("openid-connect")

fun createHttpClient(
    tokenStorage: TokenStorage,
    engine: HttpClientEngine? = null,
    consentRequired: ConsentRequiredSignal = ConsentRequiredSignal(),
    requestLogger: Logger = Logger.DEFAULT,
): HttpClient {
    val clientConfig: HttpClientConfig<*>.() -> Unit = {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }

        install(Logging) {
            level = LogLevel.INFO
            logger = requestLogger
            sanitizeHeader { it == HttpHeaders.Authorization }
            filter { shouldLogRequest(it.url, Url(BuildKonfig.BACKEND_URL)) }
        }

        defaultRequest {
            if (url.host.isBlank()) {
                val originalPath = url.encodedPath.removePrefix("/")
                url.takeFrom(BuildKonfig.BACKEND_URL)
                url.encodedPath = "/api/v1/" + originalPath
            }
        }

        install(Auth) {
            reAuthorizeOnResponse { response ->
                response.status == HttpStatusCode.Unauthorized &&
                    shouldSendBearer(response.request.url, Url(BuildKonfig.BACKEND_URL))
            }
            bearer {
                loadTokens {
                    val access = tokenStorage.getAccessToken()
                    val refresh = tokenStorage.getRefreshToken()
                    if (access != null && refresh != null) BearerTokens(access, refresh)
                    else null
                }

                refreshTokens {
                    if (!shouldSendBearer(response.request.url, Url(BuildKonfig.BACKEND_URL))) return@refreshTokens null
                    val sentAccess = response.request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
                    val access = tokenStorage.getAccessToken()
                    val refreshToken = tokenStorage.getRefreshToken()
                        ?: return@refreshTokens null
                    // The request that got the 401 belongs to the session that sent it. If the
                    // member logged out or another account signed in since, that 401 is not
                    // ours to repair: refreshing would run — and retry the old request — as
                    // the new account.
                    if (!sameSession(sentAccess, access)) return@refreshTokens null
                    try {
                        val response = client.submitForm(
                            url = MobileAuthConfig.tokenEndpoint,
                            formParameters = parameters {
                                append("client_id", MobileAuthConfig.clientId)
                                append("grant_type", "refresh_token")
                                append("refresh_token", refreshToken)
                            }
                        ) { markAsRefreshTokenRequest() }
                        if (response.status == HttpStatusCode.OK) {
                            // Decode first, then swap: the check and both writes are one
                            // step in storage, so a logout or login cannot slip between them.
                            val tokens = response.body<RefreshTokenResponse>()
                            val applied = tokenStorage.replaceSessionIfUnchanged(
                                expectedAccess = access,
                                expectedRefresh = refreshToken,
                                access = tokens.accessToken,
                                refresh = tokens.refreshToken,
                            )
                            // Not applied: the session changed while the refresh was in flight.
                            // A late answer must neither restore nor overwrite it.
                            if (applied) BearerTokens(tokens.accessToken, tokens.refreshToken ?: refreshToken) else null
                        } else {
                            // Don't clear storage here — a transient refresh failure
                            // must not destroy tokens that were just saved by a
                            // concurrent login. Returning null lets the 401 surface
                            // to the caller, which decides whether to re-auth.
                            null
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        null
                    }
                }

                sendWithoutRequest { request ->
                    shouldSendBearer(request.url, Url(BuildKonfig.BACKEND_URL))
                }
            }
        }
    }
    return (if (engine == null) HttpClient(clientConfig) else HttpClient(engine, clientConfig)).apply {
        // sendWithoutRequest controls preemptive auth only. A foreign server can
        // challenge with WWW-Authenticate; strip again on every send/retry.
        plugin(HttpSend).intercept { request ->
            val backend = Url(BuildKonfig.BACKEND_URL)
            if (!shouldSendBearer(request.url, backend)) {
                request.headers.remove(HttpHeaders.Authorization)
            }
            val call = execute(request)
            if (!isConsentRequiredCandidate(call.response.status, call.request.url, backend)) {
                return@intercept call
            }
            // The body is a one-shot stream; save() lets the caller read it again after we peek at the code.
            val saved = call.save()
            val code = runCatching {
                consentErrorJson.decodeFromString<ApiErrorResponse>(saved.response.bodyAsText()).code
            }.getOrNull()
            if (code == "CONSENT_REQUIRED") consentRequired.emit()
            saved
        }
    }
}

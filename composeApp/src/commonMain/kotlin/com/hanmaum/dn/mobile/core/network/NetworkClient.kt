package com.hanmaum.dn.mobile.core.network

import com.hanmaum.dn.mobile.BuildKonfig
import com.hanmaum.dn.mobile.core.domain.model.ApiErrorResponse
import com.hanmaum.dn.mobile.core.domain.repository.TokenStorage
import com.hanmaum.dn.mobile.core.security.MobileAuthConfig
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
 * Only backend calls, never Keycloak, and never the profile-image endpoint.
 * Avatar images are fetched through this client from the storage host with
 * signed URLs, and header sanitising does not hide a URL query — so foreign
 * hosts are not logged at all.
 */
internal fun shouldLogRequest(url: URLBuilder, backend: Url): Boolean =
    isBackendOrigin(url, backend) &&
        !url.encodedPath.contains("openid-connect") && !url.encodedPath.contains("profile-image")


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
            logger = Logger.DEFAULT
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
                    val refreshToken = tokenStorage.getRefreshToken()
                        ?: return@refreshTokens null
                    try {
                        val response = client.submitForm(
                            url = MobileAuthConfig.tokenEndpoint,
                            formParameters = parameters {
                                append("client_id", MobileAuthConfig.clientId)
                                append("grant_type", "refresh_token")
                                append("refresh_token", refreshToken)
                            }
                        ) { markAsRefreshTokenRequest() }
                        if (tokenStorage.getRefreshToken() != refreshToken) {
                            // The session changed while the refresh was in flight: a
                            // logout cleared it or a new login replaced it. A late
                            // answer for the old token must not restore or overwrite it.
                            null
                        } else if (response.status == HttpStatusCode.OK) {
                            val tokens = response.body<RefreshTokenResponse>()
                            tokenStorage.saveAccessToken(tokens.accessToken)
                            tokens.refreshToken?.let { tokenStorage.saveRefreshToken(it) }
                            BearerTokens(tokens.accessToken, tokens.refreshToken ?: refreshToken)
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

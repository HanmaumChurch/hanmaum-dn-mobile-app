package com.hanmaum.dn.mobile.core.network

import com.hanmaum.dn.mobile.BuildKonfig
import com.hanmaum.dn.mobile.core.domain.repository.TokenStorage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.http.*
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.io.encoding.Base64
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class SessionTokens : TokenStorage {
    var access: String? = "access"
    var refresh: String? = "refresh"
    override fun saveAccessToken(token: String) { access = token }
    override fun getAccessToken() = access
    override fun saveRefreshToken(token: String?) { refresh = token }
    override fun getRefreshToken() = refresh
    override fun clear() { access = null; refresh = null }
}

class NetworkAuthTest {
    @Test fun foreignBearerChallengeNeverGetsSessionCredentials() = runTest {
        var requests = 0
        val client = createHttpClient(SessionTokens(), MockEngine { request ->
            requests++
            assertNull(request.headers[HttpHeaders.Authorization])
            respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))
        })
        assertEquals(HttpStatusCode.Unauthorized, client.get("https://foreign.example.org/private").status)
        client.close()
        assertEquals(1, requests)
    }

    @Test fun backend401RefreshesOnceAndRetriesWithRotatedAccess() = runTest {
        val tokens = SessionTokens()
        val bearers = mutableListOf<String?>()
        var refreshes = 0
        val client = createHttpClient(tokens, MockEngine { request ->
            if (request.url.encodedPath.contains("openid-connect")) {
                refreshes++
                assertNull(request.headers[HttpHeaders.Authorization])
                respond("""{"access_token":"new-access","refresh_token":"new-refresh"}""",
                    HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                bearers += request.headers[HttpHeaders.Authorization]
                if (bearers.size == 1) respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))
                else respond("", HttpStatusCode.OK)
            }
        })
        assertEquals(HttpStatusCode.OK, client.get("${BuildKonfig.BACKEND_URL}/api/v1/me").status)
        assertEquals(listOf<String?>("Bearer access", "Bearer new-access"), bearers)
        assertEquals(1, refreshes)
        assertEquals("new-refresh", tokens.refresh)
        client.close()
    }

    @Test fun backend403DoesNotRefresh() = runTest {
        var requests = 0
        val client = createHttpClient(SessionTokens(), MockEngine { request ->
            requests++
            assertEquals("Bearer access", request.headers[HttpHeaders.Authorization])
            respond("", HttpStatusCode.Forbidden)
        })
        assertEquals(HttpStatusCode.Forbidden, client.get("${BuildKonfig.BACKEND_URL}/api/v1/me").status)
        assertEquals(1, requests)
        client.close()
    }

    private suspend fun consentSignals(url: String, body: String): Pair<Int, String> {
        val signal = ConsentRequiredSignal()
        var fired = 0
        val collector = CoroutineScope(Dispatchers.Unconfined).launch { signal.events.collect { fired++ } }
        val client = createHttpClient(SessionTokens(), MockEngine {
            respond(body, HttpStatusCode.Forbidden, headersOf(HttpHeaders.ContentType, "application/json"))
        }, consentRequired = signal)
        val text = client.get(url).bodyAsText()
        client.close(); collector.cancel()
        return fired to text
    }

    @Test fun backend403ConsentRequiredSignalsAndKeepsTheBodyReadable() = runTest {
        val json = """{"code":"CONSENT_REQUIRED","message":"x"}"""
        val (fired, text) = consentSignals("${BuildKonfig.BACKEND_URL}/api/v1/events", json)
        assertEquals(1, fired)
        assertEquals(json, text)
    }

    @Test fun otherForbiddenCodesConsentEndpointsAndForeignHostsStaySilent() = runTest {
        val json = """{"code":"CONSENT_REQUIRED","message":"x"}"""
        assertEquals(0, consentSignals("${BuildKonfig.BACKEND_URL}/api/v1/events", """{"code":"FORBIDDEN"}""").first)
        assertEquals(0, consentSignals("${BuildKonfig.BACKEND_URL}/api/v1/members/me/consents", json).first)
        assertEquals(0, consentSignals("https://foreign.example.org/x", json).first)
    }

    @Test fun localLogoutDropsCachedBearerBeforeNextRequest() = runTest {
        val tokens = SessionTokens()
        val bearers = mutableListOf<String?>()
        val client = createHttpClient(tokens, MockEngine { request ->
            bearers += request.headers[HttpHeaders.Authorization]
            respond("", HttpStatusCode.OK)
        })
        client.get("${BuildKonfig.BACKEND_URL}/api/v1/me")
        tokens.clear()
        client.invalidateBearerCache()
        client.get("${BuildKonfig.BACKEND_URL}/api/v1/me")
        assertEquals(listOf("Bearer access", null), bearers)
        client.close()
    }

    @Test fun rejectedRefreshLeavesBackend401WithoutInfiniteRetry() = runTest {
        var refreshes = 0
        var apiRequests = 0
        val client = createHttpClient(SessionTokens(), MockEngine { request ->
            if (request.url.encodedPath.contains("openid-connect")) {
                refreshes++
                assertNull(request.headers[HttpHeaders.Authorization])
                respond("""{"error":"invalid_grant"}""", HttpStatusCode.BadRequest,
                    headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                apiRequests++
                respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))
            }
        })
        assertEquals(HttpStatusCode.Unauthorized, client.get("${BuildKonfig.BACKEND_URL}/api/v1/me").status)
        assertEquals(1, refreshes)
        assertEquals(1, apiRequests)
        client.close()
    }

    @Test fun redirectToForeignHostStripsTheBackendBearer() = runTest {
        val backendHost = Url(BuildKonfig.BACKEND_URL).host
        var foreignRequests = 0
        val client = createHttpClient(SessionTokens(), MockEngine { request ->
            if (request.url.host == backendHost) {
                assertEquals("Bearer access", request.headers[HttpHeaders.Authorization])
                respond("", HttpStatusCode.Found, headersOf(HttpHeaders.Location, "https://foreign.example.org/target"))
            } else {
                foreignRequests++
                assertNull(request.headers[HttpHeaders.Authorization])
                respond("", HttpStatusCode.OK)
            }
        })
        assertEquals(HttpStatusCode.OK, client.get("${BuildKonfig.BACKEND_URL}/api/v1/me").status)
        assertEquals(1, foreignRequests)
        client.close()
    }

    /** Holds the refresh response until the test has changed the session underneath it. */
    private fun lateRefreshClient(tokens: SessionTokens, release: CompletableDeferred<Unit>, started: CompletableDeferred<Unit>) =
        createHttpClient(tokens, MockEngine { request ->
            if (request.url.encodedPath.contains("openid-connect")) {
                started.complete(Unit)
                release.await()
                respond("""{"access_token":"late-access","refresh_token":"late-refresh"}""",
                    HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))
            }
        })

    @Test fun lateRefreshAfterLogoutDoesNotRestoreTheSession() = runTest {
        val tokens = SessionTokens()
        val release = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        val client = lateRefreshClient(tokens, release, started)
        val call = async { client.get("${BuildKonfig.BACKEND_URL}/api/v1/me").status }
        started.await()
        tokens.clear()
        release.complete(Unit)
        assertEquals(HttpStatusCode.Unauthorized, call.await())
        assertNull(tokens.access)
        assertNull(tokens.refresh)
        client.close()
    }

    @Test fun lateRefreshDoesNotOverwriteANewLogin() = runTest {
        val tokens = SessionTokens()
        val release = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        val client = lateRefreshClient(tokens, release, started)
        val call = async { client.get("${BuildKonfig.BACKEND_URL}/api/v1/me").status }
        started.await()
        tokens.saveAccessToken("fresh-login-access")
        tokens.saveRefreshToken("fresh-login-refresh")
        release.complete(Unit)
        call.await()
        assertEquals("fresh-login-access", tokens.access)
        assertEquals("fresh-login-refresh", tokens.refresh)
        client.close()
    }

    @Test fun backendHostOnAnotherSchemeOrPortNeverGetsTheBearer() = runTest {
        val backend = Url(BuildKonfig.BACKEND_URL)
        val otherScheme = if (backend.protocol == URLProtocol.HTTPS) "http" else "https"
        val seen = mutableMapOf<String, String?>()
        val client = createHttpClient(SessionTokens(), MockEngine { request ->
            seen[request.url.toString()] = request.headers[HttpHeaders.Authorization]
            respond("", HttpStatusCode.OK)
        })
        client.get("$otherScheme://${backend.host}:${backend.port}/api/v1/me")
        client.get("${backend.protocol.name}://${backend.host}:${backend.port + 1}/api/v1/me")
        client.get("${BuildKonfig.BACKEND_URL}/api/v1/me")
        assertEquals(3, seen.size)
        assertEquals(listOf<String?>(null, null, "Bearer access"), seen.values.toList())
        client.close()
    }

    @Test fun refreshFormIsNotReplayedToARedirectTarget() = runTest {
        var foreignRequests = 0
        val client = createHttpClient(SessionTokens(), MockEngine { request ->
            when {
                request.url.host == "foreign.example.org" -> { foreignRequests++; respond("", HttpStatusCode.OK) }
                request.url.encodedPath.contains("openid-connect") ->
                    respond("", HttpStatusCode.TemporaryRedirect, headersOf(HttpHeaders.Location, "https://foreign.example.org/token"))
                else -> respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))
            }
        })
        assertEquals(HttpStatusCode.Unauthorized, client.get("${BuildKonfig.BACKEND_URL}/api/v1/me").status)
        assertEquals(0, foreignRequests)
        client.close()
    }

    private fun jwt(subject: String, signature: String = "sig") =
        "h.${Base64.UrlSafe.encode("""{"sub":"$subject","iss":"https://auth.example/realms/dn"}""".encodeToByteArray()).trimEnd('=')}.$signature"

    @Test fun late401FromTheOldSessionNeverRefreshesOrRetriesWithTheNewLogin() = runTest {
        val sessionA = jwt("user-a")
        val sessionB = jwt("user-b")
        val tokens = SessionTokens().apply { access = sessionA; refresh = "refresh-a" }
        val release = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        val patches = mutableListOf<String?>()
        var refreshes = 0
        val client = createHttpClient(tokens, MockEngine { request ->
            if (request.url.encodedPath.contains("openid-connect")) {
                refreshes++
                respond("""{"access_token":"x","refresh_token":"y"}""", HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                patches += request.headers[HttpHeaders.Authorization]
                started.complete(Unit)
                release.await()
                respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))
            }
        })
        val call = async { client.patch("${BuildKonfig.BACKEND_URL}/api/v1/me").status }
        started.await()
        tokens.clear()
        tokens.saveAccessToken(sessionB)
        tokens.saveRefreshToken("refresh-b")
        client.invalidateBearerCache()
        release.complete(Unit)
        assertEquals(HttpStatusCode.Unauthorized, call.await())
        assertEquals(listOf<String?>("Bearer $sessionA"), patches)
        assertEquals(0, refreshes)
        assertEquals(sessionB, tokens.access)
        assertEquals("refresh-b", tokens.refresh)
        client.close()
    }

    @Test fun sessionChangeBetweenReadAndWriteNeverRestoresTheOldSessionAndNextRequestUsesTheNewBearer() = runTest {
        val sessionB = jwt("user-b")
        val tokens = SessionTokens()
        val release = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        val bearers = mutableListOf<String?>()
        val client = createHttpClient(tokens, MockEngine { request ->
            if (request.url.encodedPath.contains("openid-connect")) {
                started.complete(Unit)
                release.await()
                respond("""{"access_token":"late-access","refresh_token":"late-refresh"}""",
                    HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            } else {
                bearers += request.headers[HttpHeaders.Authorization]
                if (bearers.size == 1) respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))
                else respond("", HttpStatusCode.OK)
            }
        })
        val call = async { client.get("${BuildKonfig.BACKEND_URL}/api/v1/me").status }
        started.await()
        tokens.clear()
        tokens.saveAccessToken(sessionB)
        tokens.saveRefreshToken("refresh-b")
        client.invalidateBearerCache()
        release.complete(Unit)
        call.await()
        assertEquals(sessionB, tokens.access)
        assertEquals("refresh-b", tokens.refresh)
        client.get("${BuildKonfig.BACKEND_URL}/api/v1/me")
        assertEquals("Bearer $sessionB", bearers.last())
        client.close()
    }

    @Test fun sameSessionComparesTheSubjectNotTheRotatingToken() {
        val a1 = jwt("user-a", "one")
        val a2 = jwt("user-a", "two")
        assertTrue(sameSession(a1, a2))
        assertFalse(sameSession(a1, jwt("user-b")))
        assertTrue(sameSession("opaque", "opaque"))
        assertFalse(sameSession("opaque", "other"))
        assertFalse(sameSession(null, a1))
        assertFalse(sameSession(a1, null))
    }

    @Test fun deviceTokenNeverReachesTheRequestLog() = runTest {
        val lines = mutableListOf<String>()
        val recorder = object : Logger { override fun log(message: String) { lines += message } }
        val client = createHttpClient(SessionTokens(), MockEngine { respond("", HttpStatusCode.NoContent) }, requestLogger = recorder)
        client.delete("me/device-tokens/placeholder-device-token")
        client.get("me")
        assertTrue(lines.isNotEmpty())
        assertTrue(lines.none { it.contains("placeholder-device-token") })
        client.close()
    }
}

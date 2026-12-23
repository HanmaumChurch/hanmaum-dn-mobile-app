package com.hanmaum.dn.mobile.core.network

import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.encodedPath
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val BACKEND = Url("https://api.hanmaum-dn.de")

private fun absolute(url: String) = URLBuilder(url)
private fun relative(path: String) = URLBuilder().apply { encodedPath = path }

/**
 * The bearer plugin is origin-scoped on purpose. Widening it to a path check is
 * the mistake CLAUDE.md §6.4 names: the church token would then be attached to
 * Google Calendar and S3, which leaks it and breaks those calls outright.
 * Narrowing it to the host alone is not enough either: the same host over plain
 * http or on another port is a different server.
 */
class BearerScopeTest {

    @Test
    fun `the backend gets the token`() {
        assertTrue(shouldSendBearer(absolute("https://api.hanmaum-dn.de/api/v1/announcements"), BACKEND))
    }

    @Test
    fun `the backend host matches regardless of case`() {
        assertTrue(shouldSendBearer(absolute("https://API.Hanmaum-DN.de/api/v1/announcements"), BACKEND))
    }

    @Test
    fun `a relative url is still the backend`() {
        assertTrue(shouldSendBearer(relative("/announcements"), BACKEND))
    }

    @Test
    fun `the backend host over plain http never gets the token`() {
        assertFalse(shouldSendBearer(absolute("http://api.hanmaum-dn.de/api/v1/announcements"), BACKEND))
    }

    @Test
    fun `the backend host on another port never gets the token`() {
        assertFalse(shouldSendBearer(absolute("https://api.hanmaum-dn.de:8443/api/v1/announcements"), BACKEND))
    }

    @Test
    fun `a lookalike subdomain never gets the token`() {
        assertFalse(shouldSendBearer(absolute("https://api.hanmaum-dn.de.evil.example/api/v1/x"), BACKEND))
    }

    @Test
    fun `google calendar never gets the token`() {
        assertFalse(
            shouldSendBearer(absolute("https://www.googleapis.com/calendar/v3/calendars/x/events"), BACKEND),
        )
    }

    @Test
    fun `presigned s3 uploads never get the token`() {
        assertFalse(shouldSendBearer(absolute("https://hanmaum-dn.s3.eu-central-1.amazonaws.com/photos/1.jpg"), BACKEND))
    }

    @Test
    fun `keycloak never gets the token`() {
        assertFalse(
            shouldSendBearer(absolute("https://auth.hanmaum-dn.de/realms/dn/protocol/openid-connect/token"), BACKEND),
        )
    }

    @Test
    fun `registration on the backend stays unauthenticated`() {
        assertFalse(shouldSendBearer(absolute("https://api.hanmaum-dn.de/api/v1/members/register"), BACKEND))
    }
}

class RequestLoggingScopeTest {

    @Test
    fun backendCallsAreLogged() {
        assertTrue(shouldLogRequest(absolute("https://api.hanmaum-dn.de/api/v1/members/me"), BACKEND))
        assertTrue(shouldLogRequest(relative("/members/me"), BACKEND))
    }

    @Test
    fun signedStorageUrlsAreNeverLogged() {
        assertFalse(shouldLogRequest(absolute("https://fsn1.your-objectstorage.com/dn-profile/u1.jpg"), BACKEND))
    }

    @Test
    fun theBackendHostOnAnotherOriginIsNotLogged() {
        assertFalse(shouldLogRequest(absolute("http://api.hanmaum-dn.de/api/v1/members/me"), BACKEND))
    }

    @Test
    fun profileImageUploadsAndKeycloakAreNotLogged() {
        assertFalse(shouldLogRequest(absolute("https://api.hanmaum-dn.de/api/v1/members/me/profile-image"), BACKEND))
        assertFalse(
            shouldLogRequest(absolute("https://auth.hanmaum-dn.de/realms/dn/protocol/openid-connect/token"), BACKEND),
        )
    }

    @Test
    fun deviceTokenPathsAreNeverLogged() {
        assertFalse(shouldLogRequest(relative("/me/device-tokens/placeholder-device-token"), BACKEND))
        assertFalse(
            shouldLogRequest(absolute("https://api.hanmaum-dn.de/api/v1/me/device-tokens/placeholder-device-token"), BACKEND),
        )
    }
}

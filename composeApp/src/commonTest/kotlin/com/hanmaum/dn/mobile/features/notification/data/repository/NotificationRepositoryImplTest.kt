package com.hanmaum.dn.mobile.features.notification.data.repository

import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationType
import com.hanmaum.dn.mobile.features.notification.domain.model.UnreadStatus
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val testJson = Json { ignoreUnknownKeys = true }

private fun mockClient(
    responseJson: String,
    onRequest: ((HttpRequestData) -> Unit)? = null,
): HttpClient = HttpClient(MockEngine { request ->
    onRequest?.invoke(request)
    respond(
        content = responseJson,
        status = HttpStatusCode.OK,
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    )
}) {
    install(ContentNegotiation) { json(testJson) }
    defaultRequest {
        if (url.host.isBlank()) {
            val path = url.encodedPath.removePrefix("/")
            url.takeFrom("http://localhost")
            url.encodedPath = "/$path"
        }
    }
}

class NotificationRepositoryImplTest {

    @Test
    fun `reading either kind refreshes both unread flags even when Home is already open`() = runTest {
        for (releaseFirst in listOf(true, false)) {
            val remaining = mutableSetOf("release1", "release2", "other1", "other2")
            val client = HttpClient(MockEngine { request ->
                val path = request.url.encodedPath
                val data = when {
                    path.endsWith("/read") -> {
                        remaining.remove(path.substringBeforeLast("/").substringAfterLast("/"))
                        "null"
                    }
                    path.endsWith("/mark-seen") -> "null"
                    else -> {
                        assertEquals("/me/notifications/unread-status", path)
                        val release = remaining.any { it.startsWith("release") }
                        val other = remaining.any { it.startsWith("other") }
                        """{"hasUnreadReleaseNotes":$release,"hasUnreadOtherNotifications":$other}"""
                    }
                }
                respond("""{"success":true,"data":$data}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
            }) { install(ContentNegotiation) { json(testJson) } }
            val repo = NotificationRepositoryImpl(client)
            val states = repo.observeUnreadStatus().produceIn(backgroundScope)
            assertEquals(UnreadStatus(true, true), states.receive())
            repo.markAllSeen().getOrThrow()
            runCurrent()
            assertTrue(states.tryReceive().isFailure)
            val first = if (releaseFirst) "release" else "other"
            val second = if (releaseFirst) "other" else "release"
            repo.markRead("${first}1").getOrThrow()
            assertEquals(UnreadStatus(true, true), states.receive())
            repo.markRead("${first}2").getOrThrow()
            assertEquals(UnreadStatus(!releaseFirst, releaseFirst), states.receive())
            repo.markRead("${second}1").getOrThrow()
            assertEquals(UnreadStatus(!releaseFirst, releaseFirst), states.receive())
            repo.markRead("${second}2").getOrThrow()
            assertEquals(UnreadStatus(), states.receive())
            states.cancel()
            client.close()
        }
    }

    @Test
    fun `an older response cannot undo a read that finished during resume`() = runTest {
        val started = CompletableDeferred<Unit>()
        val resume = CompletableDeferred<Unit>()
        val client = HttpClient(MockEngine { request ->
            val data = when {
                request.url.encodedPath.endsWith("/read-all") -> "null"
                !started.isCompleted -> {
                    started.complete(Unit)
                    resume.await()
                    """{"hasUnreadReleaseNotes":true,"hasUnreadOtherNotifications":true}"""
                }
                else -> """{"hasUnreadReleaseNotes":false,"hasUnreadOtherNotifications":false}"""
            }
            respond("""{"success":true,"data":$data}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json(testJson) } }
        val repo = NotificationRepositoryImpl(client)
        val states = repo.observeUnreadStatus().produceIn(backgroundScope)
        started.await()
        repo.markAllRead().getOrThrow()
        resume.complete(Unit)
        assertEquals(UnreadStatus(), states.receive())
        states.cancel()
        client.close()
    }

    @Test
    fun `release note keeps the announcement reference`() = runTest {
        val client = mockClient(notificationJson.replaceFirst("ANNOUNCEMENT", "RELEASE_NOTE"))
        val note = NotificationRepositoryImpl(client).getNotifications(0).getOrThrow().items.first()
        assertEquals(NotificationType.RELEASE_NOTE, note.type)
        assertEquals(NotificationType.ANNOUNCEMENT, note.reference?.type)
        assertEquals("a1", note.reference?.publicId)
    }

    private val notificationJson = """
        {"success":true,"message":null,"data":{"items":[
          {"publicId":"n1","type":"ANNOUNCEMENT","title":"새로운 소식이 있습니다!","body":"여름 수련회",
           "referenceType":"ANNOUNCEMENT","referencePublicId":"a1",
           "createdAt":"2026-07-15T10:00:00Z","seenAt":null,"readAt":null},
          {"publicId":"n2","type":"PRAYER_ALERT","title":"t","body":"b",
           "referenceType":null,"referencePublicId":null,
           "createdAt":"2026-07-14T10:00:00Z","seenAt":"2026-07-14T11:00:00Z","readAt":"2026-07-14T11:00:00Z"}
        ],"page":0,"hasNext":true}}
    """.trimIndent()

    @Test
    fun `getNotifications hits the right path and maps fields`() = runTest {
        var path = ""
        val repo = NotificationRepositoryImpl(mockClient(notificationJson) { path = it.url.encodedPath + "?" + it.url.encodedQuery })
        val page = repo.getNotifications(page = 0).getOrThrow()
        assertEquals("/me/notifications?page=0&size=20", path)
        assertEquals(2, page.items.size)
        assertTrue(page.hasNext)
        val first = page.items[0]
        assertEquals(NotificationType.ANNOUNCEMENT, first.type)
        assertEquals("a1", first.reference?.publicId)
        assertEquals(false, first.isSeen)
        assertEquals(false, first.isRead)
    }

    @Test
    fun `unknown type maps to UNKNOWN with no reference crash`() = runTest {
        val repo = NotificationRepositoryImpl(mockClient(notificationJson))
        val second = repo.getNotifications(0).getOrThrow().items[1]
        assertEquals(NotificationType.UNKNOWN, second.type)
        assertEquals(null, second.reference)
        assertTrue(second.isRead)
    }

    @Test
    fun `serve opportunity keeps its reference`() = runTest {
        val json = """
            {"success":true,"message":null,"data":{"items":[
              {"publicId":"n1","type":"SERVE_OPPORTUNITY","title":"t","body":"b",
               "referenceType":"SERVE_OPPORTUNITY","referencePublicId":"s1",
               "createdAt":"2026-07-15T10:00:00Z","seenAt":null,"readAt":null}
            ],"page":0,"hasNext":false}}
        """.trimIndent()
        val item = NotificationRepositoryImpl(mockClient(json)).getNotifications(0).getOrThrow().items.single()
        assertEquals(NotificationType.SERVE_OPPORTUNITY, item.type)
        assertEquals(NotificationType.SERVE_OPPORTUNITY, item.reference?.type)
        assertEquals("s1", item.reference?.publicId)
    }

    @Test
    fun `an RSVP keeps its reference`() = runTest {
        val json = """
            {"success":true,"message":null,"data":{"items":[
              {"publicId":"n1","type":"EVENT","title":"t","body":"b",
               "referenceType":"EVENT","referencePublicId":"e1",
               "createdAt":"2026-07-15T10:00:00Z","seenAt":null,"readAt":null}
            ],"page":0,"hasNext":false}}
        """.trimIndent()
        val item = NotificationRepositoryImpl(mockClient(json)).getNotifications(0).getOrThrow().items.single()
        assertEquals(NotificationType.EVENT, item.type)
        assertEquals(NotificationType.EVENT, item.reference?.type)
        assertEquals("e1", item.reference?.publicId)
    }

    @Test
    fun `unseen count parses`() = runTest {
        val repo = NotificationRepositoryImpl(mockClient("""{"success":true,"message":null,"data":{"count":3}}"""))
        assertEquals(3, repo.getUnseenCount().getOrThrow())
    }

    @Test
    fun `register device token sends exact body keys`() = runTest {
        var body = ""
        var method = ""
        var path = ""
        val repo = NotificationRepositoryImpl(
            mockClient("""{"success":true,"message":null,"data":null}""") {
                method = it.method.value; path = it.url.encodedPath
                body = (it.body as TextContent).text
            },
        )
        repo.registerDeviceToken("tok123", "ANDROID").getOrThrow()
        assertEquals("PUT", method)
        assertEquals("/me/device-tokens", path)
        assertEquals("""{"token":"tok123","platform":"ANDROID"}""", body)
    }

    @Test
    fun `set push enabled sends exact body`() = runTest {
        var body = ""
        val repo = NotificationRepositoryImpl(
            mockClient("""{"success":true,"message":null,"data":null}""") { body = (it.body as TextContent).text },
        )
        repo.setPushEnabled(false).getOrThrow()
        assertEquals("""{"pushEnabled":false}""", body)
    }

    @Test
    fun `mark read posts to the notification path`() = runTest {
        var path = ""
        var method = ""
        val repo = NotificationRepositoryImpl(
            mockClient("""{"success":true,"message":null,"data":null}""") { path = it.url.encodedPath; method = it.method.value },
        )
        repo.markRead("n1").getOrThrow()
        assertEquals("POST", method)
        assertEquals("/me/notifications/n1/read", path)
    }

    @Test
    fun `marking a deleted notification read is done but a server error is not`() = runTest {
        fun answering(status: HttpStatusCode) = NotificationRepositoryImpl(
            HttpClient(MockEngine { respond("", status) }),
        )

        assertTrue(answering(HttpStatusCode.NotFound).markRead("n1").isSuccess)
        assertTrue(answering(HttpStatusCode.ServiceUnavailable).markRead("n1").isFailure)
    }

    @Test
    fun `delete sends DELETE to the notification path`() = runTest {
        var path = ""
        var method = ""
        val repo = NotificationRepositoryImpl(
            mockClient("""{"success":true,"message":null,"data":null}""") { path = it.url.encodedPath; method = it.method.value },
        )
        repo.delete("n1").getOrThrow()
        assertEquals("DELETE", method)
        assertEquals("/me/notifications/n1", path)
    }

    @Test
    fun `delete all sends DELETE to the collection path`() = runTest {
        var path = ""
        var method = ""
        val repo = NotificationRepositoryImpl(
            mockClient("""{"success":true,"message":null,"data":null}""") { path = it.url.encodedPath; method = it.method.value },
        )
        repo.deleteAll().getOrThrow()
        assertEquals("DELETE", method)
        assertEquals("/me/notifications", path)
    }

    @Test
    fun `delete error status maps to failure`() = runTest {
        val client = HttpClient(MockEngine { respond("{}", HttpStatusCode.InternalServerError, headersOf(HttpHeaders.ContentType, "application/json")) }) {
            install(ContentNegotiation) { json(testJson) }
        }
        assertTrue(NotificationRepositoryImpl(client).delete("n1").isFailure)
    }

    @Test
    fun `server error status maps to failure`() = runTest {
        val client = HttpClient(MockEngine { respond("{}", HttpStatusCode.InternalServerError, headersOf(HttpHeaders.ContentType, "application/json")) }) {
            install(ContentNegotiation) { json(testJson) }
        }
        assertTrue(NotificationRepositoryImpl(client).getUnseenCount().isFailure)
    }
}

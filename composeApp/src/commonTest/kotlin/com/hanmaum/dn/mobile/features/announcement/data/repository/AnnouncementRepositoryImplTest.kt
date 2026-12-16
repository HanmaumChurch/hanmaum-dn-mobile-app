package com.hanmaum.dn.mobile.features.announcement.data.repository

import com.hanmaum.dn.mobile.core.domain.model.ApiResponse
import com.hanmaum.dn.mobile.features.announcement.domain.model.Announcement
import com.hanmaum.dn.mobile.features.announcement.domain.model.AnnouncementLookup
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

private val testJson = Json { ignoreUnknownKeys = true }

private fun encodeAnnouncements(items: List<Announcement>): String =
    testJson.encodeToString(ApiResponse(success = true, data = items))

private fun mockClient(
    responseJson: String,
    onRequest: ((HttpRequestData) -> Unit)? = null
): HttpClient = HttpClient(MockEngine { request ->
    onRequest?.invoke(request)
    respond(
        content = responseJson,
        status = HttpStatusCode.OK,
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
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

class AnnouncementRepositoryImplTest {

    private val announcement1 = Announcement(
        id = "1", title = "Notice Title", body = "Notice Body",
        startAt = "2024-01-01", endAt = null, isPinned = false, category = "NOTICE"
    )
    private val announcement2 = Announcement(
        id = "2", title = "Event Title", body = "Event Body",
        startAt = "2024-01-02", endAt = "2024-01-31", isPinned = true, category = "EVENT"
    )

    @Test
    fun getAnnouncements_returnsDeserializedList() = runTest {
        val client = mockClient(encodeAnnouncements(listOf(announcement1, announcement2)))
        val result = AnnouncementRepositoryImpl(client).getAnnouncements()

        assertEquals(2, result.size)
        assertEquals(announcement1, result[0])
        assertEquals(announcement2, result[1])
    }

    @Test
    fun getAnnouncements_mapsOptionalDetails() = runTest {
        // Wire names from the ops AnnouncementDto schema (#111).
        val json = """
            {"success":true,"data":[{"id":"1","title":"t","body":"b","category":"EVENT",
             "startAt":"2026-10-01T10:00:00","endAt":null,"isPinned":false,"viewCount":3,
             "imageUrl":"https://img.example/a.jpg","location":"본당","contact":"담당자 0123","tags":["수련회","청년부"]}]}
        """.trimIndent()
        val result = AnnouncementRepositoryImpl(mockClient(json)).getAnnouncements()

        assertEquals("https://img.example/a.jpg", result.single().imageUrl)
        assertEquals("본당", result.single().location)
        assertEquals("담당자 0123", result.single().contact)
        assertEquals(listOf("수련회", "청년부"), result.single().tags)
    }

    @Test
    fun getAnnouncements_olderResponsesUseDefaultsForOptionalDetails() = runTest {
        val json = """
            {"success":true,"data":[{"id":"1","title":"t","body":"b","category":"NOTICE",
             "startAt":"2026-10-01T10:00:00","endAt":null,"isPinned":false}]}
        """.trimIndent()
        val result = AnnouncementRepositoryImpl(mockClient(json)).getAnnouncements()

        assertEquals(null, result.single().imageUrl)
        assertEquals(null, result.single().location)
        assertEquals(null, result.single().contact)
        assertEquals(emptyList(), result.single().tags)
    }

    @Test
    fun getAnnouncements_returnsEmptyList() = runTest {
        val client = mockClient(encodeAnnouncements(emptyList()))
        val result = AnnouncementRepositoryImpl(client).getAnnouncements()

        assertEquals(0, result.size)
    }

    @Test
    fun getAnnouncements_requestsCorrectPath() = runTest {
        var capturedPath = ""
        val client = mockClient(encodeAnnouncements(emptyList())) { request -> capturedPath = request.url.encodedPath }
        AnnouncementRepositoryImpl(client).getAnnouncements()

        assertEquals("/announcements", capturedPath)
    }

    @Test
    fun getAnnouncementById_returnsFoundForMatchingAnnouncement() = runTest {
        val client = mockClient(encodeAnnouncements(listOf(announcement1, announcement2)))
        val result = AnnouncementRepositoryImpl(client).getAnnouncementById("2")

        assertEquals(AnnouncementLookup.Found(announcement2), result)
    }

    @Test
    fun getAnnouncementById_returnsNotFoundWhenAbsent() = runTest {
        val client = mockClient(encodeAnnouncements(listOf(announcement1, announcement2)))
        val result = AnnouncementRepositoryImpl(client).getAnnouncementById("nonexistent")

        assertEquals(AnnouncementLookup.NotFound, result)
    }

    @Test
    fun invalidFeedCannotProveAnAnnouncementWasDeleted() = runTest {
        for (json in listOf("""{"success":false,"data":[]}""", """{"success":true,"data":null}""")) {
            val repo = AnnouncementRepositoryImpl(mockClient(json))
            assertEquals(AnnouncementLookup.Error, repo.getAnnouncementById("missing"))
        }
    }

    @Test
    fun getAnnouncementById_returnsErrorOnNon2xx() = runTest {
        val client = HttpClient(
            MockEngine { respond("{}", HttpStatusCode.InternalServerError, headersOf(HttpHeaders.ContentType, "application/json")) },
        ) {
            install(ContentNegotiation) { json(testJson) }
        }
        val result = AnnouncementRepositoryImpl(client).getAnnouncementById("1")

        assertEquals(AnnouncementLookup.Error, result)
    }

    @Test
    fun getAnnouncementById_makesExactlyOneNetworkRequest() = runTest {
        var requestCount = 0
        val client = mockClient(encodeAnnouncements(listOf(announcement1))) { requestCount++ }
        AnnouncementRepositoryImpl(client).getAnnouncementById("1")

        assertEquals(1, requestCount)
    }
}

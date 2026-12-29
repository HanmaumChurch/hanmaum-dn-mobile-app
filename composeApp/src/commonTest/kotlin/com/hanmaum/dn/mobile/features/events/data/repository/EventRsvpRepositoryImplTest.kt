package com.hanmaum.dn.mobile.features.events.data.repository

import com.hanmaum.dn.mobile.core.domain.model.ApiResponse
import com.hanmaum.dn.mobile.features.events.data.model.EventRsvpCheckInResponse
import com.hanmaum.dn.mobile.features.events.data.model.EventRsvpResponse
import com.hanmaum.dn.mobile.features.events.domain.model.ActiveRsvps
import com.hanmaum.dn.mobile.features.events.domain.model.CheckInResult
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import com.hanmaum.dn.mobile.features.events.data.model.SetRsvpResponseDto
import com.hanmaum.dn.mobile.features.events.domain.model.RespondResult
import com.hanmaum.dn.mobile.features.events.domain.model.RsvpStatus
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

private val testJson = Json { ignoreUnknownKeys = true }

private fun mockClient(
    responseJson: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpClient = mockClient {
    respond(
        content = responseJson,
        status = status,
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    )
}

private fun mockClient(handler: MockRequestHandler): HttpClient = HttpClient(MockEngine(handler)) {
    install(ContentNegotiation) { json(testJson) }
    defaultRequest {
        if (url.host.isBlank()) {
            val path = url.encodedPath.removePrefix("/")
            url.takeFrom("http://localhost")
            url.encodedPath = "/$path"
        }
    }
}

class EventRsvpRepositoryImplTest {

    @Test
    fun getActiveRsvps_parsesItemsIncludingNullableAnnouncementId() = runTest {
        val payload = testJson.encodeToString(
            ApiResponse(
                success = true,
                data = listOf(
                    EventRsvpResponse("e1", "여름 수련회", "2026-07-12T09:00:00+09:00", "2026-07-12T12:00:00+09:00", "ann-1"),
                    EventRsvpResponse("e2", "청년부 모임", "2026-07-12T14:00:00+09:00", "2026-07-12T16:00:00+09:00", null),
                ),
            ),
        )
        val result = EventRsvpRepositoryImpl(mockClient(payload)).getActiveRsvps()

        val list = result.getOrThrow().events
        assertEquals(2, list.size)
        assertEquals("ann-1", list[0].announcementId)
        assertNull(list[1].announcementId)
    }

    @Test
    fun getActiveRsvps_500_isAFailureAndNotAnEmptyList() = runTest {
        val body = """{"success":false,"message":"Internal error","data":null}"""
        val result = EventRsvpRepositoryImpl(mockClient(body, HttpStatusCode.InternalServerError)).getActiveRsvps()

        assertTrue(result.isFailure)
    }

    @Test
    fun checkIn_201_returnsSuccess() = runTest {
        val payload = testJson.encodeToString(
            ApiResponse(success = true, data = EventRsvpCheckInResponse("e1", "여름 수련회", "2026-07-12T10:23:41+09:00")),
        )
        val result = EventRsvpRepositoryImpl(mockClient(payload, HttpStatusCode.Created)).checkIn("e1")

        assertTrue(result is CheckInResult.Success)
        assertEquals("여름 수련회", (result as CheckInResult.Success).checkIn.eventTitle)
    }

    @Test
    fun checkIn_409_returnsAlreadyRegistered() = runTest {
        val result = EventRsvpRepositoryImpl(mockClient("{}", HttpStatusCode.Conflict)).checkIn("e1")
        assertEquals(CheckInResult.AlreadyRegistered, result)
    }

    @Test
    fun checkIn_400_returnsWindowClosed() = runTest {
        val result = EventRsvpRepositoryImpl(mockClient("{}", HttpStatusCode.BadRequest)).checkIn("e1")
        assertEquals(CheckInResult.WindowClosed, result)
    }

    @Test
    fun getActiveRsvps_carriesTheMembersOwnStatus() = runTest {
        val payload = testJson.encodeToString(
            ApiResponse(
                success = true,
                data = listOf(
                    EventRsvpResponse(
                        "e1", "여름 수련회",
                        "2026-08-20T09:00:00+09:00", "2026-08-30T23:59:00+09:00",
                        announcementId = null,
                        myStatus = "MAYBE",
                        respondedAt = "2026-08-24T10:00:00+09:00",
                    ),
                    EventRsvpResponse(
                        "e2", "가을 체육대회",
                        "2026-08-20T09:00:00+09:00", "2026-09-05T23:59:00+09:00",
                        announcementId = null,
                    ),
                ),
            ),
        )
        val list = EventRsvpRepositoryImpl(mockClient(payload)).getActiveRsvps().getOrThrow().events

        assertEquals(RsvpStatus.MAYBE, list[0].myStatus)
        assertNotNull(list[0].respondedAt)
        assertTrue(list[0].isPending)
        assertNull(list[1].myStatus)
        assertTrue(list[1].isPending)
    }

    @Test
    fun getActiveRsvps_dropsAnEntryWithAnUnparseableWindow() = runTest {
        val payload = testJson.encodeToString(
            ApiResponse(
                success = true,
                data = listOf(
                    EventRsvpResponse("bad", "깨진 행사", "not-a-date", "also-not-a-date", null),
                    EventRsvpResponse("ok", "여름 수련회", "2026-08-20T09:00:00+09:00", "2026-08-30T23:59:00+09:00", null),
                ),
            ),
        )
        val active = EventRsvpRepositoryImpl(mockClient(payload)).getActiveRsvps().getOrThrow()

        // One malformed row must not blank the whole screen, but it is open and not gone.
        assertEquals(listOf("ok"), active.events.map { it.publicId })
        assertEquals(setOf("bad"), active.unreadableIds)
    }

    @Test
    fun getActiveRsvps_withoutAListIsAFailure() = runTest {
        val body = """{"success":true,"message":null,"data":null}"""

        assertTrue(EventRsvpRepositoryImpl(mockClient(body)).getActiveRsvps().isFailure)
    }

    @Test
    fun getActiveRsvps_anEmptyListIsNoFailure() = runTest {
        val body = """{"success":true,"message":null,"data":[]}"""

        assertEquals(ActiveRsvps(emptyList()), EventRsvpRepositoryImpl(mockClient(body)).getActiveRsvps().getOrThrow())
    }

    @Test
    fun getActiveRsvps_readsAnUnknownStatusAsUnanswered() = runTest {
        val payload = testJson.encodeToString(
            ApiResponse(
                success = true,
                data = listOf(
                    EventRsvpResponse(
                        "e1", "여름 수련회",
                        "2026-08-20T09:00:00+09:00", "2026-08-30T23:59:00+09:00",
                        announcementId = null,
                        myStatus = "WAITLISTED",
                    ),
                ),
            ),
        )
        val list = EventRsvpRepositoryImpl(mockClient(payload)).getActiveRsvps().getOrThrow().events

        assertNull(list[0].myStatus)
    }

    @Test
    fun respond_200_returnsTheConfirmedStatus() = runTest {
        val payload = testJson.encodeToString(
            ApiResponse(
                success = true,
                data = SetRsvpResponseDto("e1", "여름 수련회", "NOT_GOING", "2026-08-24T10:00:00+09:00"),
            ),
        )
        val result = EventRsvpRepositoryImpl(mockClient(payload)).respond("e1", RsvpStatus.NOT_GOING)

        assertTrue(result is RespondResult.Success)
        assertEquals(RsvpStatus.NOT_GOING, (result as RespondResult.Success).status)
    }

    @Test
    fun respond_400_returnsWindowClosed() = runTest {
        val result = EventRsvpRepositoryImpl(mockClient("{}", HttpStatusCode.BadRequest))
            .respond("e1", RsvpStatus.GOING)

        assertTrue(result is RespondResult.WindowClosed)
    }

    @Test
    fun respond_500_returnsFailed() = runTest {
        val result = EventRsvpRepositoryImpl(mockClient("{}", HttpStatusCode.InternalServerError))
            .respond("e1", RsvpStatus.GOING)

        assertTrue(result is RespondResult.Failed)
    }

    @Test
    fun respond_sendsEachAnswerToItsEvent() = runTest {
        RsvpStatus.entries.forEach { status ->
            val requests = mutableListOf<HttpRequestData>()
            val client = mockClient { request ->
                requests += request
                respond("{}", HttpStatusCode.InternalServerError)
            }

            EventRsvpRepositoryImpl(client).respond("e1", status)

            val request = requests.single()
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/events/rsvps/e1/response", request.url.encodedPath)
            assertEquals("""{"status":"${status.name}"}""", (request.body as TextContent).text)
        }
    }

    @Test
    fun respond_connectionLost_returnsFailed() = runTest {
        val client = mockClient { throw IllegalStateException("offline") }

        assertEquals(RespondResult.Failed, EventRsvpRepositoryImpl(client).respond("e1", RsvpStatus.GOING))
    }

    @Test
    fun respond_unreadableConfirmation_returnsFailed() = runTest {
        val result = EventRsvpRepositoryImpl(mockClient("not json")).respond("e1", RsvpStatus.GOING)

        assertEquals(RespondResult.Failed, result)
    }

    @Test
    fun respond_passesCancellationOn() = runTest {
        val client = mockClient { throw CancellationException("screen left") }

        assertFailsWith<CancellationException> { EventRsvpRepositoryImpl(client).respond("e1", RsvpStatus.GOING) }
    }

    @Test
    fun getActiveRsvps_parsesTheNextMaybeReminder() = runTest {
        // Raw server JSON rather than an encoded DTO, so the wire name is pinned too.
        val payload = """
            {"success":true,"data":[
              {"publicId":"e1","title":"여름 수련회",
               "windowStart":"2026-08-20T09:00:00+09:00","windowEnd":"2026-08-30T23:59:00+09:00",
               "myStatus":"MAYBE","respondedAt":"2026-08-24T10:00:00+09:00",
               "nextReminderAt":"2026-08-27T09:00:00+09:00"},
              {"publicId":"e2","title":"가을 체육대회",
               "windowStart":"2026-08-20T09:00:00+09:00","windowEnd":"2026-09-05T23:59:00+09:00",
               "myStatus":"GOING","nextReminderAt":null}
            ]}
        """.trimIndent()
        val list = EventRsvpRepositoryImpl(mockClient(payload)).getActiveRsvps().getOrThrow().events

        assertEquals(Instant.parse("2026-08-27T00:00:00Z"), list[0].nextReminderAt)
        assertNull(list[1].nextReminderAt)
    }
}

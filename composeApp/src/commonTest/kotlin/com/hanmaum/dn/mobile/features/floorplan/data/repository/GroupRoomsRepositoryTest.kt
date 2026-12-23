package com.hanmaum.dn.mobile.features.floorplan.data.repository

import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupPlace
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupRoom
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GroupRoomsRepositoryTest {
    private var path = ""

    private fun repository(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        FloorPlanRepositoryImpl(
            HttpClient(MockEngine {
                path = it.url.encodedPath
                respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } },
        )

    /** Body as the server's CurrentGroupRoomsResponse serializes it. */
    @Test
    fun readsThePublishedPlan() = runTest {
        val result = repository(
            """{"success":true,"message":null,"data":{"serviceDate":"2026-12-27","published":true,"groups":[
                {"groupId":"g1","division":"1진","groupName":"소망","room":
                  {"id":"r1","name":"3-2 식당","floorId":"f1","floorNumber":1,"floorName":"1층"}},
                {"groupId":"g2","division":null,"groupName":"믿음","room":null}]}}""",
        ).getGroupRooms().getOrThrow()

        assertEquals("/group-rooms/current", path)
        assertEquals(LocalDate(2026, 12, 27), result.serviceDate)
        assertTrue(result.published)
        assertEquals(
            listOf(
                GroupRoom("g1", "1진", "소망", GroupPlace("r1", "3-2 식당", "f1", "1층")),
                GroupRoom("g2", null, "믿음", null),
            ),
            result.groups,
        )
    }

    @Test
    fun anUnpublishedSundayIsNotAFailure() = runTest {
        val result = repository("""{"success":true,"data":{"serviceDate":"2026-12-27","published":false,"groups":[]}}""")
            .getGroupRooms().getOrThrow()
        assertFalse(result.published)
    }

    @Test
    fun errorsAndRejectedEnvelopesFail() = runTest {
        assertTrue(repository("{}", HttpStatusCode.NotFound).getGroupRooms().isFailure)
        assertTrue(repository("""{"success":false,"message":"no"}""").getGroupRooms().isFailure)
        assertTrue(repository("""{"success":true,"data":null}""").getGroupRooms().isFailure)
    }
}

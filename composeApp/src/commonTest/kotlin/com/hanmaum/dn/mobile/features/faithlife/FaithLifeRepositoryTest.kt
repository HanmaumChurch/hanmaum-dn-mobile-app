package com.hanmaum.dn.mobile.features.faithlife

import com.hanmaum.dn.mobile.features.attendance.FakeAttendanceRepository
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceSummary
import com.hanmaum.dn.mobile.features.faithlife.data.repository.FaithLifeRepositoryImpl
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Growth
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Streak
import com.hanmaum.dn.mobile.features.faithlife.presentation.FaithLifeState
import com.hanmaum.dn.mobile.features.faithlife.presentation.showIsland
import com.hanmaum.dn.mobile.features.member.data.repository.MemberRepositoryImpl
import com.hanmaum.dn.mobile.features.verse.data.repository.VerseRecordRepositoryImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class FaithLifeRepositoryTest {
    private val attendance = FakeAttendanceRepository()
    private val paths = mutableListOf<String>()

    private fun repo(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        verseData: String = """{"recitation":{"totalDays":0}}""",
        verseStatus: HttpStatusCode = HttpStatusCode.OK,
        profileStatus: HttpStatusCode = HttpStatusCode.OK,
    ): FaithLifeRepositoryImpl {
        val headers = headersOf(HttpHeaders.ContentType, "application/json")
        val client = HttpClient(MockEngine { request ->
            paths += request.url.encodedPath
            if (request.url.encodedPath == "/verses/records") {
                respond("""{"success":true,"data":$verseData}""", verseStatus, headers)
            } else if (request.url.encodedPath == "/members/me") {
                respond(
                    """{"success":true,"data":{"publicId":"test","firstName":"A","lastName":"B","status":"ACTIVE",
                        "registrationDate":"1980-01-01","activeMinistries":["DMU"]}}""",
                    profileStatus, headers,
                )
            } else {
                respond(body, status, headers)
            }
        }) { install(ContentNegotiation) { json() } }
        return FaithLifeRepositoryImpl(client, attendance, VerseRecordRepositoryImpl(client), MemberRepositoryImpl(client))
    }

    @Test
    fun readsHdt246SnapshotWithoutOtherRequests() = runTest {
        val response = """
            {
              "success": true,
              "data": {
                "asOf": "2026-12-20",
                "appRegisteredOn": "2022-10-12",
                "attendance": {
                  "current": 8,
                  "longest": 24,
                  "total": 118
                },
                "quietTime": {
                  "current": 0,
                  "longest": 84,
                  "total": 465
                },
                "recitation": {
                  "current": 6,
                  "longest": 42,
                  "total": 327
                },
                "completedTrainings": [
                  "QT_BASIC_SEMINAR",
                  "ONE_ON_ONE",
                  "YOUTH_POWER_DISCIPLESHIP"
                ],
                "ministries": [
                  {
                    "name": "카풀팀",
                    "startDate": "2022-11-06",
                    "endDate": "2023-10-01"
                  },
                  {
                    "name": "카풀팀",
                    "startDate": "2026-03-08",
                    "endDate": null
                  }
                ]
              }
            }
        """.trimIndent()
        val state = repo(response).load().getOrThrow()
        assertEquals(Growth.MATURE, state.stage)
        assertEquals(Streak(8, 24, 118), state.attendance)
        assertEquals(Streak(0, 84, 465), state.quietTime)
        assertEquals(Streak(6, 42, 327), state.recitation)
        assertTrue(state.flowers && state.fruit && state.daisies)
        assertEquals(2023, state.past.single().endDate?.year)
        assertEquals("카풀팀", state.active.single().name)
        assertEquals(listOf("/me/faith-life"), paths)
    }

    @Test
    fun missingAndInvalidCountsNeverBecomeSeed() = runTest {
        val state = repo("""{"success":true,"data":{"asOf":"2026-10-10","attendance":{"total":-1},
            "quietTime":{"current":0,"total":20}}}""").load().getOrThrow()
        assertNull(state.stage)
        assertEquals(Streak(0, null, 20), state.quietTime)
        assertNull(state.recitation)
        assertNull(state.age)
    }

    @Test
    fun unavailableEndpointPreservesOlderStatisticsWithoutInferringGrowth() = runTest {
        attendance.summaryResult = Result.success(AttendanceSummary(1, 1, 104, 120, .87))
        val state = repo("", HttpStatusCode.NotFound).load().getOrThrow()
        assertFalse(FaithLifeState(state, loading = false).showRetry)
        assertEquals(104, state.annualAttendance)
        assertEquals(1, state.activeCount)
        assertEquals(Streak(null, null, 0), state.recitation)
        assertNull(state.age)
        assertNull(state.stage)
    }

    @Test
    fun legacyMissingBlockAndMissingTotalStayUnknown() = runTest {
        val state = repo("", HttpStatusCode.NotFound, verseData = """{"quietTime":{}}""").load().getOrThrow()
        assertNull(state.quietTime?.total)
        assertNull(state.recitation?.total)
        assertTrue(state.incomplete)
    }

    @Test
    fun legacyProfileFailureKeepsAvailableRecordsAndRetry() = runTest {
        attendance.summaryResult = Result.success(AttendanceSummary(1, 1, 17, 20, .85))
        val state = repo(
            "", HttpStatusCode.NotFound,
            verseData = """{"quietTime":{"totalDays":12},"recitation":{"totalDays":0}}""",
            profileStatus = HttpStatusCode.InternalServerError,
        ).load().getOrThrow()
        assertTrue(FaithLifeState(state, loading = false).showRetry)
        assertNull(state.activeCount)
        assertEquals(17, state.annualAttendance)
        assertEquals(Streak(null, null, 12), state.quietTime)
        assertEquals(Streak(null, null, 0), state.recitation)
        assertTrue(state.incomplete)
    }

    @Test
    fun totalLegacyOutageIsAFailure() = runTest {
        attendance.summaryResult = Result.failure(Exception("offline"))
        val result = repo(
            "", HttpStatusCode.NotFound,
            verseStatus = HttpStatusCode.InternalServerError,
            profileStatus = HttpStatusCode.InternalServerError,
        ).load()
        assertTrue(result.isFailure)
        assertEquals(1, attendance.summaryCallCount)
        assertTrue(paths.containsAll(listOf("/members/me", "/verses/records")))
    }

    @Test
    fun unknownAttendanceShowsVerifiedMinistriesWithoutPlantOrRetry() = runTest {
        val life = repo(
            """{"success":true,"data":{"asOf":"2026-12-20","attendance":null,
                "ministries":[{"name":"DMU","startDate":"2024-01-01"},
                {"name":"안내","startDate":"2021-01-01","endDate":"2023-02-01"}]}}""",
        ).load().getOrThrow()
        assertTrue(life.incomplete)
        assertFalse(FaithLifeState(life, loading = false).showRetry)
        assertNull(life.stage)
        assertTrue(life.showIsland)
        assertEquals("DMU", life.active.single().name)
        assertEquals("안내", life.past.single().name)
        assertTrue(life.copy(ministries = life.active).showIsland)
        assertTrue(life.copy(ministries = life.past).showIsland)
        val empty = life.copy(ministries = emptyList())
        assertFalse(empty.showIsland)
        val meadow = empty.copy(completedTrainings = setOf(
            "QT_BASIC_SEMINAR", "ONE_ON_ONE", "YOUTH_POWER_DISCIPLESHIP",
        ))
        assertTrue(meadow.showIsland && meadow.daisies)
        assertFalse(meadow.flowers || meadow.fruit)
    }

    @Test
    fun accessFailureDoesNotFallBack() = runTest {
        assertTrue(repo("", HttpStatusCode.Forbidden).load().isFailure)
        assertEquals(listOf("/me/faith-life"), paths)
        assertEquals(0, attendance.summaryCallCount)
    }
}

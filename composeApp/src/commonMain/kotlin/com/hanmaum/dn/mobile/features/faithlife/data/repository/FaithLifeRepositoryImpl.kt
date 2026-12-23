package com.hanmaum.dn.mobile.features.faithlife.data.repository

import com.hanmaum.dn.mobile.core.domain.model.ApiResponse
import com.hanmaum.dn.mobile.features.attendance.domain.repository.AttendanceRepository
import com.hanmaum.dn.mobile.features.faithlife.data.model.FaithLifeDto
import com.hanmaum.dn.mobile.features.faithlife.domain.model.FaithLife
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Streak
import com.hanmaum.dn.mobile.features.faithlife.domain.repository.FaithLifeRepository
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository
import com.hanmaum.dn.mobile.features.verse.domain.repository.VerseRecordRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class FaithLifeRepositoryImpl(
    private val client: HttpClient,
    private val attendance: AttendanceRepository,
    private val verses: VerseRecordRepository,
    private val members: MemberRepository,
) : FaithLifeRepository {
    override suspend fun load(): Result<FaithLife> = try {
        val response = client.get("me/faith-life")
        val life = when (response.status) {
            HttpStatusCode.OK -> {
                val body = response.body<ApiResponse<FaithLifeDto>>()
                check(body.success)
                requireNotNull(body.data).toDomain()
            }
            HttpStatusCode.NotFound -> legacyRecords()
            else -> error("Faith Life request failed (${response.status.value})")
        }
        Result.success(life)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // Until HDT-246 rolls out, neither the membership date nor this year's service
    // count tells us how many distinct Sundays the member has checked in.
    private suspend fun legacyRecords() = coroutineScope {
        val summary = async { attendance.getMySummary().getOrNull() }
        val records = async { verses.getRecords().getOrNull() }
        val profile = members.getMyProfile().getOrNull()
        val verse = records.await()
        val attendanceSummary = summary.await()
        // Fail a total outage so a refresh keeps the last successful snapshot.
        check(attendanceSummary != null || verse != null || profile != null) {
            "All legacy Faith Life requests failed"
        }
        FaithLife(
            asOf = Clock.System.now().toLocalDateTime(TimeZone.of("Europe/Berlin")).date,
            appRegisteredOn = null,
            attendance = null,
            quietTime = verse?.quietTime?.let { Streak(null, null, it.totalDays) },
            recitation = verse?.recitation?.let { Streak(null, null, it.totalDays) },
            completedTrainings = null,
            ministries = null,
            annualAttendance = attendanceSummary?.yearAttended,
            activeCount = profile?.activeMinistries?.size,
            partialFailure = attendanceSummary == null || verse == null || profile == null,
        )
    }
}

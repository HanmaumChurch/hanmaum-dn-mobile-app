package com.hanmaum.dn.mobile.features.faithlife.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.periodUntil

enum class Growth { SEED, SPROUT, YOUNG, MATURE }

data class Streak(val current: Long?, val longest: Long?, val total: Long?)

data class MinistryTerm(val name: String, val startDate: LocalDate, val endDate: LocalDate?)

data class FaithLife(
    val asOf: LocalDate,
    val appRegisteredOn: LocalDate?,
    val attendance: Streak?,
    val quietTime: Streak?,
    val recitation: Streak?,
    val completedTrainings: Set<String>?,
    val ministries: List<MinistryTerm>?,
    // Older servers only supply a current-year count, including multiple services.
    val annualAttendance: Int? = null,
    val activeCount: Int? = null,
    val partialFailure: Boolean = false,
) {
    val incomplete = listOf(attendance, quietTime, recitation).any {
        it?.current == null || it.longest == null || it.total == null
    }
    val age = appRegisteredOn?.takeIf { it <= asOf }?.periodUntil(asOf)
    val stage = when (attendance?.total?.takeIf { it >= 0 }) {
        null -> null
        in 0L..11L -> Growth.SEED
        in 12L..35L -> Growth.SPROUT
        in 36L..103L -> Growth.YOUNG
        else -> Growth.MATURE
    }

    private val tree = stage == Growth.YOUNG || stage == Growth.MATURE
    val daisies = completedTrainings?.contains("QT_BASIC_SEMINAR") == true
    val flowers = tree && completedTrainings?.contains("ONE_ON_ONE") == true
    val fruit = tree && completedTrainings?.contains("YOUTH_POWER_DISCIPLESHIP") == true

    // Keep distinct terms, including a return to a team already in the sky.
    val active = ministries.orEmpty()
        .filter { it.startDate <= asOf && (it.endDate == null || it.endDate > asOf) }
        .sortedByDescending { it.startDate }.take(3)
    val past = ministries.orEmpty()
        .filter { it.endDate != null && it.endDate <= asOf }
        .sortedBy { it.endDate }.takeLast(6)
}

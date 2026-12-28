package com.hanmaum.dn.mobile.features.serve.domain.model

import kotlin.time.Instant

/** 단기 사역 category. [UNKNOWN] keeps a newer server value from dropping the whole row. */
enum class ServeCategory { CLEANING, WORSHIP, SERVICE, OTHER, UNKNOWN }

/** 누구나, or 자격 필요 with a text saying what is needed. Neither blocks the sign-up. */
enum class ServeEligibility { OPEN_TO_ALL, QUALIFICATION_REQUIRED }

/** One row of the 단기 사역 list. Counts and the member's own sign-up come from the server. */
data class ServeOpportunity(
    val publicId: String,
    val title: String,
    val category: ServeCategory,
    val startsAt: Instant,
    val location: String,
    val capacity: Int,
    val eligibility: ServeEligibility,
    val registrationCount: Long,
    val registered: Boolean,
)

/**
 * The 단기 사역 detail. [hasStarted] is the server's verdict on its own clock; the device clock
 * never decides whether a sign-up is still possible.
 */
data class ServeOpportunityDetail(
    val publicId: String,
    val title: String,
    val category: ServeCategory,
    val startsAt: Instant,
    val location: String,
    val capacity: Int,
    val eligibility: ServeEligibility,
    val registrationCount: Long,
    val registered: Boolean,
    val contactPerson: String,
    val qualificationText: String?,
    val description: String?,
    val hasStarted: Boolean,
    /** Called off for good by the church; everything else stays readable. */
    val cancelled: Boolean = false,
) {
    val isFull: Boolean get() = registrationCount >= capacity
}

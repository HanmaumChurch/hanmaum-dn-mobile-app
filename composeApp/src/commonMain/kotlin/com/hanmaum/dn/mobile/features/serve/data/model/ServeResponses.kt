package com.hanmaum.dn.mobile.features.serve.data.model

import kotlinx.serialization.Serializable

/**
 * Wire shapes of hanmaum-dn-server's ServeOpportunitySummaryResponse and
 * ServeOpportunityDetailResponse (features/serve/api/v1/dto/ServeDtos.kt). Enums stay
 * strings here so one unknown value cannot fail the whole list. The instant is parsed by the
 * repository; a malformed one is a broken answer and fails the read.
 */
@Serializable
data class ServeOpportunitySummaryResponse(
    val publicId: String,
    val title: String,
    val category: String,
    val startsAt: String,
    val location: String,
    val capacity: Int,
    val eligibility: String,
    val registrationCount: Long,
    val registered: Boolean,
)

@Serializable
data class ServeOpportunityDetailResponse(
    val publicId: String,
    val title: String,
    val category: String,
    val startsAt: String,
    val location: String,
    val capacity: Int,
    val eligibility: String,
    val registrationCount: Long,
    val registered: Boolean,
    val contactPerson: String,
    val qualificationText: String? = null,
    val description: String? = null,
    val hasStarted: Boolean,
    val cancelled: Boolean = false,
)

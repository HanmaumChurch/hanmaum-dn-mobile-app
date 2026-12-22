package com.hanmaum.dn.mobile.features.geofence.domain.model

import kotlin.time.Instant

/**
 * One check-in reminder for one window on one day.
 *
 * [dueAt] in the future means it is still scheduled and may be cancelled. Once it has
 * passed, the reminder counts as delivered and is not repeated that day.
 */
data class CheckInReminder(
    val definitionId: String,
    val date: String, // ISO "yyyy-MM-dd" in the church time zone
    val dueAt: Instant,
)

package com.hanmaum.dn.mobile.features.geofence.domain.model

import kotlin.time.Instant

/**
 * One check-in reminder for one window on one day.
 *
 * [isShown] means the app showed it itself. Otherwise it was scheduled for [dueAt];
 * whether one that is due still waits depends on the platform, see
 * [com.hanmaum.dn.mobile.core.notification.NotificationService.showsScheduledRemindersItself].
 * A reminder that was shown is not repeated that day.
 */
data class CheckInReminder(
    val definitionId: String,
    val date: String, // ISO "yyyy-MM-dd" in the church time zone
    val dueAt: Instant,
    val isShown: Boolean,
)

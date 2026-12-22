package com.hanmaum.dn.mobile.core.notification

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where a tapped notification wants to take the user. */
enum class NotificationDestination { Attendance, Rsvp }

/** The `type` the local check-in reminder carries, next to the types the server pushes. */
const val CHECK_IN_REMINDER_TYPE = "CHECK_IN_REMINDER"

/**
 * Carries a notification tap from the platform entry point (Android's Activity
 * intent, iOS's UNUserNotificationCenter delegate) to the NavHost.
 *
 * It has to be collected at the `App` root rather than inside a screen: the tap
 * arrives whatever the member was last looking at, and a collector living in
 * HomeScreen only runs while Home is composed.
 *
 * A StateFlow rather than an event stream, because on a cold start the tap is
 * delivered before the NavHost exists — the pending destination has to sit
 * there until something is around to act on it.
 */
class NotificationRouter {

    private val _pending = MutableStateFlow<NotificationDestination?>(null)
    val pending: StateFlow<NotificationDestination?> = _pending.asStateFlow()

    fun onNotificationTapped(destination: NotificationDestination) {
        _pending.value = destination
    }

    /** Clears the pending tap so navigating back doesn't re-trigger it. */
    fun consume() {
        _pending.value = null
    }

    /** Takes a tap on a local reminder. Returns false for every other notification. */
    fun onNotificationTapped(type: String?): Boolean {
        if (type != CHECK_IN_REMINDER_TYPE) return false
        onNotificationTapped(NotificationDestination.Attendance)
        return true
    }
}

enum class PendingTapAction { Wait, Open, Drop }

/**
 * What to do with a pending tap. Opening a screen while the splash is still deciding
 * would be undone by the splash's own navigation, so the tap waits for a ready session.
 * Signed out or not yet approved, the app shows its normal screen and forgets the tap.
 */
fun pendingTapAction(isStarting: Boolean, isMemberArea: Boolean, isSessionReady: Boolean): PendingTapAction = when {
    isStarting -> PendingTapAction.Wait
    !isMemberArea -> PendingTapAction.Drop
    isSessionReady -> PendingTapAction.Open
    else -> PendingTapAction.Wait
}

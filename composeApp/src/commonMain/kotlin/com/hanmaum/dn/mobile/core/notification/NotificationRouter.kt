package com.hanmaum.dn.mobile.core.notification

import com.hanmaum.dn.mobile.core.push.PushTapPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where a tapped notification wants to take the user. */
sealed interface NotificationDestination {
    data object Attendance : NotificationDestination
    data object Rsvp : NotificationDestination

    /** [notificationPublicId] is the inbox entry behind the push, so opening it can mark it read. */
    data class ServeOpportunity(
        val publicId: String,
        val notificationPublicId: String? = null,
    ) : NotificationDestination
}

/** A push names content of the server, so it outlives a login; a local reminder does not. */
val NotificationDestination.waitsForLogin: Boolean
    get() = this is NotificationDestination.ServeOpportunity

/** The `type` the local check-in reminder carries, next to the types the server pushes. */
const val CHECK_IN_REMINDER_TYPE = "CHECK_IN_REMINDER"

/** The server's reference type for a 단기 사역 opportunity. */
private const val SERVE_OPPORTUNITY_REFERENCE = "SERVE_OPPORTUNITY"

// Tap data comes from outside the app and ends up in a request path.
private val PUBLIC_ID = Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")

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

    /** Takes a tap on a server push. Returns false when it names nothing this app can open directly. */
    fun onPushTapped(payload: PushTapPayload): Boolean {
        if (payload.referenceType != SERVE_OPPORTUNITY_REFERENCE) return false
        val publicId = payload.referencePublicId?.takeIf(PUBLIC_ID::matches) ?: return false
        onNotificationTapped(
            NotificationDestination.ServeOpportunity(
                publicId = publicId,
                notificationPublicId = payload.notificationPublicId?.takeIf(PUBLIC_ID::matches),
            ),
        )
        return true
    }
}

enum class PendingTapAction { Wait, Open, Drop }

/**
 * What to do with a pending tap. Opening a screen while the splash is still deciding
 * would be undone by the splash's own navigation, so the tap waits for a ready session.
 * Signed out or not yet approved, the app shows its normal screen and forgets the tap,
 * except on the login screen for a destination that [waitsForLogin].
 */
fun pendingTapAction(
    isStarting: Boolean,
    isMemberArea: Boolean,
    isSessionReady: Boolean,
    isLogin: Boolean = false,
    waitsForLogin: Boolean = false,
): PendingTapAction = when {
    isStarting -> PendingTapAction.Wait
    isLogin && waitsForLogin -> PendingTapAction.Wait
    !isMemberArea -> PendingTapAction.Drop
    isSessionReady -> PendingTapAction.Open
    else -> PendingTapAction.Wait
}

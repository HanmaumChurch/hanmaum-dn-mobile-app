package com.hanmaum.dn.mobile.core.notification

import com.hanmaum.dn.mobile.core.push.PushTapPayload
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotificationRouterTest {

    @Test
    fun holdsTheTapUntilSomethingCollectsIt() {
        // Cold start: the tap lands before the NavHost exists.
        val router = NotificationRouter()
        router.onNotificationTapped(NotificationDestination.Attendance)

        assertEquals(NotificationDestination.Attendance, router.pending.value)
    }

    @Test
    fun consumedTapDoesNotFireAgain() {
        val router = NotificationRouter()
        router.onNotificationTapped(NotificationDestination.Attendance)
        router.consume()

        assertNull(router.pending.value, "navigating back would re-trigger the destination")
    }

    @Test
    fun `only the check in reminder type opens attendance`() {
        val router = NotificationRouter()
        assertEquals(false, router.onNotificationTapped("ANNOUNCEMENT"))
        assertEquals(false, router.onNotificationTapped(type = null))
        assertNull(router.pending.value)
        assertEquals(true, router.onNotificationTapped(CHECK_IN_REMINDER_TYPE))
        assertEquals(NotificationDestination.Attendance, router.pending.value)
    }

    @Test
    fun `a tap waits for the session and is dropped when signed out`() {
        assertEquals(PendingTapAction.Wait, pendingTapAction(isStarting = true, isMemberArea = false, isSessionReady = false))
        assertEquals(PendingTapAction.Wait, pendingTapAction(isStarting = false, isMemberArea = true, isSessionReady = false))
        assertEquals(PendingTapAction.Open, pendingTapAction(isStarting = false, isMemberArea = true, isSessionReady = true))
        assertEquals(PendingTapAction.Drop, pendingTapAction(isStarting = false, isMemberArea = false, isSessionReady = false))
    }

    @Test
    fun `a serve push opens that opportunity`() {
        val router = NotificationRouter()

        assertEquals(true, router.onPushTapped(servePush()))
        assertEquals(NotificationDestination.ServeOpportunity(SERVE_ID, NOTIFICATION_ID), router.pending.value)
    }

    @Test
    fun `an event push opens that RSVP`() {
        val router = NotificationRouter()

        assertEquals(true, router.onPushTapped(PushTapPayload("EVENT", "EVENT", EVENT_ID, NOTIFICATION_ID)))
        assertEquals(NotificationDestination.Rsvp(EVENT_ID, NOTIFICATION_ID), router.pending.value)
    }

    @Test
    fun `an event push without a valid id opens nothing`() {
        val router = NotificationRouter()

        assertEquals(false, router.onPushTapped(PushTapPayload("EVENT", "EVENT", "../../me", NOTIFICATION_ID)))
        assertNull(router.pending.value)
    }

    @Test
    fun `a push without a usable reference opens nothing`() {
        val router = NotificationRouter()

        assertEquals(false, router.onPushTapped(servePush(referenceType = null)))
        assertEquals(false, router.onPushTapped(servePush(referenceType = "SOMETHING_NEW")))
        assertEquals(false, router.onPushTapped(servePush(referencePublicId = null)))
        assertEquals(false, router.onPushTapped(servePush(referencePublicId = "../../me")))
        assertNull(router.pending.value)
    }

    @Test
    fun `a malformed notification id still opens the opportunity`() {
        val router = NotificationRouter()

        assertEquals(true, router.onPushTapped(servePush(notificationPublicId = "../x")))
        assertEquals(NotificationDestination.ServeOpportunity(SERVE_ID, null), router.pending.value)
    }

    @Test
    fun `only a pushed destination waits on the login screen`() {
        fun onLogin(destination: NotificationDestination) = pendingTapAction(
            isStarting = false, isMemberArea = false, isSessionReady = false,
            isLogin = true, waitsForLogin = destination.waitsForLogin,
        )

        assertEquals(PendingTapAction.Wait, onLogin(NotificationDestination.ServeOpportunity(SERVE_ID)))
        assertEquals(PendingTapAction.Wait, onLogin(NotificationDestination.Rsvp(EVENT_ID)))
        assertEquals(PendingTapAction.Drop, onLogin(NotificationDestination.Attendance))
    }

    @Test
    fun `a serve tap is dropped for a pending or rejected account`() {
        assertEquals(
            PendingTapAction.Drop,
            pendingTapAction(
                isStarting = false, isMemberArea = false, isSessionReady = true,
                isLogin = false, waitsForLogin = true,
            ),
        )
    }

    private fun servePush(
        referenceType: String? = "SERVE_OPPORTUNITY",
        referencePublicId: String? = SERVE_ID,
        notificationPublicId: String? = NOTIFICATION_ID,
    ) = PushTapPayload("SERVE_OPPORTUNITY", referenceType, referencePublicId, notificationPublicId)

    private companion object {
        const val SERVE_ID = "0b8f6f0e-3c1d-4a53-9d58-2f1f3f0c7a11"
        const val EVENT_ID = "7e2d9c40-5b1f-4e8a-a3c6-6d0b1f2e3a44"
        const val NOTIFICATION_ID = "5d0c1c52-7d3e-4c0b-8a55-91f0f3f6be22"
    }
}

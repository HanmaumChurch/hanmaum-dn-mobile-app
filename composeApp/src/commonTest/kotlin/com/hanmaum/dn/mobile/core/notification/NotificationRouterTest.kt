package com.hanmaum.dn.mobile.core.notification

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
}

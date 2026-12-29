package com.hanmaum.dn.mobile.core.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.hanmaum.dn.mobile.core.notification.NotificationDestination
import com.hanmaum.dn.mobile.core.notification.NotificationRouter
import com.hanmaum.dn.mobile.core.push.PushTapPayload
import com.hanmaum.dn.mobile.features.notification.FakeReadInbox
import com.hanmaum.dn.mobile.features.notification.SessionTokens
import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Runs the effect against a real NavHost with the app's own routes; the screens are empty. */
@OptIn(ExperimentalTestApi::class)
class NotificationTapEffectTest {
    private val router = NotificationRouter()
    private val inbox = FakeReadInbox()
    private val tokens = SessionTokens().apply { signIn("member") }
    private val receipts = NotificationReadReceipts(inbox, tokens)
    private var isSessionReady by mutableStateOf(false)
    private lateinit var nav: NavHostController

    @Test
    fun `a cold start tap waits for the splash and the consent`() = test(SplashRoute) {
        tap(FIRST)
        assertStack("Splash")

        go { nav.navigate(HomeRoute) { popUpTo<SplashRoute> { inclusive = true } } }
        assertStack("Home")
        assertEquals(emptyList(), inbox.attempts, "nothing is read before it is shown")

        go { isSessionReady = true }
        assertStack("Home", FIRST)
        assertEquals(listOf(NOTIFICATION), inbox.attempts)
        assertNull(router.pending.value)
    }

    @Test
    fun `a tap while signed out opens after login and consent`() = test(LoginRoute()) {
        tap(FIRST)
        assertStack("Login")

        go { nav.navigate(HomeRoute) { popUpTo<LoginRoute> { inclusive = true } } }
        assertStack("Home")

        go { isSessionReady = true }
        assertStack("Home", FIRST)
        assertEquals(setOf(NOTIFICATION), inbox.read)
    }

    @Test
    fun `an account waiting for approval does not open the opportunity`() = test(PendingRoute) {
        go { isSessionReady = true }
        tap(FIRST)

        assertStack("Pending")
        assertNull(router.pending.value)
        assertEquals(emptyList(), inbox.attempts)
    }

    @Test
    fun `a tap on another opportunity replaces the open detail`() = test(HomeRoute) {
        go { isSessionReady = true }
        tap(FIRST)
        tap(SECOND)

        assertStack("Home", SECOND)
    }

    @Test
    fun `repeated taps on the same opportunity load it again without stacking`() = test(HomeRoute) {
        go { isSessionReady = true }
        tap(FIRST)
        val before = nav.currentBackStackEntry?.id
        tap(FIRST)

        assertStack("Home", FIRST)
        assertNotEquals(before, nav.currentBackStackEntry?.id, "a kept entry would show the old state")
    }

    @Test
    fun `going back does not open the tap again`() = test(HomeRoute) {
        go { isSessionReady = true }
        tap(FIRST)
        go { nav.popBackStack() }

        assertStack("Home")
    }

    @Test
    fun `a tap opened offline is marked read once the server answers`() = test(HomeRoute) {
        go { isSessionReady = true }
        inbox.offline = true
        tap(FIRST)
        assertStack("Home", FIRST)
        assertTrue(receipts.isOpen(NOTIFICATION))

        inbox.offline = false
        receipts.retryOpen()

        assertEquals(setOf(NOTIFICATION), inbox.read)
    }

    @Test
    fun `a missing opportunity opened from a tap leads to the list`() = test(HomeRoute) {
        go { isSessionReady = true }
        tap(FIRST)
        go { nav.showServeListFromDetail() }

        assertStack("Home", "ServeList")
    }

    @Test
    fun `a missing opportunity opened from the list goes back to it`() = test(HomeRoute) {
        go { nav.navigate(ServeListRoute) }
        go { nav.navigate(ServeDetailRoute(FIRST)) }
        go { nav.showServeListFromDetail() }

        assertStack("Home", "ServeList")
    }

    @Test
    fun `a check in reminder opens attendance once`() = test(HomeRoute) {
        go { isSessionReady = true }
        go { router.onNotificationTapped(NotificationDestination.Attendance) }
        go { router.onNotificationTapped(NotificationDestination.Attendance) }

        assertStack("Home", "Attendance")
    }

    @Test
    fun `a cold start tap on an RSVP opens it after the consent and marks it read`() = test(SplashRoute) {
        tapRsvp(FIRST)
        go { nav.navigate(HomeRoute) { popUpTo<SplashRoute> { inclusive = true } } }
        assertStack("Home")

        go { isSessionReady = true }

        assertStack("Home", "Rsvp $FIRST")
        assertEquals(setOf(NOTIFICATION), inbox.read)
        go { nav.popBackStack() }
        assertStack("Home")
    }

    @Test
    fun `an RSVP tap while signed out opens after login`() = test(LoginRoute()) {
        tapRsvp(FIRST)
        assertStack("Login")

        go { nav.navigate(HomeRoute) { popUpTo<LoginRoute> { inclusive = true } } }
        go { isSessionReady = true }

        assertStack("Home", "Rsvp $FIRST")
    }

    @Test
    fun `an RSVP tap replaces the open list so it loads again`() = test(HomeRoute) {
        go { isSessionReady = true }
        go { nav.navigate(RsvpRoute()) }
        tapRsvp(FIRST)
        val before = nav.currentBackStackEntry?.id
        tapRsvp(FIRST)
        assertNotEquals(before, nav.currentBackStackEntry?.id, "a kept entry would show the old list")
        tapRsvp(SECOND)

        assertStack("Home", "Rsvp $SECOND")
    }

    private fun test(start: Any, body: suspend ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent {
            val owner = remember {
                object : ViewModelStoreOwner {
                    override val viewModelStore = ViewModelStore()
                }
            }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                nav = rememberNavController()
                NotificationTapEffect(nav, isSessionReady, router, receipts)
                NavHost(nav, start) {
                    composable<SplashRoute> {}
                    composable<LoginRoute> {}
                    composable<PendingRoute> {}
                    composable<HomeRoute> {}
                    composable<AttendanceRoute> {}
                    composable<RsvpRoute> {}
                    composable<ServeListRoute> {}
                    composable<ServeDetailRoute> {}
                }
            }
        }
        waitForIdle()
        body()
    }

    private fun ComposeUiTest.go(action: () -> Unit) {
        runOnIdle(action)
        waitForIdle()
    }

    private fun ComposeUiTest.tap(opportunity: String) = go {
        router.onPushTapped(PushTapPayload("SERVE_OPPORTUNITY", "SERVE_OPPORTUNITY", opportunity, NOTIFICATION))
    }

    private fun ComposeUiTest.tapRsvp(event: String) = go {
        router.onPushTapped(PushTapPayload("EVENT", "EVENT", event, NOTIFICATION))
    }

    /** Screens from the bottom up; a detail is named by its opportunity. */
    private fun assertStack(vararg expected: String) {
        val stack = nav.currentBackStack.value.mapNotNull { entry ->
            val destination = entry.destination
            when {
                destination.hasRoute(ServeDetailRoute::class) -> entry.toRoute<ServeDetailRoute>().publicId
                destination.hasRoute(SplashRoute::class) -> "Splash"
                destination.hasRoute(LoginRoute::class) -> "Login"
                destination.hasRoute(PendingRoute::class) -> "Pending"
                destination.hasRoute(HomeRoute::class) -> "Home"
                destination.hasRoute(AttendanceRoute::class) -> "Attendance"
                destination.hasRoute(RsvpRoute::class) -> "Rsvp ${entry.toRoute<RsvpRoute>().publicId}"
                destination.hasRoute(ServeListRoute::class) -> "ServeList"
                else -> null // the graph itself
            }
        }
        assertEquals(expected.toList(), stack)
    }

    private companion object {
        const val FIRST = "0b8f6f0e-3c1d-4a53-9d58-2f1f3f0c7a11"
        const val SECOND = "1c9a7a1f-4d2e-4b64-8e69-3a2a4a1d8b22"
        const val NOTIFICATION = "5d0c1c52-7d3e-4c0b-8a55-91f0f3f6be22"
    }
}

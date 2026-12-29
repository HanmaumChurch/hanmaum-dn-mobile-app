package com.hanmaum.dn.mobile.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.hanmaum.dn.mobile.core.notification.NotificationDestination
import com.hanmaum.dn.mobile.core.notification.NotificationRouter
import com.hanmaum.dn.mobile.core.notification.PendingTapAction
import com.hanmaum.dn.mobile.core.notification.pendingTapAction
import com.hanmaum.dn.mobile.core.notification.waitsForLogin
import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import kotlinx.coroutines.launch

/** Nothing is decided yet: the graph is not there or the splash still checks the session. */
internal val NavDestination?.isStarting: Boolean
    get() = this == null || hasRoute(SplashRoute::class)

internal val NavDestination?.isMemberArea: Boolean
    get() = this != null && !isStarting && !hasRoute(LoginRoute::class) &&
        !hasRoute(RejectedRoute::class) && !hasRoute(PendingRoute::class)

/**
 * Opens the screen a tapped notification names, once the session allows it.
 *
 * Belongs at the root of the app rather than inside a screen: the tap arrives whatever the
 * member was last looking at.
 */
@Composable
internal fun NotificationTapEffect(
    navController: NavHostController,
    isSessionReady: Boolean,
    router: NotificationRouter,
    readReceipts: NotificationReadReceipts,
) {
    val pendingTap by router.pending.collectAsState()
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination
    val isStarting = current.isStarting
    val isMemberArea = current.isMemberArea
    val isLogin = current?.hasRoute(LoginRoute::class) == true
    // Not the effect's own scope: consuming the tap restarts the effect.
    val scope = rememberCoroutineScope()
    LaunchedEffect(pendingTap, isStarting, isMemberArea, isSessionReady, isLogin) {
        val destination = pendingTap ?: return@LaunchedEffect
        when (pendingTapAction(isStarting, isMemberArea, isSessionReady, isLogin, destination.waitsForLogin)) {
            PendingTapAction.Wait -> Unit
            PendingTapAction.Drop -> router.consume()
            PendingTapAction.Open -> {
                router.consume()
                if (destination is NotificationDestination.Pushed) {
                    destination.notificationPublicId?.let { id -> scope.launch { readReceipts.markRead(id) } }
                }
                when (destination) {
                    NotificationDestination.Attendance ->
                        navController.navigate(AttendanceRoute) { launchSingleTop = true }
                    is NotificationDestination.Rsvp ->
                        navController.openRsvpFromTap(destination.publicId)
                    is NotificationDestination.ServeOpportunity ->
                        navController.openServeDetailFromTap(destination.publicId)
                }
            }
        }
    }
}

private fun NavHostController.openRsvpFromTap(publicId: String) {
    val onRsvp = currentDestination?.hasRoute(RsvpRoute::class) == true
    navigate(RsvpRoute(publicId)) {
        // Replaced for the same reason as below: the open list may not know the new RSVP yet.
        if (onRsvp) popUpTo<RsvpRoute> { inclusive = true }
    }
}

private fun NavHostController.openServeDetailFromTap(publicId: String) {
    val onServeDetail = currentDestination?.hasRoute(ServeDetailRoute::class) == true
    navigate(ServeDetailRoute(publicId)) {
        // Replaced, not launchSingleTop: that would keep the open
        // detail's ViewModel and with it the other opportunity.
        if (onServeDetail) popUpTo<ServeDetailRoute> { inclusive = true }
    }
}

/** From a missing opportunity to the list. Opened from a notification, the list is not behind it. */
internal fun NavHostController.showServeListFromDetail() {
    val fromList = previousBackStackEntry?.destination?.hasRoute(ServeListRoute::class) == true
    if (fromList) {
        popBackStack()
    } else {
        navigate(ServeListRoute) {
            popUpTo<ServeDetailRoute> { inclusive = true }
        }
    }
}

package com.hanmaum.dn.mobile.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute

private typealias TransitionScope = AnimatedContentTransitionScope<NavBackStackEntry>

/** Slide the announcement over a stationary, opaque inbox, including while it loads. */
internal object NotificationMotion {
    val slide = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 400f,
        visibilityThreshold = IntOffset.VisibilityThreshold,
    )

    private fun matches(inbox: NavBackStackEntry, detail: NavBackStackEntry) =
        inbox.destination.hasRoute<NotificationsRoute>() &&
            detail.destination.hasRoute<AnnouncementDetailRoute>() &&
            detail.toRoute<AnnouncementDetailRoute>().fromNotifications

    val enter: TransitionScope.() -> EnterTransition? = {
        if (matches(initialState, targetState)) slideInHorizontally(slide) { it } else null
    }
    val exit: TransitionScope.() -> ExitTransition? = {
        if (matches(initialState, targetState)) ExitTransition.KeepUntilTransitionsFinished else null
    }
    val popEnter: TransitionScope.() -> EnterTransition? = {
        if (matches(targetState, initialState)) EnterTransition.None else null
    }
    val popExit: TransitionScope.() -> ExitTransition? = {
        if (matches(targetState, initialState)) slideOutHorizontally(slide) { it } else null
    }
}

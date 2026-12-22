package com.hanmaum.dn.mobile.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme

// Start navigation after the dock has faded by half, about 35 ms at normal speed.
internal const val DockNavigationAlpha = 0.5f
internal val dockFade = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 2400f, visibilityThreshold = 0.04f)

internal val navigationSlide = spring<IntOffset>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 400f,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

@Composable
internal fun AppNavHost(
    controller: NavHostController,
    startDestination: Any,
    useAndroidMotion: Boolean,
    builder: NavGraphBuilder.() -> Unit,
) {
    val modifier = Modifier.fillMaxSize()
    if (!useAndroidMotion) {
        NavHost(controller, startDestination, modifier, builder = builder)
        return
    }

    // Only the foreground slides. Keep the screen below it opaque and cover the
    // window with the theme canvas even if a gesture interrupts navigation.
    NavHost(
        navController = controller,
        startDestination = startDestination,
        modifier = modifier.background(DnTheme.colors.canvas),
        enterTransition = { slideInHorizontally(navigationSlide) { width -> width } },
        exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { slideOutHorizontally(navigationSlide) { width -> width } },
        builder = builder,
    )
}

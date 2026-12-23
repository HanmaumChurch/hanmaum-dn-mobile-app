package com.hanmaum.dn.mobile.core.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import kotlin.reflect.KClass

/** The five main screens in fixed dock order. Every other screen is a subpage without the dock (HDT-243). */
sealed class TopLevelDestination<T : Any>(
    val routeClass: KClass<T>,
    val routeInstance: T,
    val icon: ImageVector,
) {
    data object Home : TopLevelDestination<HomeRoute>(
        routeClass = HomeRoute::class,
        routeInstance = HomeRoute,
        icon = DnIcons.Home,
    )

    data object News : TopLevelDestination<AnnouncementListRoute>(
        routeClass = AnnouncementListRoute::class,
        routeInstance = AnnouncementListRoute,
        icon = DnIcons.News,
    )

    data object Calendar : TopLevelDestination<CalendarRoute>(
        routeClass = CalendarRoute::class,
        routeInstance = CalendarRoute,
        icon = DnIcons.Calendar,
    )

    data object About : TopLevelDestination<AboutRoute>(AboutRoute::class, AboutRoute, DnIcons.Info)

    data object Menu : TopLevelDestination<MenuRoute>(MenuRoute::class, MenuRoute, DnIcons.ListBulleted)

    companion object {
        // A tab can be referenced before its parent class finishes initializing.
        val all: List<TopLevelDestination<*>> by lazy { listOf(Home, News, Calendar, About, Menu) }

        /** The tab a screen belongs to, or null on a subpage. */
        fun of(destination: NavDestination?): TopLevelDestination<*>? =
            all.firstOrNull { destination?.hasRoute(it.routeClass) == true }
    }
}

internal enum class DockAction { Stay, Pop, Push, Switch }

internal fun dockAction(
    current: TopLevelDestination<*>?,
    previous: TopLevelDestination<*>?,
    selected: TopLevelDestination<*>,
): DockAction = when (selected) {
    current -> DockAction.Stay
    // About must return to its opener, even when Menu was opened from About.
    TopLevelDestination.About -> DockAction.Push
    previous -> DockAction.Pop
    else -> DockAction.Switch
}

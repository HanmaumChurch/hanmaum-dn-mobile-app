package com.hanmaum.dn.mobile.core.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import kotlin.reflect.KClass

/** Fixed dock order. */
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
    }
}

/**
 * Menu links that keep the dock regardless of which entry point opened them.
 * 양육 and 단기 사역 are plain subpages without it, as designed; HDT-243 decides about the rest.
 */
internal val menuPageRoutes: Set<KClass<*>> = setOf(
    BulletinRoute::class, AttendanceRoute::class,
    FloorPlanRoute::class, NotificationsRoute::class, ProfileRoute::class,
    FaithLifeRoute::class, MyApplicationsRoute::class, RsvpRoute::class, SettingsRoute::class,
)

/** Pages under 소개 keep the dock with 소개 active; the team detail is a page of its own. */
internal val aboutPageRoutes: Set<KClass<*>> = setOf(MinistryListRoute::class)

internal fun NavDestination.isAboutPage(): Boolean = aboutPageRoutes.any { hasRoute(it) }

internal fun NavDestination.isMenuPage(): Boolean = menuPageRoutes.any { hasRoute(it) }

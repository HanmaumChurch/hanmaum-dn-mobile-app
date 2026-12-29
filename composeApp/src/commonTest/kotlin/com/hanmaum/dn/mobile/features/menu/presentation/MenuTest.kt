package com.hanmaum.dn.mobile.features.menu.presentation

import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.navigation.*
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MenuTest {
    @Test
    fun eachMenuAndDockIconIdentifiesOnlyOneScreen() {
        val items = menuGroups(KoStrings).flatMap { it.items }
        val menu = items.map { (it.icon ?: requireNotNull(it.artwork)) to it.route }
        val dock = TopLevelDestination.all.map { it.icon to it.routeInstance }

        (menu + dock).groupBy({ it.first }, { it.second }).forEach { (_, routes) ->
            assertEquals(1, routes.distinct().size, "Icon shared by $routes")
        }

        // The two reading shortcuts open Home but represent separate actions.
        for (tab in TopLevelDestination.all.filterNot { it == TopLevelDestination.Home }) {
            items.filter { it.route == tab.routeInstance }.forEach { assertEquals(tab.icon, it.icon) }
        }
    }

    @Test
    fun aboutUsesInformationIconInMenuAndDock() {
        val about = menuGroups(KoStrings).flatMap { it.items }.single { it.route == AboutRoute }
        assertEquals(DnIcons.Info, TopLevelDestination.About.icon)
        assertEquals(DnIcons.Info, about.icon)
    }

    @Test
    fun faithLifeStartsTheLastRow() {
        val row = menuGroups(KoStrings).last().items.chunked(4).last()
        assertEquals(listOf("믿음 생활", "신청 확인"), row.take(2).map { it.label })
        assertEquals(listOf(FaithLifeRoute, MyApplicationsRoute, RsvpRoute(), SettingsRoute), row.map { it.route })
    }

    @Test
    fun koreanReadingLabelsMatchHome() {
        val readings = menuGroups(KoStrings).first().items.take(2)
        assertEquals(listOf("큐티 말씀", "암송 말씀"), readings.map { it.label })
    }

    @Test
    fun readingShortcutsShareHomeAndOtherLinksUseTheirFeatureRoutes() {
        for (strings in listOf(KoStrings, EnStrings)) {
            val groups = menuGroups(strings)
            assertEquals(listOf(strings.menuWorship, strings.menuCommunity, strings.menuMore), groups.map { it.title })
            val items = groups.flatMap { it.items }
            assertEquals(SettingsRoute, items.last().route)
            assertEquals(strings.verseTodayTitle, items.first().label)
            assertEquals(strings.verseWeeklyTitle, items[1].label)
            assertTrue(items.none { it.route == AlbumsRoute })
            assertTrue(items.all { it.label.isNotBlank() && (it.icon != null) != (it.artwork != null) })
            assertEquals(items.size, items.map { it.label }.distinct().size)
            assertEquals(listOf(HomeRoute, HomeRoute, BulletinRoute(), AttendanceRoute),
                groups[0].items.map { it.route })
            assertEquals(listOf(AnnouncementListRoute, CalendarRoute, AboutRoute,
                ServeListRoute),
                groups[1].items.map { it.route })
            assertEquals(listOf(NurtureListRoute,
                FloorPlanRoute, NotificationsRoute, ProfileRoute,
                FaithLifeRoute, MyApplicationsRoute, RsvpRoute(), SettingsRoute), groups[2].items.map { it.route })
        }
    }
}

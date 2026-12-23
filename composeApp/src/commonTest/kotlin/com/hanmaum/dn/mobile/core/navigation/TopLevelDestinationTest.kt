package com.hanmaum.dn.mobile.core.navigation

import com.hanmaum.dn.mobile.core.i18n.AppStrings
import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.navigation.TopLevelDestination.About
import com.hanmaum.dn.mobile.core.navigation.TopLevelDestination.Calendar
import com.hanmaum.dn.mobile.core.navigation.TopLevelDestination.Home
import com.hanmaum.dn.mobile.core.navigation.TopLevelDestination.Menu
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TopLevelDestinationTest {

    @Test
    fun aboutPreservesItsOpener() {
        assertEquals(DockAction.Push, dockAction(Home, null, About))
        assertEquals(DockAction.Push, dockAction(Calendar, Home, About))
        assertEquals(DockAction.Push, dockAction(Menu, About, About))
        assertEquals(DockAction.Stay, dockAction(About, Menu, About))
    }

    @Test
    fun otherTabsStillPopToThePreviousTabOrSwitchAboveHome() {
        assertEquals(DockAction.Pop, dockAction(About, Calendar, Calendar))
        assertEquals(DockAction.Switch, dockAction(About, Calendar, Menu))
    }

    @Test
    fun dockOrderIsFixed() {
        assertEquals(
            listOf(HomeRoute, AnnouncementListRoute, CalendarRoute, AboutRoute, MenuRoute),
            TopLevelDestination.all.map { it.routeInstance },
        )
    }

    @Test
    fun `every destination has its own icon`() {
        val icons = TopLevelDestination.all.map { it.icon }
        assertEquals(icons.size, icons.distinct().size, "Two tabs share an icon")
    }

    @Test
    fun `every locale labels every tab`() {
        // Labels moved out of the destination and into AppStrings, so a new
        // locale that forgets a tab has to fail here.
        listOf<AppStrings>(EnStrings, KoStrings).forEach { s ->
            listOf(s.navHome, s.navNews, s.navCalendar, s.ministryAbout, s.navMenu).forEach { label ->
                assertTrue(label.isNotBlank(), "Blank tab label in $s")
            }
        }
    }

    @Test
    fun `Home routeClass is HomeRoute`() {
        assertEquals(HomeRoute::class, TopLevelDestination.Home.routeClass)
    }

    @Test
    fun `News routeClass is AnnouncementListRoute`() {
        assertEquals(AnnouncementListRoute::class, TopLevelDestination.News.routeClass)
    }

    @Test
    fun `Calendar routeClass is CalendarRoute`() {
        assertEquals(CalendarRoute::class, TopLevelDestination.Calendar.routeClass)
    }

    @Test
    fun aboutAndMenuHaveTheirOwnRoutes() {
        assertEquals(AboutRoute::class, TopLevelDestination.About.routeClass)
        assertEquals(MenuRoute::class, TopLevelDestination.Menu.routeClass)
    }
}

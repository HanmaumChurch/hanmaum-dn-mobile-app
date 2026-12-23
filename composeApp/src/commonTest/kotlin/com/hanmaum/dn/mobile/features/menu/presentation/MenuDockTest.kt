package com.hanmaum.dn.mobile.features.menu.presentation

import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.navigation.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MenuDockTest {
    private val groups = menuGroups(KoStrings)

    @Test
    fun onlyTheFiveMainScreensAreInTheDock() {
        assertEquals(
            listOf(HomeRoute, AnnouncementListRoute, CalendarRoute, AboutRoute, MenuRoute),
            TopLevelDestination.all.map { it.routeInstance },
        )
    }

    @Test
    fun aScreenThatIsNoTabHasNoDock() {
        assertNull(TopLevelDestination.of(null))
    }

    @Test
    fun servingAndTrainingHaveIndependentDestinations() {
        assertEquals(ServeListRoute, groups[1].items.last().route)
        assertEquals(NurtureListRoute, groups[2].items.first().route)
    }

    @Test
    fun notificationsUseTheHomeInbox() {
        val inbox = groups.flatMap { it.items }.single { it.label == KoStrings.notifications }
        assertEquals(NotificationsRoute, inbox.route)
    }
}

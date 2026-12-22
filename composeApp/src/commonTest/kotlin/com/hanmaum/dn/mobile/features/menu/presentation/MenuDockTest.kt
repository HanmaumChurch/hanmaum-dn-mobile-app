package com.hanmaum.dn.mobile.features.menu.presentation

import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.navigation.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MenuDockTest {
    private val groups = menuGroups(KoStrings)

    @Test
    fun menuLinksKeepTheDockExceptTrainingAndServing() {
        val tabs = TopLevelDestination.all.map { it.routeClass }.toSet()
        val links = groups.flatMap { it.items }.map { it.route::class }.toSet()
        val withoutDock = setOf(NurtureListRoute::class, ServeListRoute::class)
        assertEquals(links - tabs - withoutDock, menuPageRoutes)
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
        assertTrue(NotificationsRoute::class in menuPageRoutes)
    }

    @Test
    fun theTeamListBelongsToAboutNotToMenu() {
        assertTrue(MinistryListRoute::class in aboutPageRoutes)
        assertTrue(aboutPageRoutes.none { it in menuPageRoutes })
    }
}

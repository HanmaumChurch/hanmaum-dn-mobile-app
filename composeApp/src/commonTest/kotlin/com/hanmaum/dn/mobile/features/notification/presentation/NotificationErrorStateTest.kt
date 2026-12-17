package com.hanmaum.dn.mobile.features.notification.presentation

import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.navigation.AnnouncementDetailRoute
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationErrorStateTest {
    @Test
    fun onlyNotificationRoutesOptInAndSurviveRestoration() {
        assertFalse(Json.decodeFromString<AnnouncementDetailRoute>("""{"id":"a"}""").fromNotifications)
        val route = AnnouncementDetailRoute("a", fromNotifications = true)
        assertTrue(Json.decodeFromString<AnnouncementDetailRoute>(Json.encodeToString(route)).fromNotifications)
    }

    @Test
    fun onlyMissingAnnouncementsOfferReturnInsteadOfRetry() {
        for (strings in listOf(EnStrings, KoStrings)) {
            assertEquals(strings.announcementUnavailableTitle, NotificationError.Unavailable.title(strings))
            assertEquals(strings.backToNotifications, NotificationError.Unavailable.actionLabel(strings))
            assertEquals(strings.notificationsError, NotificationError.Inbox.title(strings))
            assertEquals(strings.errorRetry, NotificationError.Inbox.actionLabel(strings))
            assertEquals(strings.errorRetry, NotificationError.Load.actionLabel(strings))
        }
    }
}

package com.hanmaum.dn.mobile.features.notification.presentation

import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnDarkColors
import com.hanmaum.dn.mobile.core.presentation.theme.DnLightColors
import com.hanmaum.dn.mobile.features.announcement.presentation.announcementStyle
import com.hanmaum.dn.mobile.features.notification.data.model.NotificationResponse
import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationType
import com.hanmaum.dn.mobile.features.notification.presentation.components.notificationStyle
import com.hanmaum.dn.mobile.features.notification.presentation.components.unreadDot
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotificationStyleTest {
    @Test
    fun newsCategoriesMatchTheNewsPageInBothThemes() {
        for (c in listOf(DnLightColors, DnDarkColors)) {
            for (category in listOf("NOTICE", "MINISTRY", "EVENT")) {
                val news = c.announcementStyle(category)
                val style = c.notificationStyle(NotificationType.ANNOUNCEMENT, category, KoStrings)
                assertEquals(news.symbol, style.symbol)
                assertEquals(news.ink, style.ink)
                assertEquals(news.background, style.container)
            }
            val rsvp = c.notificationStyle(NotificationType.EVENT, "EVENT", KoStrings)
            assertEquals(DnIcons.Ticket, rsvp.vector)
            assertEquals(c.textSecondary, rsvp.ink)
            val serve = c.notificationStyle(NotificationType.SERVE_OPPORTUNITY, null, KoStrings)
            assertEquals(DnIcons.Users, serve.vector)
            assertEquals(c.blue, serve.ink)
            val release = c.notificationStyle(NotificationType.RELEASE_NOTE, null, KoStrings)
            val releaseNews = c.announcementStyle("RELEASE_NOTE")
            assertEquals(releaseNews.symbol, release.symbol)
            assertEquals(releaseNews.ink, release.ink)
            assertEquals(releaseNews.background, release.container)
            assertEquals(c.violet, release.ink)
            assertEquals(c.violet, c.unreadDot(NotificationType.RELEASE_NOTE))
            for (type in NotificationType.entries - NotificationType.RELEASE_NOTE) {
                assertEquals(c.red, c.unreadDot(type), type.name)
            }
        }
    }

    @Test
    fun categorySurvivesMappingAndOlderResponsesRemainReadable() {
        val fields = """"publicId":"id","type":"ANNOUNCEMENT","title":"A","body":"B","createdAt":"2026-07-16T10:00:00Z""""
        val current = Json.decodeFromString<NotificationResponse>("""{$fields,"announcementCategory":"MINISTRY"}""")
        assertEquals("MINISTRY", current.toDomain().announcementCategory)
        val old = Json.decodeFromString<NotificationResponse>("{$fields}").toDomain()
        assertNull(old.announcementCategory)
        for (category in listOf(null, "FUTURE")) {
            assertNull(DnDarkColors.notificationStyle(old.type, category, KoStrings).symbol)
        }
    }
}

package com.hanmaum.dn.mobile.features.announcement.presentation

import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.features.announcement.domain.model.Announcement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** HDN-356: the 게시 기간 must not show up as "일시" in the 공지 detail. */
class AnnouncementKeyFactsTest {

    private fun announcement(location: String? = null, contact: String? = null) = Announcement(
        id = "a1", title = "t", body = "b",
        startAt = "2026-12-10", endAt = "2027-01-31", isPinned = false, category = "EVENT",
        location = location, contact = contact,
    )

    private fun facts(item: Announcement) = item.keyFacts(KoStrings).map { (_, label, value) -> label to value }

    @Test
    fun withoutPlaceAndContactThereIsNoFactsBlock() {
        assertTrue(facts(announcement()).isEmpty())
    }

    @Test
    fun blankPlaceAndContactCountAsMissing() {
        assertTrue(facts(announcement(location = " ", contact = "")).isEmpty())
    }

    @Test
    fun placeAndContactAreShownButNoDateRow() {
        val rows = facts(announcement(location = "본당", contact = "010-1234-5678"))

        assertEquals(
            listOf(KoStrings.nurturePlace to "본당", KoStrings.rejectedContactLabel to "010-1234-5678"),
            rows,
        )
        assertTrue(rows.none { it.first == KoStrings.labelWhen })
    }
}

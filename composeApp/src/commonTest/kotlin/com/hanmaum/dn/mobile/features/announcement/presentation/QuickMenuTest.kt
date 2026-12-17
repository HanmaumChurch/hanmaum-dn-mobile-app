package com.hanmaum.dn.mobile.features.announcement.presentation

import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import kotlin.test.Test
import kotlin.test.assertEquals

class QuickMenuTest {
    @Test
    fun servingFollowsNurtureAndEachShortcutHasItsOwnAction() {
        for (strings in listOf(KoStrings, EnStrings)) {
            val clicks = mutableListOf<String>()
            val entries = quickMenuEntries(
                strings,
                onNurtureClick = { clicks.add("nurture") },
                onServeClick = { clicks.add("serve") },
                onFloorPlanClick = {},
                onAttendanceClick = {},
                onCommunityClick = {},
                onBulletinClick = {},
            )
            assertEquals(strings.nurtureTitle, entries[1].first)
            assertEquals(strings.serveTitle, entries[2].first)
            entries[2].second()
            entries[1].second()
            assertEquals(listOf("serve", "nurture"), clicks)
        }
    }
}

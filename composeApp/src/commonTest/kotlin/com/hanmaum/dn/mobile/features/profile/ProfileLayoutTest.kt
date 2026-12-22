package com.hanmaum.dn.mobile.features.profile

import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.presentation.theme.ProfileLayout
import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileLayoutTest {
    @Test
    fun cardsLeaveRoomForCenteredLogoutAboveDock() {
        // Available height excludes the top bar and dock, including their safe areas.
        assertEquals(106.dp, ProfileLayout.cardMinHeight(630.dp, 30.dp, 14.dp))
        assertEquals(116.dp, ProfileLayout.cardMinHeight(630.dp, 30.dp, null))
    }

    @Test
    fun tallScreensKeepDesignHeightAndSmallScreensScroll() {
        assertEquals(128.dp, ProfileLayout.cardMinHeight(800.dp, 30.dp, 14.dp))
        assertEquals(96.dp, ProfileLayout.cardMinHeight(420.dp, 48.dp, 24.dp))
    }
}

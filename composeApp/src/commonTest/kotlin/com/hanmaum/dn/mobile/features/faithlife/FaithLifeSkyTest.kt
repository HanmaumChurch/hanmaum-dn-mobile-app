package com.hanmaum.dn.mobile.features.faithlife

import androidx.compose.ui.geometry.Offset
import com.hanmaum.dn.mobile.core.presentation.theme.skyLightCenter
import kotlin.test.Test
import kotlin.test.assertEquals

class FaithLifeSkyTest {
    @Test
    fun daylightMatchesTheFigmaFrameAndTracksStatusBarInsets() {
        assertEquals(Offset(349f, 100f), skyLightCenter(393f, 54f, 1f, dark = false))
        assertEquals(Offset(349f, 70f), skyLightCenter(393f, 24f, 1f, dark = false))
    }

    @Test
    fun nightKeepsTheMoonNearTheRightEdgeAtDoubleDensity() {
        assertEquals(Offset(726f, 200f), skyLightCenter(786f, 108f, 2f, dark = true))
    }
}

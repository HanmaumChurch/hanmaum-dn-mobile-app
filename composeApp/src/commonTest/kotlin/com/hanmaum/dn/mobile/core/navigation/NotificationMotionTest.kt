package com.hanmaum.dn.mobile.core.navigation

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.unit.IntOffset
import com.hanmaum.dn.mobile.core.presentation.theme.DnDarkColors
import com.hanmaum.dn.mobile.core.presentation.theme.DnLightColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotificationMotionTest {
    @Test
    fun navigationBackdropIsOpaqueInBothThemes() {
        assertEquals(1f, DnDarkColors.canvas.alpha)
        assertEquals(1f, DnLightColors.canvas.alpha)
    }

    @Test
    fun detailSlidesWithoutReversingOrOvershootingEitherEdge() {
        for (width in listOf(720, 1080, 1440)) {
            for ((start, end) in listOf(width to 0, 0 to width)) {
                val animation = TargetBasedAnimation(
                    NotificationMotion.slide, IntOffset.VectorConverter,
                    IntOffset(start, 0), IntOffset(end, 0),
                )
                var previous = start
                for (time in 0L..animation.durationNanos step 8_000_000L) {
                    val x = animation.getValueFromNanos(time).x
                    assertTrue(if (end == 0) x in 0..previous else x in previous..width)
                    previous = x
                }
                assertEquals(end, animation.getValueFromNanos(animation.durationNanos).x)
            }
        }
    }
}

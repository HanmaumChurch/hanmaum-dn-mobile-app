package com.hanmaum.dn.mobile.core.navigation

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.unit.IntOffset
import com.hanmaum.dn.mobile.core.presentation.theme.DnDarkColors
import com.hanmaum.dn.mobile.core.presentation.theme.DnLightColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NavigationMotionTest {
    @Test
    fun navigationBackdropIsOpaqueInBothThemes() {
        assertEquals(1f, DnDarkColors.canvas.alpha)
        assertEquals(1f, DnLightColors.canvas.alpha)
    }

    @Test
    fun dockDissolvesInBothDirectionsBeforeThePageSlideFinishes() {
        val slide = TargetBasedAnimation(navigationSlide, IntOffset.VectorConverter, IntOffset(1080, 0), IntOffset.Zero)
        for ((start, end) in listOf(1f to 0f, 0f to 1f)) {
            val fade = TargetBasedAnimation(dockFade, Float.VectorConverter, start, end)
            assertTrue(fade.durationNanos < slide.durationNanos)
            val opacity = fade.getValueFromNanos(50_000_000L)
            if (end == 0f) {
                assertTrue(fade.getValueFromNanos(16_000_000L) > DockNavigationAlpha)
                assertTrue(opacity <= DockNavigationAlpha)
            }
            assertTrue(opacity > 0f && opacity < 1f)
            assertTrue(kotlin.math.abs(opacity - end) < 0.35f)
            assertTrue(fade.durationNanos <= 120_000_000L)
            assertEquals(end, fade.getValueFromNanos(fade.durationNanos))
        }
    }

    @Test
    fun navigationSlidesWithoutReversingOrOvershootingEitherEdge() {
        for (width in listOf(720, 1080, 1440)) {
            for ((start, end) in listOf(width to 0, 0 to width)) {
                val animation = TargetBasedAnimation(
                    navigationSlide, IntOffset.VectorConverter,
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

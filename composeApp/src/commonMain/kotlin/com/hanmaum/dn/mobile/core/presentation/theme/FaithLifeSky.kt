package com.hanmaum.dn.mobile.core.presentation.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Full-page Figma artwork. Keep the sun clear of system icons on shorter screens.
internal object FaithLifeDaylight {
    val sky = Brush.verticalGradient(
        0f to Color(0xFF95D2FF),
        .27f to Color(0xFFC5ECFF),
        .48f to Color(0xFFFFF6D8),
        .73f to Color(0xFFE0F1F4),
        1f to Color(0xFFDBEFF2),
    )
    val islandShadow = Color(0xFF507D81)

    fun sun(center: Offset, radius: Float) = Brush.radialGradient(
        0f to Color(0xFFFFF9D1),
        .14f to Color(0xFFFFE289),
        .18f to Color(0xFFFFCC58),
        .19f to Color(0xB8FFF4B7),
        .29f to Color(0x57FFF4B7),
        1f to Color(0x00FFF4B7),
        center = center, radius = radius,
    )

    fun haze(center: Offset, radius: Float) = Brush.radialGradient(
        listOf(Color(0xC2FFFFED), Color(0x00FFFBDA)), center = center, radius = radius,
    )
}

internal fun skyLightCenter(width: Float, topInset: Float, unit: Float, dark: Boolean): Offset =
    Offset(width - (if (dark) 30 else 44) * unit, topInset + 46 * unit)

// Painted once behind the fixed toolbar and the scrolling body, including records.
internal fun Modifier.faithLifeSky(colors: DnColors, topInset: Dp) = drawWithCache {
    val unit = minOf(size.width / 393f, 1.dp.toPx()).coerceAtLeast(.01f)
    val top = topInset.toPx()
    val center = skyLightCenter(size.width, top, unit, colors.isDark)
    if (colors.isDark) {
        val star = colors.amber.copy(alpha = .65f)
        onDrawBehind {
            drawRect(colors.mediaBackdrop)
            drawCircle(colors.amber, 12 * unit, center)
            drawCircle(colors.mediaBackdrop, 11 * unit, center + Offset(5 * unit, -4 * unit))
            repeat(30) { i ->
                val x = ((i * 37 + 9) % 101) / 101f
                val y = ((i * 53 + 7) % 97) / 97f
                if (x < .1f || x > .9f || y > .25f) {
                    drawCircle(star, (if (i % 5 == 0) 1.4f else .7f) * unit,
                        Offset(x * size.width, top + y * size.height * .55f))
                }
            }
        }
    } else {
        val sun = FaithLifeDaylight.sun(center, 92 * unit)
        val haze = FaithLifeDaylight.haze(Offset(size.width * 83 / 393, size.height * 422 / 972), 310 * unit)
        onDrawBehind {
            drawRect(FaithLifeDaylight.sky)
            drawRect(haze)
            drawRect(sun)
        }
    }
}

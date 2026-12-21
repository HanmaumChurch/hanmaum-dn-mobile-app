package com.hanmaum.dn.mobile.core.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.hanmaum.dn.mobile.core.presentation.theme.AppMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext

/** Created for a local completion only. Restored records render their final state immediately. */
internal class CompletionMotion {
    val bounce = Animatable(0f)
    val check = Animatable(0f)
    val fill = Animatable(0f)
    val burst = Animatable(0f)
    val label = Animatable(0f)

    suspend fun attendance() {
        coroutineScope {
            launch { bounce.animateTo(1f, AppMotion.attendance) }
            launch {
                pause(90)
                check.animateTo(1f, AppMotion.attendanceCheck)
            }
            launch {
                pause(90)
                burst.animateTo(1f, AppMotion.attendanceBurst)
            }
            pause(560)
            fill.animateTo(1f, AppMotion.attendanceFill)
        }
        // Keep the label off both the green trail and the moving edge of the wipe.
        label.animateTo(1f, AppMotion.attendanceLabel)
    }

    suspend fun verseStreak() = coroutineScope {
        launch { check.animateTo(1f, AppMotion.verseStreak) }
        pause(260)
        fill.animateTo(1f, AppMotion.verseStreak)
    }

    private suspend fun pause(millis: Long) {
        val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        delay((millis * scale).toLong())
    }
}

internal fun DrawScope.drawCompletionCheck(color: Color, progress: Float) {
    val start = Offset(size.width * .20f, size.height * .51f)
    val bend = Offset(size.width * .41f, size.height * .72f)
    val end = Offset(size.width * .82f, size.height * .30f)
    val width = size.minDimension * .12f
    if (progress > 0f) {
        drawLine(color, start, start + (bend - start) * (progress * 3f).coerceAtMost(1f), width, StrokeCap.Round)
    }
    if (progress > 1f / 3f) {
        val fraction = ((progress * 3f - 1f) / 2f).coerceAtMost(1f)
        drawLine(color, bend, bend + (end - bend) * fraction, width, StrokeCap.Round)
    }
}

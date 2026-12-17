package com.hanmaum.dn.mobile

import androidx.compose.runtime.MonotonicFrameClock
import com.hanmaum.dn.mobile.core.presentation.components.CompletionMotion
import com.hanmaum.dn.mobile.core.presentation.theme.AppMotion
import com.hanmaum.dn.mobile.features.attendance.presentation.components.shouldCheckIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CompletionMotionTest {
    private fun TestScope.clock() = object : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            delay(16)
            return onFrame(currentTime * 1_000_000L)
        }
    }

    @Test
    fun attendanceRequiresMoreThanThreeQuarters() {
        assertFalse(shouldCheckIn(.75f))
        assertTrue(shouldCheckIn(.751f))
        assertEquals(.40f, AppMotion.attendance.dampingRatio)
        assertEquals(350f, AppMotion.attendance.stiffness)
    }

    @Test
    fun checkAndBurstPrecedeWipeAndLabelIsLast() = runTest {
        val motion = CompletionMotion()
        val animation = launch(clock()) { motion.attendance() }
        advanceTimeBy(300)
        assertTrue(motion.check.value > 0f)
        assertTrue(motion.burst.value > 0f)
        assertEquals(0f, motion.fill.value)
        advanceTimeBy(400)
        assertTrue(motion.fill.value > 0f)
        assertEquals(0f, motion.label.value)
        animation.join()
        assertEquals(1f, motion.fill.value)
        assertEquals(1f, motion.label.value)
    }

    @Test
    fun cancelledMarkDoesNotCompleteItsFill() = runTest {
        val motion = CompletionMotion()
        val animation = launch(clock()) { motion.quietTime() }
        advanceTimeBy(180)
        animation.cancel()
        animation.join()
        assertEquals(0f, motion.fill.value)
    }

    @Test
    fun quietTimeDrawsBeforeFilling() = runTest {
        assertEquals(.93f, AppMotion.quietTime.dampingRatio)
        assertEquals(165f, AppMotion.quietTime.stiffness)
        val motion = CompletionMotion()
        val animation = launch(clock()) { motion.quietTime() }
        advanceTimeBy(250)
        assertTrue(motion.check.value > 0f)
        assertEquals(0f, motion.fill.value)
        advanceTimeBy(150)
        assertTrue(motion.fill.value > 0f && motion.fill.value < 1f)
        animation.join()
        assertEquals(1f, motion.fill.value)
    }
}

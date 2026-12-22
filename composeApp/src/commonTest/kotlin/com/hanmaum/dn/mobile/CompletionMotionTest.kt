package com.hanmaum.dn.mobile

import androidx.compose.runtime.MonotonicFrameClock
import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.presentation.components.CompletionMotion
import com.hanmaum.dn.mobile.core.presentation.theme.AppMotion
import com.hanmaum.dn.mobile.features.attendance.presentation.components.canSlideToCheckIn
import com.hanmaum.dn.mobile.features.attendance.presentation.components.shouldCheckIn
import com.hanmaum.dn.mobile.features.verse.domain.model.VerseRecordKind
import com.hanmaum.dn.mobile.features.verse.presentation.components.markLabel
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
    fun sliderOnlyAllowsAnAvailableUnconfirmedService() {
        assertTrue(canSlideToCheckIn(enabled = true, checkedIn = false, isBusy = false))
        assertFalse(canSlideToCheckIn(enabled = true, checkedIn = true, isBusy = false))
        assertFalse(canSlideToCheckIn(enabled = true, checkedIn = false, isBusy = true))
        assertFalse(canSlideToCheckIn(enabled = false, checkedIn = false, isBusy = false))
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
        val animation = launch(clock()) { motion.verseStreak() }
        advanceTimeBy(180)
        animation.cancel()
        animation.join()
        assertEquals(0f, motion.fill.value)
    }

    @Test
    fun streakButtonsIdentifyTheCorrectPracticeInBothLanguages() {
        for (strings in listOf(EnStrings, KoStrings)) {
            assertEquals(strings.markRecitation, VerseRecordKind.RECITATION.markLabel(strings))
            assertEquals(strings.markQuietTime, VerseRecordKind.QUIET_TIME.markLabel(strings))
            assertFalse(strings.markRecitation == strings.markQuietTime)
        }
    }

    @Test
    fun verseStreakDrawsBeforeFilling() = runTest {
        assertEquals(.93f, AppMotion.verseStreak.dampingRatio)
        assertEquals(165f, AppMotion.verseStreak.stiffness)
        val motion = CompletionMotion()
        val animation = launch(clock()) { motion.verseStreak() }
        advanceTimeBy(250)
        assertTrue(motion.check.value > 0f)
        assertEquals(0f, motion.fill.value)
        advanceTimeBy(150)
        assertTrue(motion.fill.value > 0f && motion.fill.value < 1f)
        animation.join()
        assertEquals(1f, motion.fill.value)
    }
}

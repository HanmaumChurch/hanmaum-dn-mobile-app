package com.hanmaum.dn.mobile.features.faithlife

import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.features.faithlife.domain.model.*
import com.hanmaum.dn.mobile.core.i18n.FaithMinistry
import com.hanmaum.dn.mobile.features.faithlife.presentation.FaithLifeState
import kotlinx.datetime.LocalDate
import kotlin.test.*

class FaithLifeTest {
    private val today = LocalDate(2026, 12, 20)
    private fun life(total: Long?, courses: Set<String> = emptySet()) = FaithLife(
        today, LocalDate(2020, 3, 10), Streak(0, null, total),
        Streak(365, 365, 500), Streak(365, 365, 500), courses, emptyList(),
    )

    @Test
    fun onlyLifetimeSundaysDetermineGrowthEvenAfterStreakReset() {
        assertEquals(Growth.SEED, life(null).stage)
        assertNull(life(null).attendance?.total)
        for ((stage, counts) in listOf(
            Growth.SEED to listOf(0L, 11L),
            Growth.SPROUT to listOf(12L, 35L),
            Growth.YOUNG to listOf(36L, 103L),
            Growth.MATURE to listOf(104L, 300L),
        )) counts.forEach { assertEquals(stage, life(it).stage) }
    }

    @Test
    fun seedIsVisibleBeforeLoadingAndOnFailureWithoutInventingStatistics() {
        val initial = FaithLifeState()
        assertEquals(Growth.SEED, initial.stage)
        val failed = initial.copy(loading = false, failed = true)
        assertEquals(Growth.SEED, failed.stage)
        assertTrue(failed.showRetry)
        assertNull(failed.life)
        assertEquals(Growth.MATURE, failed.copy(life = life(104)).stage)
    }

    @Test
    fun decorationsAreIndependentAndAppearWhenThePlantCanCarryThem() {
        val qbs = "QT_BASIC_SEMINAR"
        val one = "ONE_ON_ONE"
        val discipleship = "YOUTH_POWER_DISCIPLESHIP"
        val courses = setOf(qbs, one, discipleship)
        assertTrue(life(0, courses).daisies)
        assertFalse(life(35, courses).flowers)
        assertFalse(life(35, courses).fruit)
        assertTrue(life(36, courses).flowers)
        assertTrue(life(36, courses).fruit)
        assertFalse(life(104, setOf(one)).fruit)
        assertFalse(life(104, setOf(discipleship)).flowers)
        assertTrue(life(104, setOf(discipleship)).fruit)
        assertFalse(life(104, setOf(discipleship)).daisies)
    }

    @Test
    fun visibleTermsPreserveRejoiningAndSortByActualDateBeforeShowingJustYear() {
        val past = (8 downTo 1).map { MinistryTerm("카풀팀", LocalDate(2020, 1, 1), LocalDate(2023, it, 1)) }
        val active = (1..4).map { MinistryTerm(if (it == 4) "카풀팀" else "team$it", LocalDate(2024, it, 1), null) }
        val all = past + active + MinistryTerm("later", LocalDate(2027, 1, 1), null)
        val state = life(36).copy(ministries = all)
        assertEquals(past.take(6).reversed(), state.past)
        assertEquals(active.takeLast(3).reversed(), state.active)
        assertEquals(all, state.ministries)
        assertEquals("DMU", FaithMinistry.from("미디어팀")?.label(KoStrings))
        assertEquals("개발팀", FaithMinistry.from("Programming")?.label(KoStrings))
    }

    @Test
    fun registrationAgeUsesSnapshotDateAndKoreanCopy() {
        val state = life(0).copy(appRegisteredOn = today)
        assertEquals("믿음 생활", KoStrings.faithLifeTitle)
        assertEquals("오늘 앱에 가입했어요", KoStrings.faithLife.age(state.age!!))
        assertNull(state.copy(appRegisteredOn = null).age)
        assertNull(state.copy(appRegisteredOn = LocalDate(2027, 1, 1)).age)
    }
}

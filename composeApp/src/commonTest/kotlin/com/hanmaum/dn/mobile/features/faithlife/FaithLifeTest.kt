package com.hanmaum.dn.mobile.features.faithlife

import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.features.faithlife.domain.model.*
import com.hanmaum.dn.mobile.core.i18n.FaithMinistry
import com.hanmaum.dn.mobile.features.faithlife.presentation.FaithLifeState
import com.hanmaum.dn.mobile.features.faithlife.presentation.heading
import kotlinx.datetime.LocalDate
import kotlin.test.*

class FaithLifeTest {
    private val today = LocalDate(2026, 12, 20)
    private fun life(total: Long?, courses: Set<String> = emptySet()) = FaithLife(
        today, LocalDate(2020, 3, 10), Streak(0, null, total),
        Streak(365, 365, 500), Streak(365, 365, 500), courses, emptyList(),
    )

    @Test
    fun onlyVerifiedLifetimeAttendanceGetsAStageHeading() {
        val strings = KoStrings.faithLife
        val initial = FaithLifeState()
        val failed = initial.copy(loading = false, failed = true)
        val legacy = life(null).copy(attendance = null, annualAttendance = 45)
        assertEquals(strings.tree, initial.heading(strings))
        assertEquals(strings.tree, failed.heading(strings))
        assertEquals(strings.tree, FaithLifeState(legacy, loading = false).heading(strings))
        assertEquals(strings.seed, FaithLifeState(life(0), loading = false).heading(strings))
        assertEquals(strings.mature, failed.copy(life = life(118)).heading(strings))
    }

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
    }

    @Test
    fun ministrySuffixesDoNotChangeTheMiniatureOrKoreanLabel() {
        val labels = mapOf(
            FaithMinistry.CARPOOL to "카풀", FaithMinistry.OUTREACH to "노방전도",
            FaithMinistry.DEVELOPMENT to "개발", FaithMinistry.REFUGE to "난민",
            FaithMinistry.PLANNING to "PO", FaithMinistry.CHOIR to "찬양대",
            FaithMinistry.WORSHIP to "찬양", FaithMinistry.MEDIA to "DMU",
            FaithMinistry.USHERS to "안내", FaithMinistry.NEWCOMERS to "새가족",
            FaithMinistry.TRAINING to "양육",
        )
        for ((team, label) in labels) {
            assertEquals(label, team.label(KoStrings))
            for (suffix in listOf("", "팀", "사역", " 사역", " 사역팀", "팀 사역")) {
                assertEquals(team, FaithMinistry.from(label + suffix), label + suffix)
            }
        }
        assertEquals(FaithMinistry.REFUGE, FaithMinistry.from(" 난민 선교팀 "))
        assertEquals(FaithMinistry.WORSHIP, FaithMinistry.from("Worship team"))
        assertNull(FaithMinistry.from("주차안내사역"))
        assertNull(FaithMinistry.from("사역팀"))
        assertEquals("DMU", FaithMinistry.from("미디어팀")?.label(KoStrings))
        assertEquals("개발", FaithMinistry.from("Programming")?.label(KoStrings))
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

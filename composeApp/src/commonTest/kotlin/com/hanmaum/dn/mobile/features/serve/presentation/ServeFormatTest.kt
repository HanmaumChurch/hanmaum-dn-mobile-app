package com.hanmaum.dn.mobile.features.serve.presentation

import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeCategory
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeEligibility
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ServeFormatTest {

    @Test
    fun winterTimeIsUtcPlusOne() {
        // Monday 14 December 2026, 09:00 UTC = 10:00 in Berlin (CET).
        assertEquals("12월 14일 (월) 오전 10:00", ServeFormat.startsAt(KoStrings, Instant.parse("2026-12-14T09:00:00Z")))
    }

    @Test
    fun summerTimeIsUtcPlusTwo() {
        // 5 July 2026 is a Sunday; 08:30 UTC = 10:30 in Berlin (CEST).
        assertEquals("7월 5일 (일) 오전 10:30", ServeFormat.startsAt(KoStrings, Instant.parse("2026-07-05T08:30:00Z")))
    }

    @Test
    fun theDateFollowsBerlinAcrossMidnight() {
        // 23:30 UTC on Saturday is already Sunday 00:30 in Berlin.
        assertEquals("Sun, 12/13 · 12:30 AM", ServeFormat.startsAt(EnStrings, Instant.parse("2026-12-12T23:30:00Z")))
    }

    @Test
    fun noonAndAfternoonReadAsPm() {
        assertEquals("12월 14일 (월) 오후 12:00", ServeFormat.startsAt(KoStrings, Instant.parse("2026-12-14T11:00:00Z")))
        assertEquals("12월 14일 (월) 오후 7:05", ServeFormat.startsAt(KoStrings, Instant.parse("2026-12-14T18:05:00Z")))
    }

    @Test
    fun anUnknownCategoryHasNoLabel() {
        assertNull(ServeFormat.category(KoStrings, ServeCategory.UNKNOWN))
        assertEquals("청소·정리", ServeFormat.category(KoStrings, ServeCategory.CLEANING))
    }

    @Test
    fun aRequiredQualificationShowsTheServerText() {
        assertEquals(
            "자격 필요 · 안전 교육을 받은 분만 참여해 주세요.",
            ServeFormat.eligibility(KoStrings, ServeEligibility.QUALIFICATION_REQUIRED, "안전 교육을 받은 분만 참여해 주세요."),
        )
    }

    @Test
    fun aRequiredQualificationWithoutTextKeepsTheLabel() {
        assertEquals("자격 필요", ServeFormat.eligibility(KoStrings, ServeEligibility.QUALIFICATION_REQUIRED, null))
    }

    @Test
    fun anOpenOpportunitySaysAnyoneCanJoin() {
        assertEquals("누구나 참여할 수 있어요.", ServeFormat.eligibility(KoStrings, ServeEligibility.OPEN_TO_ALL, null))
        assertEquals("Anyone can join.", ServeFormat.eligibility(EnStrings, ServeEligibility.OPEN_TO_ALL, null))
    }

    @Test
    fun theCountReadsAsSignedUpOfCapacity() {
        assertEquals("8/12명", KoStrings.serveCount(8, 12))
        assertEquals("8/12", EnStrings.serveCount(8, 12))
    }

    @Test
    fun daysFollowBerlinAndKeepTheServerOrder() {
        fun at(id: String, start: String) = ServeOpportunity(
            publicId = id, title = id, category = ServeCategory.OTHER, startsAt = Instant.parse(start),
            location = "본당", capacity = 3, eligibility = ServeEligibility.OPEN_TO_ALL,
            registrationCount = 0, registered = false,
        )
        // 23:30 UTC on Saturday is already Sunday in Berlin.
        val days = ServeFormat.byDay(
            listOf(
                at("a", "2026-12-12T09:00:00Z"), at("b", "2026-12-12T10:30:00Z"), at("c", "2026-12-12T23:30:00Z"),
            ),
        )

        assertEquals(listOf(listOf("a", "b"), listOf("c")), days.values.map { day -> day.map { it.publicId } })
        assertEquals(listOf("12월 12일", "12월 13일"), days.keys.map { ServeFormat.day(KoStrings, it) })
        assertEquals(listOf("토요일", "일요일"), days.keys.map { ServeFormat.weekday(KoStrings, it) })
        assertEquals("오전 10:00", ServeFormat.time(KoStrings, Instant.parse("2026-12-12T09:00:00Z")))
        assertEquals("8 / 12명", KoStrings.serveCardCount(8, 12))
    }
}

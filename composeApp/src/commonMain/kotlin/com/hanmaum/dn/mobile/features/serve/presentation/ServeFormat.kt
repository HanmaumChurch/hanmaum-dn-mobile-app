package com.hanmaum.dn.mobile.features.serve.presentation

import com.hanmaum.dn.mobile.core.domain.model.ChurchTimeZone
import com.hanmaum.dn.mobile.core.i18n.AppStrings
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeCategory
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeEligibility
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Wording for the 단기 사역 list and detail.
 *
 * Start times render in Europe/Berlin, not the device zone: the opportunity happens at the
 * church, so a member travelling elsewhere still sees the time they have to be there.
 */
internal object ServeFormat {

    /** "12월 14일 (월) 오전 10:00" */
    fun startsAt(strings: AppStrings, instant: Instant, zone: TimeZone = ChurchTimeZone): String {
        val local = instant.toLocalDateTime(zone)
        val date = strings.nurtureMonthDay(local.month.ordinal + 1, local.day)
        // dayHeaders starts on Sunday; DayOfWeek.ordinal starts on Monday.
        val weekday = strings.dayHeaders[(local.dayOfWeek.ordinal + 1) % 7]
        return strings.serveDateTime(date, weekday, time(strings, instant, zone))
    }

    /** "오전 10:00" */
    fun time(strings: AppStrings, instant: Instant, zone: TimeZone = ChurchTimeZone): String {
        val local = instant.toLocalDateTime(zone)
        // 12-hour clock: midnight and noon both read as 12.
        val hour = (local.hour + 11) % 12 + 1
        val clock = "$hour:${local.minute.toString().padStart(2, '0')}"
        return strings.serveTimeOfDay(isPm = local.hour >= 12, clock = clock)
    }

    /** One group per church-local day, in the server's order within and between days. */
    fun byDay(
        opportunities: List<ServeOpportunity>,
        zone: TimeZone = ChurchTimeZone,
    ): Map<LocalDate, List<ServeOpportunity>> = opportunities.groupBy { it.startsAt.toLocalDateTime(zone).date }

    /** "12월 12일" */
    fun day(strings: AppStrings, date: LocalDate): String =
        strings.nurtureMonthDay(date.month.ordinal + 1, date.day)

    /** "토요일". fullWeekdays starts on Sunday; DayOfWeek.ordinal starts on Monday. */
    fun weekday(strings: AppStrings, date: LocalDate): String =
        strings.fullWeekdays[(date.dayOfWeek.ordinal + 1) % 7]

    /** Null for a category this app does not know yet: no label beats a wrong one. */
    fun category(strings: AppStrings, category: ServeCategory): String? = when (category) {
        ServeCategory.CLEANING -> strings.serveCategoryCleaning
        ServeCategory.WORSHIP -> strings.serveCategoryWorship
        ServeCategory.SERVICE -> strings.serveCategoryService
        ServeCategory.OTHER -> strings.serveCategoryOther
        ServeCategory.UNKNOWN -> null
    }

    /** The 참여 자격 text. [qualificationText] is the server's concrete requirement, if it sent one. */
    fun eligibility(
        strings: AppStrings,
        eligibility: ServeEligibility,
        qualificationText: String?,
    ): String = when (eligibility) {
        ServeEligibility.OPEN_TO_ALL -> strings.serveOpenToAll
        ServeEligibility.QUALIFICATION_REQUIRED ->
            listOfNotNull(strings.serveQualificationRequired, qualificationText).joinToString(" · ")
    }
}

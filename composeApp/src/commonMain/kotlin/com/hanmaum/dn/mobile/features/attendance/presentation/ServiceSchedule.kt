package com.hanmaum.dn.mobile.features.attendance.presentation

import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

internal val churchTimeZone = TimeZone.of("Europe/Berlin")

data class ScheduledService(val definition: AttendanceDefinition, val date: LocalDate)

internal data class ServiceSchedule(
    val today: AttendanceDefinition?,
    val open: Boolean,
    val next: ScheduledService?,
)

/** Windows can share a weekday. Prefer the open window, then the earliest upcoming one. */
internal fun serviceSchedule(definitions: List<AttendanceDefinition>, now: LocalDateTime): ServiceSchedule {
    val slots = definitions.mapNotNull { definition ->
        val day = DayOfWeek.entries.firstOrNull { it.name == definition.dayOfWeek } ?: return@mapNotNull null
        val start = runCatching { LocalTime.parse(definition.windowStart) }.getOrNull() ?: return@mapNotNull null
        val end = runCatching { LocalTime.parse(definition.windowEnd) }.getOrNull() ?: return@mapNotNull null
        val days = (day.ordinal - now.dayOfWeek.ordinal + 7) % 7
        val date = now.date.plus(days, DateTimeUnit.DAY)
        Triple(ScheduledService(definition, date), start, end)
    }.sortedBy { it.second }
    val today = slots.filter { it.first.date == now.date }
    val current = now.time.toSecondOfDay()
    val open = today.firstOrNull { current in it.second.toSecondOfDay()..it.third.toSecondOfDay() }
    val selected = open ?: today.firstOrNull { it.second > now.time } ?: today.lastOrNull()
    val next = slots.map { (service, _, end) ->
        if (service.date == now.date && end.toSecondOfDay() < current)
            service.copy(date = now.date.plus(7, DateTimeUnit.DAY))
        else service
    }.minByOrNull { it.date }
    return ServiceSchedule(selected?.first?.definition, open != null, next)
}

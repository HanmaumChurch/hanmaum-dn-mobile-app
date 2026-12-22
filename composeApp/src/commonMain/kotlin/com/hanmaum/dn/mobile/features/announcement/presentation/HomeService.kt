package com.hanmaum.dn.mobile.features.announcement.presentation

import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.attendance.presentation.AttendanceUiState
import com.hanmaum.dn.mobile.features.attendance.presentation.ScheduledService
import com.hanmaum.dn.mobile.features.attendance.presentation.churchTimeZone
import com.hanmaum.dn.mobile.features.bulletin.domain.model.Bulletin
import com.hanmaum.dn.mobile.features.calendar.domain.model.CalendarEvent
import com.hanmaum.dn.mobile.core.i18n.*
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime

internal data class HomeService(
    val title: String,
    val date: LocalDate,
    val time: LocalTime?,
    val location: String?,
    val checkInTimeOnly: Boolean,
    val bulletinDate: LocalDate?,
)

internal fun AttendanceUiState.displayService(today: LocalDate): ScheduledService? =
    if (definition != null && (isInWindow || isCheckedIn || isCheckingIn)) ScheduledService(definition, today)
    else nextService

private val sundayTimes = listOf(LocalTime(8, 30), LocalTime(10, 10), LocalTime(12, 0))

/** One Sunday check-in definition can cover multiple services. Never create extra check-in windows. */
internal fun AttendanceDefinition.worshipTimes(): List<LocalTime> {
    val name = title.filterNot(Char::isWhitespace)
    return when (serviceName(title, dayOfWeek == "SUNDAY")) {
        ServiceName.SPECIAL_DAWN -> listOf(LocalTime(5, 15))
        ServiceName.DAWN -> listOf(LocalTime(5, 30))
        ServiceName.WEDNESDAY -> listOf(LocalTime(19, 30))
        ServiceName.SUNDAY -> {
            val part = sundayTimes.indices.firstOrNull { KoStrings.servicePart(it + 1) in name }
            if (part != null) listOf(sundayTimes[part]) else sundayTimes
        }
        null -> emptyList()
    }
}

internal fun ScheduledService.details(
    events: List<CalendarEvent>,
    bulletin: Bulletin?,
    now: LocalDateTime,
    strings: AppStrings,
    active: Boolean = false,
): HomeService {
    val start = LocalTime.parse(definition.windowStart)
    val end = LocalTime.parse(definition.windowEnd)
    val times = definition.worshipTimes()
    val scheduledTime = when {
        times.size <= 1 -> times.firstOrNull()
        active -> times.firstOrNull { it in start..end && it >= now.time }
            ?: times.lastOrNull { it in start..end } ?: times.lastOrNull { it <= now.time } ?: times.first()
        date == now.date -> times.firstOrNull { it >= now.time } ?: times.last()
        else -> times.first()
    }
    val matching = events.firstNotNullOfOrNull { event ->
        if (event.isAllDay || event.title.trim() != definition.title.trim()) return@firstNotNullOfOrNull null
        val time = runCatching {
            Instant.parse(event.startDate).toLocalDateTime(churchTimeZone)
        }.getOrNull() ?: return@firstNotNullOfOrNull null
        if (time.date == date && (time.time == scheduledTime || scheduledTime == null && time.time in start..end)) time.time to event.location else null
    }
    val edition = bulletin?.takeIf { it.serviceDate == date }
    val serviceTime = matching?.first ?: scheduledTime ?: edition?.serviceStartTime?.takeIf { it in start..end }
    return HomeService(
        title = if (times.size > 1 && scheduledTime != null)
            "${definition.title} ${strings.servicePart(times.indexOf(scheduledTime) + 1)}" else definition.title,
        date = date,
        time = serviceTime ?: start,
        location = matching?.second?.trim()?.takeIf { it.isNotEmpty() } ?: strings.homeMainHall.takeIf { times.isNotEmpty() },
        checkInTimeOnly = serviceTime == null,
        bulletinDate = date.takeIf { it.dayOfWeek == DayOfWeek.SUNDAY },
    )
}

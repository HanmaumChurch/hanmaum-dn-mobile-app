package com.hanmaum.dn.mobile.features.announcement.presentation

import com.hanmaum.dn.mobile.core.presentation.theme.DnDarkColors
import com.hanmaum.dn.mobile.core.presentation.theme.DnLightColors
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.attendance.presentation.AttendanceUiState
import com.hanmaum.dn.mobile.features.attendance.presentation.ScheduledService
import com.hanmaum.dn.mobile.features.attendance.presentation.serviceSchedule
import com.hanmaum.dn.mobile.features.calendar.domain.model.CalendarEvent
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeServiceTest {
    private val morning = AttendanceDefinition("am", "Worship", "SUNDAY", "09:00:00", "11:00:00")
    private val evening = morning.copy(publicId = "pm", windowStart = "17:00", windowEnd = "19:00")
    private val sunday = LocalDateTime.parse("2026-12-20T09:00:00")

    @Test
    fun openWindowTakesPriorityAndNextWrapsAtWeekEnd() {
        val definitions = listOf(evening, morning)
        val open = serviceSchedule(definitions, sunday)
        assertTrue(open.open)
        assertEquals(morning, open.today)
        val later = serviceSchedule(definitions, LocalDateTime.parse("2026-12-20T11:00:01"))
        assertFalse(later.open)
        assertEquals(evening, later.next?.definition)
        val after = serviceSchedule(definitions, LocalDateTime.parse("2026-12-20T19:00:01"))
        assertEquals("2026-12-27", after.next?.date.toString())
        assertEquals(morning, after.next?.definition)
        val state = AttendanceUiState(definition = evening, nextService = after.next)
        assertEquals(after.next, state.displayService(sunday.date))
        assertEquals(ScheduledService(evening, sunday.date), state.copy(isCheckedIn = true).displayService(sunday.date))
        assertNull(serviceSchedule(emptyList(), sunday).next)
    }

    @Test
    fun onlyMatchingTimedCalendarEventCanSupplyTheLocation() {
        val service = ScheduledService(morning, sunday.date)
        val event = CalendarEvent("1", "Worship", null, "Hall", "2026-12-20T09:00:00Z", "", false)
        val fallback = service.details(listOf(event.copy(title = "Other"), event.copy(isAllDay = true),
            event.copy(startDate = "2026-12-20T17:00:00Z")), null, sunday, KoStrings)
        assertTrue(fallback.checkInTimeOnly)
        assertNull(fallback.location)
        assertEquals(sunday.date, fallback.bulletinDate)
        val result = service.details(listOf(event), null, sunday, KoStrings)
        assertEquals("Hall", result.location)
        assertEquals(LocalTime(10, 0), result.time)
        assertFalse(result.checkInTimeOnly)
    }

    @Test
    fun churchTimesAndSundayOnlyBulletins() {
        for ((title, time) in listOf("특새예배" to "05:15", "새벽예배" to "05:30", "수요 예배" to "19:30")) {
            val wednesday = LocalDateTime.parse("2026-12-23T05:00:00")
            val service = ScheduledService(morning.copy(title = title, dayOfWeek = "WEDNESDAY"), wednesday.date)
                .details(emptyList(), null, wednesday, KoStrings)
            assertEquals("본당", service.location)
            assertEquals(LocalTime.parse(time), service.time)
            assertNull(service.bulletinDate)
        }
        val weekly = morning.copy(title = "주일 예배")
        assertEquals(listOf("08:30", "10:10", "12:00"), weekly.worshipTimes().map { it.toString() })
        assertEquals(listOf(LocalTime(12, 0)), weekly.copy(title = "주일 3부 예배").worshipTimes())
        val service = ScheduledService(weekly, sunday.date).details(emptyList(), null, sunday, KoStrings)
        assertEquals(LocalTime(10, 10), service.time)
        assertEquals(sunday.date, service.bulletinDate)
    }

    @Test
    fun typeDeterminesArtAndColorInBothThemes() {
        for (colors in listOf(DnDarkColors, DnLightColors)) {
            val styles = listOf("NOTICE", "MINISTRY", "EVENT", "RELEASE_NOTE").map { colors.announcementStyle(it) }
            assertEquals(4, styles.mapNotNull { it.symbol }.distinct().size)
            assertEquals(listOf(colors.blueDim, colors.limeDim, colors.amberDim, colors.violetDim), styles.map { it.background })
            assertEquals(listOf(colors.blue, colors.limeInk, colors.amber, colors.violet), styles.map { it.ink })
        }
    }
}

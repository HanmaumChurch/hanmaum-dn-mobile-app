package com.hanmaum.dn.mobile.features.geofence.data.repository

import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.geofence.domain.model.CheckInReminder
import com.hanmaum.dn.mobile.features.geofence.domain.model.ChurchLocation
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class CheckInReminderStoreImplTest {

    @Test
    fun `values survive a new instance and can be cleared`() {
        val settings = MapSettings()
        val location = ChurchLocation(50.1, 8.5, 100.0)
        val definitions = listOf(AttendanceDefinition("a", "Service", "SUNDAY", "11:40:00", "13:40:00"))
        val dueAt = Instant.parse("2026-12-20T10:40:00Z")
        val reminders = listOf(
            CheckInReminder("a", "2026-12-20", dueAt, isShown = true),
            CheckInReminder("b", "2026-12-20", dueAt, isShown = false),
        )
        CheckInReminderStoreImpl(settings).let {
            it.monitoredLocation = location
            it.definitions = definitions
            it.reminders = reminders
        }

        val restored = CheckInReminderStoreImpl(settings)
        assertEquals(location, restored.monitoredLocation)
        assertEquals(definitions, restored.definitions)
        assertEquals(reminders, restored.reminders)

        restored.monitoredLocation = null
        assertNull(CheckInReminderStoreImpl(settings).monitoredLocation)
    }

    @Test
    fun `missing or unreadable data counts as absent`() {
        val settings = MapSettings("check_in_reminder_location" to "{}", "check_in_reminder_reminders" to "nonsense")
        val store = CheckInReminderStoreImpl(settings)
        assertNull(store.monitoredLocation)
        assertNull(store.definitions)
        assertTrue(store.reminders.isEmpty())
    }
}

package com.hanmaum.dn.mobile.features.geofence.domain

import com.hanmaum.dn.mobile.core.data.repository.LocaleRepositoryImpl
import com.hanmaum.dn.mobile.core.domain.repository.LocationPreferences
import com.hanmaum.dn.mobile.core.geofence.GeofenceManager
import com.hanmaum.dn.mobile.core.i18n.AppLocale
import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.location.DeviceLocation
import com.hanmaum.dn.mobile.core.notification.NotificationService
import com.hanmaum.dn.mobile.features.attendance.FakeAttendancePreferences
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceCheckInResult
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceEntry
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceHistory
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceSummary
import com.hanmaum.dn.mobile.features.attendance.domain.repository.AttendanceRepository
import com.hanmaum.dn.mobile.features.geofence.data.repository.CheckInReminderStoreImpl
import com.hanmaum.dn.mobile.features.geofence.domain.model.ChurchLocation
import com.hanmaum.dn.mobile.features.geofence.domain.repository.ChurchLocationRepository
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

// ── Fakes ────────────────────────────────────────────────────────────────────

private class FakeChurchLocationRepository : ChurchLocationRepository {
    var result: Result<ChurchLocation> = Result.success(ChurchLocation(50.0, 8.0, 100.0))
    override suspend fun getChurchLocation() = result
}

private class FakeGeofenceManager : GeofenceManager {
    override var remindersAllowed = true
    var permissionGranted = true
    var startCount = 0
    var isMonitoring = false
    var onEnter: () -> Unit = {}
    var onExit: () -> Unit = {}

    override fun isLocationPermissionGranted() = permissionGranted
    override fun startMonitoring(location: ChurchLocation, onEnter: () -> Unit, onExit: () -> Unit) {
        startCount++
        isMonitoring = true
        this.onEnter = onEnter
        this.onExit = onExit
    }
    override fun stopMonitoring() { isMonitoring = false }
}

private class FakeNotificationService : NotificationService {
    override var showsScheduledRemindersItself = false
    val shown = mutableListOf<String>()
    val scheduled = mutableMapOf<String, Instant>()
    var lastText: String? = null

    override fun showCheckInReminder(definitionId: String, text: String) {
        shown += definitionId
        lastText = text
    }
    override fun scheduleCheckInReminder(definitionId: String, dueAt: Instant, text: String) {
        scheduled[definitionId] = dueAt
        lastText = text
    }
    override fun cancelCheckInReminder(definitionId: String) { scheduled.remove(definitionId) }
}

private class FakeAttendanceRepository : AttendanceRepository {
    var definitions: Result<List<AttendanceDefinition>> = Result.success(emptyList())
    var checkedIn: Result<List<AttendanceEntry>> = Result.success(emptyList())
    var hangs = false

    override suspend fun getActiveDefinitions(): Result<List<AttendanceDefinition>> {
        if (hangs) awaitCancellation()
        return definitions
    }
    override suspend fun getMyHistory(from: String?, to: String?): Result<AttendanceHistory> {
        if (hangs) awaitCancellation()
        return checkedIn.map { AttendanceHistory(from.orEmpty(), to.orEmpty(), it) }
    }
    override suspend fun checkIn(location: DeviceLocation?): AttendanceCheckInResult = error("not used")
    override suspend fun getMySummary(): Result<AttendanceSummary> = error("not used")
}

private class FakeLocationPreferences : LocationPreferences {
    private var sharing = true
    override fun isSharingEnabled() = sharing
    override fun setSharingEnabled(value: Boolean) { sharing = value }
    override fun isPromptDismissed() = false
    override fun setPromptDismissed(value: Boolean) {}
}

private class FakeClock(var time: Instant) : Clock {
    override fun now() = time
}

private const val SUNDAY = "2026-12-20"

/** Church time in winter is UTC+1. */
private fun at(time: String, date: String = SUNDAY) = Instant.parse("${date}T$time:00+01:00")

private fun definition(id: String, start: String, end: String, day: String = "SUNDAY") =
    AttendanceDefinition(id, "Service $id", day, "$start:00", "$end:00")

private fun entry(id: String, date: String = SUNDAY) = AttendanceEntry(id, "Service", date, checkedIn = true)

private class Fixture(private val scope: CoroutineScope) {
    val locations = FakeChurchLocationRepository()
    val attendance = FakeAttendanceRepository().apply {
        definitions = Result.success(listOf(definition("main", "11:40", "13:40")))
    }
    val checkIns = FakeAttendancePreferences()
    val geofence = FakeGeofenceManager()
    val notifications = FakeNotificationService()
    val preferences = FakeLocationPreferences()
    val locale = LocaleRepositoryImpl(MapSettings()).apply { setLocale(AppLocale.KO) }
    val store = CheckInReminderStoreImpl(MapSettings())
    val clock = FakeClock(at("11:20"))

    /** A second call stands for a new process that finds the same stored data. */
    fun newCoordinator() = GeofenceCoordinator(
        locations, attendance, checkIns, geofence, notifications, preferences, locale, store, clock, scope,
    )
}

// ── Tests ─────────────────────────────────────────────────────────────────────

class GeofenceCoordinatorTest {

    private fun reminderTest(block: suspend TestScope.(Fixture, GeofenceCoordinator) -> Unit) = runTest {
        val fixture = Fixture(this)
        val coordinator = fixture.newCoordinator()
        coordinator.initialize()
        block(fixture, coordinator)
    }

    @Test
    fun `upgrade without arrival reminders clears monitoring but keeps foreground permission`() = reminderTest { f, previous ->
        previous.onEntered()
        assertTrue(f.notifications.scheduled.isNotEmpty())
        f.geofence.remindersAllowed = false
        val updated = f.newCoordinator()
        updated.restore()
        updated.initialize()
        assertEquals(1, f.geofence.startCount)
        assertFalse(f.geofence.isMonitoring)
        assertTrue(f.store.monitoredLocation == null)
        assertTrue(f.notifications.scheduled.isEmpty())
        assertTrue(f.geofence.isLocationPermissionGranted())
    }

    @Test
    fun `turning off reminders stops active monitoring even with foreground permission`() = reminderTest { f, coordinator ->
        f.geofence.remindersAllowed = false
        coordinator.initialize()
        assertFalse(f.geofence.isMonitoring)
        coordinator.onEntered()
        assertTrue(f.notifications.scheduled.isEmpty())
        f.geofence.remindersAllowed = true
        coordinator.initialize()
        assertTrue(f.geofence.isMonitoring)
    }

    // Registration

    @Test
    fun `registers once when sharing and permission are on`() = reminderTest { f, coordinator ->
        coordinator.initialize()
        assertTrue(f.geofence.isMonitoring)
        assertEquals(1, f.geofence.startCount)
    }

    @Test
    fun `does not register without permission or sharing or location`() = runTest {
        listOf<Fixture.() -> Unit>(
            { geofence.permissionGranted = false },
            { preferences.setSharingEnabled(false) },
            { locations.result = Result.failure(Exception("network")) },
        ).forEach { arrange ->
            val f = Fixture(this).apply(arrange)
            f.newCoordinator().initialize()
            assertFalse(f.geofence.isMonitoring)
        }
    }

    @Test
    fun `restore resumes monitoring without the network`() = reminderTest { f, _ ->
        f.locations.result = Result.failure(Exception("network"))
        f.newCoordinator().restore()
        assertEquals(2, f.geofence.startCount)
    }

    @Test
    fun `restore does nothing after monitoring was stopped`() = reminderTest { f, coordinator ->
        coordinator.stop()
        f.newCoordinator().restore()
        assertFalse(f.geofence.isMonitoring)
        coordinator.initialize()
        assertTrue(f.geofence.isMonitoring)
    }

    // Trigger

    @Test
    fun `entering during a window reminds right away`() = reminderTest { f, _ ->
        f.clock.time = at("12:00")
        f.geofence.onEnter()
        advanceUntilIdle()
        assertEquals(listOf("main"), f.notifications.shown)
        assertEquals(KoStrings.checkInReminder, f.notifications.lastText)
    }

    @Test
    fun `entering early schedules the start of the window`() = reminderTest { f, coordinator ->
        f.locale.setLocale(AppLocale.EN)
        coordinator.onEntered()
        assertTrue(f.notifications.shown.isEmpty())
        assertEquals(mapOf("main" to at("11:40")), f.notifications.scheduled.toMap())
        assertEquals(EnStrings.checkInReminder, f.notifications.lastText)
    }

    @Test
    fun `no reminder after the window or on another day or without valid times`() = reminderTest { f, coordinator ->
        f.attendance.definitions = Result.success(
            listOf(
                definition("over", "08:00", "10:00"),
                definition("friday", "11:00", "13:00", day = "FRIDAY"),
                definition("broken", "xx", "13:00"),
            ),
        )
        coordinator.onEntered()
        assertTrue(f.notifications.shown.isEmpty() && f.notifications.scheduled.isEmpty())
    }

    @Test
    fun `every window of the day counts for itself`() = reminderTest { f, coordinator ->
        f.attendance.definitions = Result.success(
            listOf(
                definition("over", "08:00", "10:00"),
                definition("open", "11:00", "11:30"),
                definition("next", "11:40", "13:40"),
            ),
        )
        coordinator.onEntered()
        assertEquals(listOf("open"), f.notifications.shown)
        assertEquals(setOf("next"), f.notifications.scheduled.keys)
    }

    @Test
    fun `leaving cancels the scheduled reminder and returning plans it again`() = reminderTest { f, coordinator ->
        coordinator.onEntered()
        f.geofence.onExit()
        advanceUntilIdle()
        assertTrue(f.notifications.scheduled.isEmpty())
        coordinator.onReminderDue("main")
        assertTrue(f.notifications.shown.isEmpty())
        coordinator.onEntered()
        assertEquals(setOf("main"), f.notifications.scheduled.keys)
    }

    @Test
    fun `a due reminder is shown by a new process`() = reminderTest { f, coordinator ->
        coordinator.onEntered()
        f.clock.time = at("11:49")
        f.newCoordinator().onReminderDue("main")
        assertEquals(listOf("main"), f.notifications.shown)
    }

    @Test
    fun `a due reminder follows a window the administration moved`() = reminderTest { f, coordinator ->
        coordinator.onEntered()
        f.clock.time = at("11:40")
        f.attendance.definitions = Result.success(listOf(definition("main", "12:10", "13:40")))
        coordinator.onReminderDue("main")
        assertTrue(f.notifications.shown.isEmpty())
        assertEquals(at("12:10"), f.notifications.scheduled["main"])
    }

    @Test
    fun `leaving before a late alarm arrives discards it and returning reminds once`() = reminderTest { f, coordinator ->
        coordinator.onEntered()
        f.clock.time = at("11:41")
        coordinator.onExited()
        assertTrue(f.notifications.scheduled.isEmpty())
        f.clock.time = at("11:45")
        f.newCoordinator().onReminderDue("main")
        assertTrue(f.notifications.shown.isEmpty())

        f.clock.time = at("11:50")
        coordinator.onEntered()
        coordinator.onReminderDue("main")
        assertEquals(listOf("main"), f.notifications.shown)
    }

    @Test
    fun `an alarm that arrives after the reminder was shown is ignored`() = reminderTest { f, coordinator ->
        coordinator.onEntered()
        f.clock.time = at("11:42")
        coordinator.onEntered()
        assertEquals(listOf("main"), f.notifications.shown)
        coordinator.onReminderDue("main")
        assertEquals(listOf("main"), f.notifications.shown)
    }

    // At most once

    @Test
    fun `returning or restarting does not remind again that day`() = reminderTest { f, coordinator ->
        f.clock.time = at("12:00")
        coordinator.onEntered()
        coordinator.onExited()
        f.clock.time = at("12:30")
        f.newCoordinator().onEntered()
        assertEquals(1, f.notifications.shown.size)
        assertTrue(f.notifications.scheduled.isEmpty())

        f.clock.time = at("12:00", date = "2026-12-27")
        coordinator.onEntered()
        assertEquals(2, f.notifications.shown.size)
    }

    @Test
    fun `a reminder the system delivered on its own counts as well`() = reminderTest { f, coordinator ->
        f.notifications.showsScheduledRemindersItself = true
        coordinator.onEntered()
        f.clock.time = at("11:50")
        coordinator.onExited()
        coordinator.onEntered()
        assertTrue(f.notifications.shown.isEmpty())
    }

    @Test
    fun `no reminder after a check in on this or another device`() = reminderTest { f, coordinator ->
        f.clock.time = at("12:00")
        f.checkIns.markCheckedIn("main", SUNDAY)
        coordinator.onEntered()
        assertTrue(f.notifications.shown.isEmpty())

        f.checkIns.clearCheckedIn("main", SUNDAY)
        f.attendance.checkedIn = Result.success(listOf(entry("main")))
        coordinator.onEntered()
        assertTrue(f.notifications.shown.isEmpty())
    }

    @Test
    fun `reminds from stored definitions when the server fails or hangs`() = reminderTest { f, coordinator ->
        f.clock.time = at("12:00")
        f.attendance.hangs = true
        coordinator.onEntered()
        assertEquals(1, f.notifications.shown.size)

        f.clock.time = at("12:00", date = "2026-12-27")
        f.attendance.hangs = false
        f.attendance.definitions = Result.failure(Exception("network"))
        f.attendance.checkedIn = Result.failure(Exception("network"))
        coordinator.onEntered()
        assertEquals(2, f.notifications.shown.size)
    }

    // Permissions

    @Test
    fun `turning sharing off cancels scheduled reminders`() = reminderTest { f, coordinator ->
        coordinator.onEntered()
        f.preferences.setSharingEnabled(false)
        coordinator.stop()
        assertTrue(f.notifications.scheduled.isEmpty())
        assertNull(f.store.monitoredLocation)

        f.clock.time = at("12:00")
        coordinator.onReminderDue("main")
        coordinator.onEntered()
        assertTrue(f.notifications.shown.isEmpty())
    }

    @Test
    fun `a revoked permission cancels scheduled reminders on the next start`() = reminderTest { f, coordinator ->
        coordinator.onEntered()
        f.geofence.permissionGranted = false
        f.newCoordinator().initialize()
        assertTrue(f.notifications.scheduled.isEmpty())
    }

    @Test
    fun `revoking the permission stops monitoring and granting it again resumes in the same process`() =
        reminderTest { f, coordinator ->
            coordinator.onEntered()
            assertEquals(setOf("main"), f.notifications.scheduled.keys)

            f.geofence.permissionGranted = false
            coordinator.initialize()
            assertFalse(f.geofence.isMonitoring)
            assertTrue(f.notifications.scheduled.isEmpty())
            assertNull(f.store.monitoredLocation)

            f.geofence.permissionGranted = true
            coordinator.initialize()
            assertTrue(f.geofence.isMonitoring)
            assertEquals(2, f.geofence.startCount)
            coordinator.onEntered()
            assertEquals(setOf("main"), f.notifications.scheduled.keys)
        }

    @Test
    fun `a permission revoked after planning is noticed without opening the app`() = reminderTest { f, coordinator ->
        f.attendance.definitions = Result.success(
            listOf(definition("main", "11:40", "13:40"), definition("later", "14:00", "15:00")),
        )
        coordinator.onEntered()
        assertEquals(setOf("main", "later"), f.notifications.scheduled.keys)

        f.geofence.permissionGranted = false
        f.clock.time = at("11:45")
        f.newCoordinator().onReminderDue("main")
        f.newCoordinator().onEntered()
        assertTrue(f.notifications.shown.isEmpty())
        assertTrue(f.notifications.scheduled.isEmpty())
        assertTrue(f.store.reminders.isEmpty())
    }
}

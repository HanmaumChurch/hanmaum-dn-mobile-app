package com.hanmaum.dn.mobile.features.geofence.domain

import com.hanmaum.dn.mobile.core.domain.model.ChurchTimeZone
import com.hanmaum.dn.mobile.core.domain.repository.AttendancePreferences
import com.hanmaum.dn.mobile.core.domain.repository.LocaleRepository
import com.hanmaum.dn.mobile.core.domain.repository.LocationPreferences
import com.hanmaum.dn.mobile.core.geofence.GeofenceManager
import com.hanmaum.dn.mobile.core.i18n.appStringsFor
import com.hanmaum.dn.mobile.core.notification.NotificationService
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.attendance.domain.repository.AttendanceRepository
import com.hanmaum.dn.mobile.features.geofence.domain.model.CheckInReminder
import com.hanmaum.dn.mobile.features.geofence.domain.repository.CheckInReminderStore
import com.hanmaum.dn.mobile.features.geofence.domain.repository.ChurchLocationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Reminds a member at church to check in, at most once per window and day (HDT-73).
 *
 * Entering while a window is open reminds right away. Entering earlier schedules the
 * reminder for the start of the window, and leaving cancels it. The OS alone decides
 * whether the member is inside; no position is read, stored or sent here.
 */
class GeofenceCoordinator(
    private val churchLocationRepository: ChurchLocationRepository,
    private val attendanceRepository: AttendanceRepository,
    private val attendancePreferences: AttendancePreferences,
    private val geofenceManager: GeofenceManager,
    private val notificationService: NotificationService,
    private val locationPreferences: LocationPreferences,
    private val localeRepository: LocaleRepository,
    private val store: CheckInReminderStore,
    private val clock: Clock = Clock.System,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
) {
    private val initMutex = Mutex()
    private val reminderMutex = Mutex()
    private var isRegistered = false

    /**
     * Fetches the church location from the server and registers the OS geofence.
     * No-op if already registered or if the user hasn't opted into location sharing.
     * Without the location permission it stops instead, so calling it on every return to
     * the app also covers a permission revoked in the system settings.
     */
    suspend fun initialize() {
        // fast path — avoids lock on steady state
        if (isRegistered && geofenceManager.remindersAllowed && geofenceManager.isLocationPermissionGranted()) return
        initMutex.withLock {
            if (!geofenceManager.remindersAllowed || !geofenceManager.isLocationPermissionGranted()) {
                // Leaving the church would no longer cancel the scheduled reminders.
                stopLocked()
                return@withLock
            }
            if (isRegistered) return@withLock // double-check inside lock
            if (!locationPreferences.isSharingEnabled()) return@withLock

            val location = churchLocationRepository.getChurchLocation().getOrElse { error ->
                println("[GeofenceCoordinator] Failed to fetch church location: ${error.message}")
                return@withLock
            }

            if (!geofenceManager.remindersAllowed) return@withLock
            store.monitoredLocation = location
            geofenceManager.startMonitoring(location, onEnter = ::notifyEntry, onExit = ::notifyExit)
            isRegistered = true
            // Keeps a copy for an arrival without a network connection.
            fetchDefinitions()
        }
    }

    /**
     * Resumes monitoring from the stored location, without network or UI. Android calls it
     * after a reboot, which drops geofences. iOS calls it on every launch, because the
     * system starts the app for a region event and needs a delegate to deliver it to.
     */
    fun restore() {
        if (!geofenceManager.remindersAllowed) return
        val location = store.monitoredLocation ?: return
        if (!locationPreferences.isSharingEnabled() || !geofenceManager.isLocationPermissionGranted()) return
        geofenceManager.startMonitoring(location, onEnter = ::notifyEntry, onExit = ::notifyExit)
    }

    /** Stops monitoring and cancels scheduled reminders (e.g. when the user turns off location sharing). */
    suspend fun stop() {
        initMutex.withLock { stopLocked() }
    }

    /** Only while holding [initMutex]. */
    private suspend fun stopLocked() {
        geofenceManager.stopMonitoring()
        store.monitoredLocation = null
        reminderMutex.withLock { cancelScheduled(clock.now()) }
        isRegistered = false
    }

    private fun notifyEntry() {
        scope.launch { onEntered() }
    }

    private fun notifyExit() {
        scope.launch { onExited() }
    }

    /** The member is at church. May be reported more than once per visit. */
    suspend fun onEntered() = reminderMutex.withLock {
        if (isMonitoringAllowed()) remind() else cancelScheduled(clock.now())
    }

    suspend fun onExited() = reminderMutex.withLock { cancelScheduled(clock.now()) }

    /**
     * A scheduled reminder woke the app (Android). Definitions and check-ins may have
     * changed since it was scheduled, so it is decided again instead of just shown.
     */
    suspend fun onReminderDue(definitionId: String) = reminderMutex.withLock {
        val now = clock.now()
        if (!isMonitoringAllowed()) {
            cancelScheduled(now)
            return@withLock
        }
        // Not pending any more: the member left, or was reminded on returning.
        val due = store.reminders.find { it.definitionId == definitionId && it.isPending(now) } ?: return@withLock
        store.reminders -= due
        remind()
    }

    /** Asks the OS each time: the permission can be revoked without the app ever being opened. */
    private fun isMonitoringAllowed() = locationPreferences.isSharingEnabled() &&
        geofenceManager.remindersAllowed && store.monitoredLocation != null && geofenceManager.isLocationPermissionGranted()

    private fun CheckInReminder.isPending(now: Instant) =
        !isShown && (dueAt > now || !notificationService.showsScheduledRemindersItself)

    private suspend fun remind() {
        val definitions = fetchDefinitions() ?: store.definitions ?: return
        if (!isMonitoringAllowed()) return
        val now = clock.now()
        val local = now.toLocalDateTime(ChurchTimeZone)
        val today = local.date.toString()

        // Windows may have moved, so everything still ahead is planned afresh.
        cancelScheduled(now)
        val reminders = store.reminders.filter { it.date == today }.toMutableList()

        val (open, upcoming) = definitions
            .filter { it.dayOfWeek == local.dayOfWeek.name && reminders.none { done -> done.definitionId == it.publicId } }
            .mapNotNull { it.toWindow() }
            .filter { local.time <= it.end }
            .partition { local.time >= it.start }

        val text = appStringsFor(localeRepository.getLocale()).checkInReminder
        if (open.isNotEmpty()) {
            val checkedIn = fetchCheckedInDefinitionIds(today)
            if (!isMonitoringAllowed()) return
            open.filterNot { it.definitionId in checkedIn || attendancePreferences.isCheckedIn(it.definitionId, today) }
                .forEach {
                    notificationService.showCheckInReminder(it.definitionId, text)
                    reminders += CheckInReminder(it.definitionId, today, now, isShown = true)
                }
        }
        upcoming.forEach {
            val dueAt = local.date.atTime(it.start).toInstant(ChurchTimeZone)
            notificationService.scheduleCheckInReminder(it.definitionId, dueAt, text)
            reminders += CheckInReminder(it.definitionId, today, dueAt, isShown = false)
        }
        store.reminders = reminders
    }

    private fun cancelScheduled(now: Instant) {
        val (pending, shown) = store.reminders.partition { it.isPending(now) }
        pending.forEach { notificationService.cancelCheckInReminder(it.definitionId) }
        store.reminders = shown
    }

    private suspend fun fetchDefinitions(): List<AttendanceDefinition>? =
        withTimeoutOrNull(REQUEST_TIMEOUT_MS) { attendanceRepository.getActiveDefinitions().getOrNull() }
            ?.also { store.definitions = it }

    /** Empty when the server cannot be asked: a needless reminder beats a missing one. */
    private suspend fun fetchCheckedInDefinitionIds(today: String): Set<String> =
        withTimeoutOrNull(REQUEST_TIMEOUT_MS) { attendanceRepository.getMyHistory(today, today).getOrNull() }
            ?.entries.orEmpty()
            .filter { it.checkedIn && it.date == today }
            .map { it.definitionPublicId }
            .toSet()

    private class Window(val definitionId: String, val start: LocalTime, val end: LocalTime)

    private fun AttendanceDefinition.toWindow(): Window? = try {
        Window(publicId, LocalTime.parse(windowStart), LocalTime.parse(windowEnd))
    } catch (_: IllegalArgumentException) {
        null
    }

    private companion object {
        /** The OS grants a woken app about ten seconds; two requests have to fit in. */
        const val REQUEST_TIMEOUT_MS = 4_000L
    }
}

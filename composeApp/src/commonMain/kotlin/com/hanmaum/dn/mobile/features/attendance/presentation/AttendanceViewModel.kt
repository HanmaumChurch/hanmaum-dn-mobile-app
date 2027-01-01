// features/attendance/presentation/AttendanceViewModel.kt
package com.hanmaum.dn.mobile.features.attendance.presentation

import com.hanmaum.dn.mobile.core.i18n.UiMessage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanmaum.dn.mobile.core.domain.model.MemberStatus
import com.hanmaum.dn.mobile.core.domain.repository.AttendancePreferences
import com.hanmaum.dn.mobile.core.domain.repository.LocationPreferences
import com.hanmaum.dn.mobile.core.location.CurrentLocationProvider
import com.hanmaum.dn.mobile.core.location.DeviceLocation
import com.hanmaum.dn.mobile.core.location.LOCATION_TIMEOUT_MS
import com.hanmaum.dn.mobile.core.location.LocationResult
import com.hanmaum.dn.mobile.core.domain.repository.RecordedAttendanceCheckIn
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceCheckInResult
import com.hanmaum.dn.mobile.features.attendance.domain.repository.AttendanceRepository
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.toLocalDateTime

class AttendanceViewModel(
    private val repository: AttendanceRepository,
    private val preferences: AttendancePreferences,
    private val locationProvider: CurrentLocationProvider,
    private val locationPreferences: LocationPreferences,
    private val memberRepository: MemberRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AttendanceUiState())
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()
    private var schedule: List<AttendanceDefinition> = emptyList()
    private var isFirstResume = true

    init {
        observeSharedCheckInStatus()
        load()
    }

    /**
     * Refresh after returning from another destination or from the background.
     * The first resume is already covered by init and is skipped to avoid
     * sending every initial request twice.
     */
    fun onResume() {
        if (isFirstResume) {
            isFirstResume = false
        } else {
            load()
        }
    }

    fun load() {
        viewModelScope.launch {
            repository.getActiveDefinitions().fold(
                onSuccess = { definitions ->
                    schedule = definitions
                    updateServiceWindow()
                },
                onFailure = { err -> println("[AttendanceViewModel] Failed to load definitions: ${err.message}") },
            )
        }
        loadStats()
    }

    /**
     * The counters and the recent list. Deliberately its own coroutine rather
     * than chained onto the definitions call: neither needs the other, and a
     * failing summary must not cost the user the check-in slider.
     */
    private fun loadStats(reconcileCheckInStatus: Boolean = true) {
        viewModelScope.launch {
            repository.getMySummary().fold(
                onSuccess = { summary -> _uiState.update { it.copy(summary = summary) } },
                onFailure = { err -> println("[AttendanceViewModel] Failed to load summary: ${err.message}") },
            )
        }
        viewModelScope.launch {
            val statusAtRequestStart = preferences.lastCheckIn.value
            repository.getMyHistory().fold(
                onSuccess = { history ->
                    if (reconcileCheckInStatus) {
                        val serverCheckIn = history.entries
                            .filter { it.checkedIn && it.date == todayIso() }
                            .maxByOrNull { it.checkedInAt.orEmpty() }
                        if (serverCheckIn != null) {
                            preferences.markCheckedIn(serverCheckIn.definitionPublicId, serverCheckIn.date)
                        } else {
                            clearStaleLocalStatus(statusAtRequestStart)
                        }
                    }
                    _uiState.update { it.copy(history = history.entries, historyLoaded = true) }
                },
                onFailure = { err -> println("[AttendanceViewModel] Failed to load history: ${err.message}") },
            )
        }
    }

    fun checkIn() {
        if (_uiState.value.isCheckedIn || _uiState.value.isCheckingIn) return
        _uiState.update { it.copy(isCheckingIn = true, checkInError = null, checkInNotAllowed = false) }
        if (locationPreferences.isSharingEnabled() && locationProvider.canAskPermission()) {
            _uiState.update { it.copy(requestingLocation = true) }
        } else {
            submitCheckIn()
        }
    }

    /** Whatever the member answered, the check-in they started goes out. */
    fun onLocationAnswered() {
        if (!_uiState.value.requestingLocation) return
        _uiState.update { it.copy(requestingLocation = false) }
        submitCheckIn()
    }

    private fun submitCheckIn() {
        viewModelScope.launch {
            when (val result = repository.checkIn(currentLocationOrNull())) {
                is AttendanceCheckInResult.Success -> {
                    val checkIn = result.checkIn
                    preferences.markCheckedIn(checkIn.definitionPublicId, checkIn.attendanceDate)
                    _uiState.update { it.copy(isCheckedIn = true, isCheckingIn = false, checkedInDate = checkIn.attendanceDate) }
                }
                AttendanceCheckInResult.AlreadyCheckedIn -> {
                    markCheckedInForToday()
                    _uiState.update { it.copy(isCheckedIn = true, isCheckingIn = false, checkedInDate = todayIso()) }
                }
                AttendanceCheckInResult.OutsideWindow ->
                    _uiState.update { it.copy(isCheckingIn = false, checkInError = UiMessage.CHECK_IN_CLOSED) }
                AttendanceCheckInResult.NotAllowed -> {
                    _uiState.update { it.copy(isCheckingIn = false, checkInNotAllowed = true) }
                    redirectIfPending()
                }
                AttendanceCheckInResult.Failed ->
                    _uiState.update { it.copy(isCheckingIn = false, checkInError = UiMessage.CHECK_IN_FAILED) }
            }
        }
    }

    /**
     * A 403 usually means the account is no longer ACTIVE. Re-read the status:
     * a PENDING member belongs on the waiting screen, not on a slider that
     * keeps refusing. Any other outcome leaves the hint on screen.
     */
    private suspend fun redirectIfPending() {
        memberRepository.getMyProfile().onSuccess { member ->
            if (member.status == MemberStatus.PENDING) {
                _uiState.update { it.copy(navigateToPending = true) }
            }
        }
    }

    fun onPendingNavigationHandled() {
        _uiState.update { it.copy(navigateToPending = false) }
    }

    /**
     * The position to send with the check-in, or null to send none. Never
     * fails and never surfaces anything: without a fix the check-in goes out
     * without a body and the server records presence as unconfirmed (#146).
     * The outer timeout guards against a provider that does not honour its own.
     */
    private suspend fun currentLocationOrNull(): DeviceLocation? {
        if (!locationPreferences.isSharingEnabled()) return null
        val result = try {
            withTimeoutOrNull(LOCATION_TIMEOUT_MS) { locationProvider.getCurrentLocation() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        return (result as? LocationResult.Success)?.location
    }

    private fun observeSharedCheckInStatus() {
        viewModelScope.launch {
            // load() applies the initial persisted value. Later emissions are
            // successful check-ins from another screen or server reconciliation.
            preferences.lastCheckIn.drop(1).collect { record ->
                val definition = _uiState.value.definition
                val isCheckedIn = record != null &&
                    definition != null &&
                    record.definitionId == definition.publicId &&
                    record.date == todayIso()
                _uiState.update {
                    it.copy(
                        isCheckedIn = isCheckedIn,
                        isCheckingIn = if (isCheckedIn) false else it.isCheckingIn,
                        checkedInDate = record?.date?.takeIf { isCheckedIn },
                    )
                }
                if (isCheckedIn) {
                    // The event itself is already server-confirmed. Refresh the
                    // visible metrics, but never let an older in-flight history
                    // snapshot undo the just-completed check-in.
                    loadStats(reconcileCheckInStatus = false)
                }
            }
        }
    }

    private fun clearStaleLocalStatus(statusAtRequestStart: RecordedAttendanceCheckIn?) {
        val current = preferences.lastCheckIn.value
        if (statusAtRequestStart != null && current == statusAtRequestStart && current.date == todayIso()) {
            preferences.clearCheckedIn(current.definitionId, current.date)
        }
    }

    private fun todayIso(): String =
        kotlin.time.Clock.System.now().toLocalDateTime(churchTimeZone).date.toString()

    private fun markCheckedInForToday() {
        val def = _uiState.value.definition ?: return
        preferences.markCheckedIn(def.publicId, todayIso())
    }

    fun updateServiceWindow() {
        val now = kotlin.time.Clock.System.now().toLocalDateTime(churchTimeZone)
        val today = now.date.toString()
        val services = serviceSchedule(schedule, now)
        val checked = services.today?.let { preferences.isCheckedIn(it.publicId, today) } == true
        _uiState.update {
            it.copy(
                definitions = schedule,
                definition = services.today,
                nextService = services.next,
                isInWindow = services.open,
                isCheckedIn = checked,
                checkedInDate = today.takeIf { checked },
            )
        }
    }
}

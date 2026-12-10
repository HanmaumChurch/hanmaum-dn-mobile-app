package com.hanmaum.dn.mobile.features.notification.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanmaum.dn.mobile.core.push.NotificationPermissionPrompt
import com.hanmaum.dn.mobile.core.push.PushManager
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What the OS says about notifications for this app. */
enum class SystemPushPermission { UNKNOWN, GRANTED, DENIED }

/**
 * The OS permission and the member's server-side opt-out are separate facts: one
 * can be off while the other is on, and neither overwrites the other.
 */
data class NotificationSettingsUiState(
    val pushEnabled: Boolean = true,
    val isLoading: Boolean = false,
    val systemPermission: SystemPushPermission = SystemPushPermission.UNKNOWN,
    val saveFailed: Boolean = false,
) {
    /** Hidden while the OS state is still being read, so it never flashes on. */
    val showPermissionHint: Boolean get() = systemPermission == SystemPushPermission.DENIED

    /** Flipping the opt-out cannot deliver anything while the OS blocks notifications. */
    val toggleEnabled: Boolean get() = systemPermission != SystemPushPermission.DENIED
}

class NotificationSettingsViewModel(
    private val repository: NotificationRepository,
    private val pushManager: PushManager,
    permissionPrompt: NotificationPermissionPrompt,
) : ViewModel() {
    private val _uiState = MutableStateFlow(NotificationSettingsUiState())
    val uiState = _uiState.asStateFlow()

    // Last value the server confirmed; a failed save falls back to this, not to
    // whatever the switch showed a moment before (#338 AC 6).
    private var confirmedPushEnabled = true

    // Saves run one at a time, so a quick on-off-on reaches the server in order.
    private val saveMutex = Mutex()
    private var pendingSaves = 0

    init {
        // The startup dialog may answer while settings is open; re-read the OS then.
        viewModelScope.launch { permissionPrompt.answers.drop(1).collect { refreshPermission() } }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getPushEnabled()
                .onSuccess { enabled ->
                    confirmedPushEnabled = enabled
                    _uiState.update { it.copy(isLoading = false, pushEnabled = enabled) }
                }
                .onFailure { _uiState.update { it.copy(isLoading = false) } }
        }
    }

    /** Called on open and on every resume: the member may come back from the system settings. */
    fun refreshPermission() {
        viewModelScope.launch {
            val granted = pushManager.isPermissionGranted()
            _uiState.update {
                it.copy(systemPermission = if (granted) SystemPushPermission.GRANTED else SystemPushPermission.DENIED)
            }
        }
    }

    fun onToggle(enabled: Boolean) {
        _uiState.update { it.copy(pushEnabled = enabled, saveFailed = false) }
        pendingSaves++
        viewModelScope.launch {
            saveMutex.withLock {
                val result = repository.setPushEnabled(enabled)
                pendingSaves--
                if (result.isSuccess) confirmedPushEnabled = enabled
                // Only the last save in the queue speaks for the switch: an earlier
                // outcome, good or bad, is already overtaken by the next toggle.
                if (pendingSaves == 0) {
                    _uiState.update {
                        it.copy(pushEnabled = confirmedPushEnabled, saveFailed = result.isFailure)
                    }
                }
            }
        }
    }

    fun openSystemSettings() {
        viewModelScope.launch {
            pushManager.openNotificationSettings()
            refreshPermission()
        }
    }
}

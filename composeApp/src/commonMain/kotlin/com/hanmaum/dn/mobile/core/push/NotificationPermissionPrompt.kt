package com.hanmaum.dn.mobile.core.push

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Hands out the startup notification-permission dialog at most once per installation.
 *
 * The mark is written before the dialog launches, not after it answers: a swipe-away,
 * a rotation or a process death mid-dialog would otherwise leave nothing behind and
 * ask again on the next start. The in-memory flag covers recomposition within one
 * process, where the persisted value alone would race the first write.
 */
class NotificationPermissionPrompt(private val preferences: PushPreferences) {
    private var claimed = false

    private val _answers = MutableStateFlow(0)

    /** Bumped every time the dialog answers, so settings re-read the OS state. */
    val answers: StateFlow<Int> = _answers.asStateFlow()

    /** True exactly once per installation; the caller then shows the platform dialog. */
    fun claim(): Boolean {
        if (claimed || preferences.isPermissionPromptStarted()) return false
        claimed = true
        preferences.markPermissionPromptStarted()
        return true
    }

    fun onAnswered() {
        _answers.value += 1
    }
}

// features/attendance/presentation/AttendanceUiState.kt
package com.hanmaum.dn.mobile.features.attendance.presentation

import com.hanmaum.dn.mobile.core.i18n.UiMessage
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceEntry
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceSummary

data class AttendanceUiState(
    val definitions: List<AttendanceDefinition> = emptyList(),
    val nextService: ScheduledService? = null,
    val definition: AttendanceDefinition? = null, // null = no service scheduled today
    val isInWindow: Boolean = false,              // current time is within windowStart..windowEnd
    val isCheckedIn: Boolean = false,
    val isCheckingIn: Boolean = false,
    /** The location dialog is due; the check-in goes out once it is answered. */
    val requestingLocation: Boolean = false,
    val checkInError: UiMessage? = null,
    /** The server refused the check-in with 403; the screen shows the localized hint. */
    val checkInNotAllowed: Boolean = false,
    /** One-shot: a refused check-in turned out to be a PENDING account. */
    val navigateToPending: Boolean = false,
    val checkedInDate: String? = null,            // ISO date of the recorded check-in (server-confirmed)

    /** Counters for the three tiles; null while unloaded or after a failure. */
    val summary: AttendanceSummary? = null,
    /** 최근 출석, newest first. */
    val history: List<AttendanceEntry> = emptyList(),
    /**
     * Distinguishes "loaded and there is nothing" from "not loaded yet".
     * Without it an empty list and a failed request look identical, and the
     * screen would claim a member never attended when the call simply failed.
     */
    val historyLoaded: Boolean = false,
)

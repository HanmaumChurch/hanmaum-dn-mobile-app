package com.hanmaum.dn.mobile.features.attendance.presentation.components

import androidx.compose.runtime.Composable
import com.hanmaum.dn.mobile.core.geofence.GeofencePermissionRequest
import com.hanmaum.dn.mobile.features.attendance.presentation.AttendanceViewModel

/** Asks for the location at the first check-in, where its purpose is plain (HDT-385). */
@Composable
internal fun CheckInLocationRequest(
    requesting: Boolean,
    viewModel: AttendanceViewModel,
    onLocationGranted: () -> Unit,
) {
    if (!requesting) return
    GeofencePermissionRequest { granted ->
        if (granted) onLocationGranted()
        viewModel.onLocationAnswered()
    }
}

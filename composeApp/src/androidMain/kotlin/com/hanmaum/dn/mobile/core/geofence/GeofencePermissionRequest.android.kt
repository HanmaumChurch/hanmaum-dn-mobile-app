package com.hanmaum.dn.mobile.core.geofence

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

internal fun foregroundPermissions() = listOf(
    Manifest.permission.ACCESS_COARSE_LOCATION,
    Manifest.permission.ACCESS_FINE_LOCATION,
)

@Composable
actual fun GeofencePermissionRequest(onResult: (Boolean) -> Unit) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results -> onResult(results[Manifest.permission.ACCESS_FINE_LOCATION] == true) }

    LaunchedEffect(Unit) { launcher.launch(foregroundPermissions().toTypedArray()) }
}

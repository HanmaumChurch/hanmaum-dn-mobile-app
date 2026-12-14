package com.hanmaum.dn.mobile.core.push

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
actual fun NotificationPermissionRequest(onResult: (Boolean) -> Unit) {
    LaunchedEffect(Unit) { onResult(requestNotificationPermissionIfUndetermined()) }
}

package com.hanmaum.dn.mobile.core.push

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.koin.compose.koinInject

/**
 * Shows the platform notification-permission dialog on composition, but only where the
 * OS has not recorded a decision yet. Reports whether notifications are allowed.
 */
@Composable
expect fun NotificationPermissionRequest(onResult: (Boolean) -> Unit)

/**
 * The single startup entry point for the notification dialog (#338).
 *
 * Waits for the app to be resumed so the platform decision is read while the app is
 * active, then asks at most once per installation (see [NotificationPermissionPrompt]).
 */
@Composable
fun StartupNotificationPermission() {
    val prompt = koinInject<NotificationPermissionPrompt>()
    var asking by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        if (!asking && prompt.claim()) asking = true
        onPauseOrDispose { }
    }
    if (asking) {
        NotificationPermissionRequest {
            asking = false
            prompt.onAnswered()
        }
    }
}

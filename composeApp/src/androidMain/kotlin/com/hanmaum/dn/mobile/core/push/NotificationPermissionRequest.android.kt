package com.hanmaum.dn.mobile.core.push

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

@Composable
actual fun NotificationPermissionRequest(onResult: (Boolean) -> Unit) {
    val context = LocalContext.current
    // API 24–32 have no runtime dialog; the system switch alone decides.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        LaunchedEffect(Unit) { onResult(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
        return
    }
    val activity = LocalActivity.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> onResult(granted) }

    LaunchedEffect(Unit) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        // A rationale flag means the member already said no once (e.g. in the old
        // attendance flow): that decision stands, the startup dialog does not reopen it.
        val decidedBefore = activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        if (granted || decidedBefore || activity == null) onResult(granted) else launcher.launch(permission)
    }
}

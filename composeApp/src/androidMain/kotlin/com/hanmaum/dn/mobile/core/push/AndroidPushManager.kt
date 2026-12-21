package com.hanmaum.dn.mobile.core.push

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AndroidPushManager(private val context: Context) : PushManager {
    override val platform: String = "ANDROID"

    override suspend fun currentToken(): String? = suspendCancellableCoroutine { cont ->
        try {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        } catch (_: Exception) {
            // FirebaseApp not initialized - push disabled.
            cont.resume(null)
        }
    }

    // Covers both the API 33+ runtime permission and the per-app switch that API 24–32
    // members can turn off in the system settings without any dialog.
    override suspend fun isPermissionGranted(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    override suspend fun openNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            // API 24–25 have no notification page of their own; app details carries the switch.
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // The launcher badge counts what is in the shade. Only the push channel is cleared:
    // the attendance reminder is not a notification of the list and stays.
    override fun syncAppIconBadge(unseenCount: Int) {
        if (unseenCount > 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.activeNotifications
            .filter { it.notification.channelId == ANNOUNCEMENT_CHANNEL_ID }
            .forEach { manager.cancel(it.tag, it.id) }
    }
}

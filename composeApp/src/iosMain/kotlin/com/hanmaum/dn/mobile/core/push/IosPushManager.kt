package com.hanmaum.dn.mobile.core.push

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatus
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

class IosPushManager : PushManager {
    override val platform: String = "IOS"

    // Token arrives via MessagingDelegate in Swift -> PushBridge.handlePushToken.
    override suspend fun currentToken(): String? = storedFcmToken()

    override suspend fun isPermissionGranted(): Boolean = authorizationStatus().allowsAlerts()

    override suspend fun openNotificationSettings() {
        // The process can die between the once-per-install claim and the dialog.
        if (authorizationStatus() == UNAuthorizationStatusNotDetermined) {
            requestNotificationPermissionIfUndetermined()
            return
        }
        val app = UIApplication.sharedApplication
        val target = NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString)
            ?.takeIf { app.canOpenURL(it) }
            ?: NSURL.URLWithString(UIApplicationOpenSettingsURLString)
            ?: return
        app.openURL(target, options = emptyMap<Any?, Any>(), completionHandler = null)
    }

    override fun syncAppIconBadge(unseenCount: Int) {
        UNUserNotificationCenter.currentNotificationCenter()
            .setBadgeCount(unseenCount.coerceAtLeast(0).toLong(), withCompletionHandler = null)
    }
}

/** Asks only while iOS has no decision on record; otherwise reports the recorded one. */
internal suspend fun requestNotificationPermissionIfUndetermined(): Boolean {
    val status = authorizationStatus()
    if (status != UNAuthorizationStatusNotDetermined) return status.allowsAlerts()
    return suspendCancellableCoroutine { cont ->
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionBadge or UNAuthorizationOptionSound,
        ) { granted, _ -> cont.resume(granted) }
    }
}

// The asynchronous query: a blocking snapshot on the main thread can time out and lie.
private suspend fun authorizationStatus(): UNAuthorizationStatus = suspendCancellableCoroutine { cont ->
    UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
        cont.resume(settings?.authorizationStatus ?: UNAuthorizationStatusNotDetermined)
    }
}

private fun UNAuthorizationStatus.allowsAlerts(): Boolean =
    this == UNAuthorizationStatusAuthorized ||
        this == UNAuthorizationStatusProvisional ||
        this == UNAuthorizationStatusEphemeral

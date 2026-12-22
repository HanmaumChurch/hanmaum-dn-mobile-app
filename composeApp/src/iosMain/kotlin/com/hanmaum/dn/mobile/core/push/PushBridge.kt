package com.hanmaum.dn.mobile.core.push

import com.hanmaum.dn.mobile.core.notification.NotificationRouter
import org.koin.mp.KoinPlatform

// Single writer (Swift main thread); plain var is sufficient.
private var latestFcmToken: String? = null

/** Swift: PushBridgeKt.handlePushToken(token:) from MessagingDelegate. */
fun handlePushToken(token: String) {
    latestFcmToken = token
    PushEventBus.tokenRefreshes.tryEmit(token)
}

/** Swift: PushBridgeKt.handlePushTap(data:) from the UNUserNotificationCenter tap handler. */
fun handlePushTap(data: Map<Any?, *>) {
    val stringData = buildMap {
        data.forEach { (k, v) -> if (k is String && v is String) put(k, v) }
    }
    if (KoinPlatform.getKoin().get<NotificationRouter>().onNotificationTapped(stringData["type"])) return
    parsePushTap(stringData)?.let { PushEventBus.notificationTaps.tryEmit(it) }
}

internal fun storedFcmToken(): String? = latestFcmToken

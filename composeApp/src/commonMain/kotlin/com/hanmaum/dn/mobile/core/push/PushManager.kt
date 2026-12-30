package com.hanmaum.dn.mobile.core.push

interface PushManager {
    /** Wire value for registerDeviceToken: "ANDROID" or "IOS". */
    val platform: String
    suspend fun currentToken(): String?

    /**
     * Whether the OS currently lets this app show notifications. Read only, it never
     * asks; asking is [NotificationPermissionRequest]'s job, once per installation.
     */
    suspend fun isPermissionGranted(): Boolean

    /**
     * Opens the app's notification page in the system settings. iOS has no such page
     * before it was ever asked, so there the system dialog is shown instead.
     */
    suspend fun openNotificationSettings()

    /**
     * Makes the app icon show [unseenCount], the server's number of unseen notifications.
     *
     * Every push sets the icon number on iOS, but only the app can lower it again, so it
     * refreshes separately from the unread dots on Home. On Android the launcher counts the notifications in the
     * shade; at zero the push notifications are removed from there.
     */
    fun syncAppIconBadge(unseenCount: Int) {}
}

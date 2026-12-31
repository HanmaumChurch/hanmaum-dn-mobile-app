package com.hanmaum.dn.mobile.features.notification.domain.model

import kotlinx.datetime.Instant

data class UnreadStatus(
    val hasUnreadReleaseNotes: Boolean = false,
    val hasUnreadOtherNotifications: Boolean = false,
)

enum class NotificationType { ANNOUNCEMENT, RELEASE_NOTE, EVENT, SERVE_OPPORTUNITY, UNKNOWN }

data class NotificationReference(
    val type: NotificationType,
    val publicId: String,
)

data class Notification(
    val publicId: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val reference: NotificationReference?,
    val createdAt: Instant,
    val isSeen: Boolean,
    val isRead: Boolean,
    val announcementCategory: String? = null,
)

data class NotificationPage(
    val items: List<Notification>,
    val hasNext: Boolean,
)

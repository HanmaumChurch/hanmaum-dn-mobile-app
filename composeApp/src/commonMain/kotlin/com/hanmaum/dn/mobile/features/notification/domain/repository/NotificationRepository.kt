package com.hanmaum.dn.mobile.features.notification.domain.repository

import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationPage
import com.hanmaum.dn.mobile.features.notification.domain.model.UnreadStatus
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    suspend fun getNotifications(page: Int): Result<NotificationPage>
    /** Fetches on collection and after changes to the inbox. Never caches a member's status. */
    fun observeUnreadStatus(): Flow<UnreadStatus>
    suspend fun getUnseenCount(): Result<Int>
    suspend fun markAllSeen(): Result<Unit>
    suspend fun markRead(publicId: String): Result<Unit>
    suspend fun markAllRead(): Result<Unit>
    suspend fun delete(publicId: String): Result<Unit>
    suspend fun deleteAll(): Result<Unit>
    suspend fun getPushEnabled(): Result<Boolean>
    suspend fun setPushEnabled(enabled: Boolean): Result<Unit>
    suspend fun registerDeviceToken(token: String, platform: String): Result<Unit>
    suspend fun deleteDeviceToken(token: String): Result<Unit>
}

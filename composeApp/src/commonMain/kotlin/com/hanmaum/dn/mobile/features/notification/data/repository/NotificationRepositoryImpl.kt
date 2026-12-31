package com.hanmaum.dn.mobile.features.notification.data.repository

import com.hanmaum.dn.mobile.core.domain.model.ApiResponse
import com.hanmaum.dn.mobile.features.notification.data.model.NotificationPageResponse
import com.hanmaum.dn.mobile.features.notification.data.model.NotificationSettingsDto
import com.hanmaum.dn.mobile.features.notification.data.model.RegisterDeviceTokenRequest
import com.hanmaum.dn.mobile.features.notification.data.model.UnreadStatusResponse
import com.hanmaum.dn.mobile.features.notification.data.model.UnseenCountResponse
import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationPage
import com.hanmaum.dn.mobile.features.notification.domain.model.UnreadStatus
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update

class NotificationRepositoryImpl(
    private val client: HttpClient,
) : NotificationRepository {

    // A read may finish after Home resumes. Invalidate the snapshot even in that order.
    private val inboxRevision = MutableStateFlow(0L)

    override fun observeUnreadStatus(): Flow<UnreadStatus> = inboxRevision.mapNotNull { revision ->
        runCatching {
            val response = client.get("me/notifications/unread-status")
            check(response.status.isSuccess()) { "Unread status failed (${response.status})" }
            val body = response.body<ApiResponse<UnreadStatusResponse>>()
            val status = checkNotNull(body.data?.takeIf { body.success })
            // Never flash a snapshot from before a read completed.
            UnreadStatus(status.hasUnreadReleaseNotes, status.hasUnreadOtherNotifications)
                .takeIf { inboxRevision.value == revision }
        }.onFailure { if (it is CancellationException) throw it }.getOrNull()
    }

    private fun Result<Unit>.invalidateOnSuccess() = onSuccess { inboxRevision.update { it + 1 } }

    override suspend fun getNotifications(page: Int): Result<NotificationPage> = runCatching {
        val response = client.get("me/notifications?page=$page&size=20")
        check(response.status.isSuccess()) { "Notification load failed (${response.status})" }
        val body = response.body<ApiResponse<NotificationPageResponse>>()
        val data = body.data ?: error("Notification response is empty")
        NotificationPage(items = data.items.map { it.toDomain() }, hasNext = data.hasNext)
    }

    override suspend fun getUnseenCount(): Result<Int> = runCatching {
        val response = client.get("me/notifications/unseen-count")
        check(response.status.isSuccess()) { "unseen count failed (${response.status})" }
        response.body<ApiResponse<UnseenCountResponse>>().data?.count ?: 0
    }

    override suspend fun markAllSeen(): Result<Unit> = simplePost("me/notifications/mark-seen")

    override suspend fun markRead(publicId: String): Result<Unit> = runCatching {
        val response = client.post("me/notifications/$publicId/read")
        // 404: the entry was deleted meanwhile, so there is nothing left to mark.
        check(response.status.isSuccess() || response.status == HttpStatusCode.NotFound) {
            "mark read failed (${response.status})"
        }
    }.invalidateOnSuccess()

    override suspend fun markAllRead(): Result<Unit> = simplePost("me/notifications/read-all").invalidateOnSuccess()

    override suspend fun delete(publicId: String): Result<Unit> = runCatching {
        val response = client.delete("me/notifications/$publicId")
        check(response.status.isSuccess()) { "notification delete failed (${response.status})" }
    }.invalidateOnSuccess()

    override suspend fun deleteAll(): Result<Unit> = runCatching {
        val response = client.delete("me/notifications")
        check(response.status.isSuccess()) { "notifications clear failed (${response.status})" }
    }.invalidateOnSuccess()

    override suspend fun getPushEnabled(): Result<Boolean> = runCatching {
        val response = client.get("me/notification-settings")
        check(response.status.isSuccess()) { "settings load failed (${response.status})" }
        response.body<ApiResponse<NotificationSettingsDto>>().data?.pushEnabled ?: true
    }

    override suspend fun setPushEnabled(enabled: Boolean): Result<Unit> = runCatching {
        val response = client.put("me/notification-settings") {
            contentType(ContentType.Application.Json)
            setBody(NotificationSettingsDto(pushEnabled = enabled))
        }
        check(response.status.isSuccess()) { "settings save failed (${response.status})" }
    }

    override suspend fun registerDeviceToken(token: String, platform: String): Result<Unit> = runCatching {
        val response = client.put("me/device-tokens") {
            contentType(ContentType.Application.Json)
            setBody(RegisterDeviceTokenRequest(token = token, platform = platform))
        }
        check(response.status.isSuccess()) { "token register failed (${response.status})" }
    }

    override suspend fun deleteDeviceToken(token: String): Result<Unit> = runCatching {
        val response = client.delete("me/device-tokens/$token")
        check(response.status.isSuccess()) { "token delete failed (${response.status})" }
    }

    private suspend fun simplePost(path: String): Result<Unit> = runCatching {
        val response = client.post(path)
        check(response.status.isSuccess()) { "$path failed (${response.status})" }
    }
}

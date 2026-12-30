package com.hanmaum.dn.mobile.features.notification

import com.hanmaum.dn.mobile.core.domain.repository.TokenStorage
import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationPage
import com.hanmaum.dn.mobile.features.notification.domain.model.UnreadStatus
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository
import kotlinx.coroutines.CompletableDeferred
import kotlin.io.encoding.Base64
import kotlinx.coroutines.flow.emptyFlow

/** Holds an unsigned token with just the claims that identify a session. */
class SessionTokens : TokenStorage {
    private var access: String? = null

    fun signIn(subject: String) {
        val claims = """{"iss":"https://login.test","sub":"$subject"}"""
        access = "h.${Base64.UrlSafe.encode(claims.encodeToByteArray())}.s"
    }

    override fun saveAccessToken(token: String) { access = token }
    override fun getAccessToken(): String? = access
    override fun saveRefreshToken(token: String?) = Unit
    override fun getRefreshToken(): String? = null
    override fun clear() { access = null }
}

/** The server's side of a read receipt. Everything else about notifications is out of scope. */
class FakeReadInbox : NotificationRepository {
    var offline = false
    val attempts = mutableListOf<String>()
    val read = mutableSetOf<String>()

    /** Holds the next answer back, like a request waiting for its timeout. */
    var hold: CompletableDeferred<Unit>? = null

    override suspend fun markRead(publicId: String): Result<Unit> {
        attempts += publicId
        val fails = offline
        hold?.also { hold = null }?.await()
        if (fails) return Result.failure(IllegalStateException("offline"))
        read += publicId
        return Result.success(Unit)
    }

    override suspend fun getNotifications(page: Int) = Result.success(NotificationPage(emptyList(), hasNext = false))
    override fun observeUnreadStatus() = emptyFlow<UnreadStatus>()
    override suspend fun getUnseenCount() = Result.success(0)
    override suspend fun markAllSeen() = Result.success(Unit)
    override suspend fun markAllRead() = Result.success(Unit)
    override suspend fun delete(publicId: String) = Result.success(Unit)
    override suspend fun deleteAll() = Result.success(Unit)
    override suspend fun getPushEnabled() = Result.success(true)
    override suspend fun setPushEnabled(enabled: Boolean) = Result.success(Unit)
    override suspend fun registerDeviceToken(token: String, platform: String) = Result.success(Unit)
    override suspend fun deleteDeviceToken(token: String) = Result.success(Unit)
}

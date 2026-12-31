package com.hanmaum.dn.mobile.features.notification.presentation

import com.hanmaum.dn.mobile.core.push.PushManager
import com.hanmaum.dn.mobile.features.notification.SessionTokens
import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import com.hanmaum.dn.mobile.features.notification.domain.model.Notification
import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationPage
import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationReference
import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationType
import com.hanmaum.dn.mobile.features.notification.domain.model.UnreadStatus
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Instant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private fun sample(id: String, read: Boolean = false) = Notification(
    publicId = id,
    type = NotificationType.ANNOUNCEMENT,
    title = "새로운 소식이 있습니다!",
    body = "본문",
    reference = NotificationReference(NotificationType.ANNOUNCEMENT, "a-$id"),
    createdAt = Instant.parse("2026-07-15T10:00:00Z"),
    isSeen = false,
    isRead = read,
)

private class FakeNotificationRepository : NotificationRepository {
    var pages = mutableMapOf(0 to NotificationPage(listOf(sample("n1"), sample("n2", read = true)), hasNext = true),
                             1 to NotificationPage(listOf(sample("n3")), hasNext = false))
    var markAllSeenCalls = 0
    var markReadIds = mutableListOf<String>()
    var markAllReadCalls = 0
    var deletedIds = mutableListOf<String>()
    var deleteAllCalls = 0
    var failList = false
    var failDelete = false
    var failMarkAllSeen = false
    var failMarkRead = false

    override suspend fun getNotifications(page: Int) =
        if (failList) Result.failure(RuntimeException("boom")) else Result.success(pages.getValue(page))
    override fun observeUnreadStatus() = emptyFlow<UnreadStatus>()
    override suspend fun getUnseenCount() = Result.success(0)
    override suspend fun markAllSeen(): Result<Unit> {
        markAllSeenCalls++
        return if (failMarkAllSeen) Result.failure(RuntimeException("boom")) else Result.success(Unit)
    }
    override suspend fun markRead(publicId: String): Result<Unit> {
        if (failMarkRead) return Result.failure(RuntimeException("offline"))
        markReadIds += publicId
        return Result.success(Unit)
    }
    override suspend fun markAllRead(): Result<Unit> { markAllReadCalls++; return Result.success(Unit) }
    override suspend fun delete(publicId: String): Result<Unit> =
        if (failDelete) Result.failure(RuntimeException("boom")) else { deletedIds += publicId; Result.success(Unit) }
    override suspend fun deleteAll(): Result<Unit> { deleteAllCalls++; return Result.success(Unit) }
    override suspend fun getPushEnabled() = Result.success(true)
    override suspend fun setPushEnabled(enabled: Boolean) = Result.success(Unit)
    override suspend fun registerDeviceToken(token: String, platform: String) = Result.success(Unit)
    override suspend fun deleteDeviceToken(token: String) = Result.success(Unit)
}

private class BadgeRecordingPushManager : PushManager {
    val badges = mutableListOf<Int>()
    override val platform: String = "IOS"
    override suspend fun currentToken(): String? = null
    override suspend fun isPermissionGranted(): Boolean = true
    override suspend fun openNotificationSettings() = Unit
    override fun syncAppIconBadge(unseenCount: Int) { badges += unseenCount }
}

class NotificationListViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val push = BadgeRecordingPushManager()
    private val tokens = SessionTokens().apply { signIn("member") }

    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `load populates items and marks all seen`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        assertEquals(2, vm.uiState.value.items.size)
        assertTrue(vm.uiState.value.hasNext)
        assertEquals(1, repo.markAllSeenCalls)
        assertEquals(listOf(0), push.badges)
    }

    @Test
    fun `a failed mark-seen leaves the app icon alone`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository().apply { failMarkAllSeen = true }
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        assertEquals(1, repo.markAllSeenCalls)
        assertEquals(emptyList(), push.badges)
    }

    @Test
    fun `a failed load leaves the app icon alone`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository().apply { failList = true }
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        assertEquals(emptyList(), push.badges)
    }

    @Test
    fun `item click marks read optimistically and emits navigation`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        var navigated: String? = null
        val job = launch { navigated = vm.openAnnouncement.first() }
        advanceUntilIdle() // Let launch block start listening
        vm.onItemClick(vm.uiState.value.items[0]); advanceUntilIdle()
        assertTrue(vm.uiState.value.items[0].isRead)
        assertEquals(listOf("n1"), repo.markReadIds)
        assertEquals("a-n1", navigated)
        job.cancel()
    }

    @Test
    fun `release note reads its inbox id and opens its announcement id`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        val note = sample("release").copy(type = NotificationType.RELEASE_NOTE)
        val job = launch { assertEquals("a-release", vm.openAnnouncement.first()) }
        advanceUntilIdle()
        vm.onItemClick(note)
        advanceUntilIdle()
        assertTrue(job.isCompleted)
        assertEquals(listOf("release"), repo.markReadIds)
    }

    @Test
    fun `serve item click marks read and opens the opportunity`() = runTest(dispatcher) {
        val item = sample("n1").copy(
            type = NotificationType.SERVE_OPPORTUNITY,
            reference = NotificationReference(NotificationType.SERVE_OPPORTUNITY, "s-1"),
        )
        val repo = FakeNotificationRepository().apply { pages[0] = NotificationPage(listOf(item), hasNext = false) }
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        var opened: String? = null
        val job = launch { opened = vm.openServeOpportunity.first() }
        advanceUntilIdle()
        vm.onItemClick(item); advanceUntilIdle()
        assertEquals("s-1", opened)
        assertEquals(listOf("n1"), repo.markReadIds)
        job.cancel()
    }

    @Test
    fun `event item click marks read and opens the RSVP`() = runTest(dispatcher) {
        val item = sample("n1").copy(
            type = NotificationType.EVENT,
            reference = NotificationReference(NotificationType.EVENT, "e-1"),
        )
        val repo = FakeNotificationRepository().apply { pages[0] = NotificationPage(listOf(item), hasNext = false) }
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        var opened: String? = null
        val job = launch { opened = vm.openRsvp.first() }
        advanceUntilIdle()
        vm.onItemClick(item); advanceUntilIdle()
        assertEquals("e-1", opened)
        assertEquals(listOf("n1"), repo.markReadIds)
        job.cancel()
    }

    @Test
    fun `an item opened offline stays read and is delivered with the next load`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository().apply { failMarkRead = true }
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        vm.onItemClick(vm.uiState.value.items[0]); advanceUntilIdle()
        assertEquals(emptyList(), repo.markReadIds)

        repo.failMarkRead = false
        vm.load(); advanceUntilIdle()

        // The server's page still says unread at this point.
        assertTrue(vm.uiState.value.items[0].isRead)
        assertEquals(listOf("n1"), repo.markReadIds)
    }

    @Test
    fun `an item opened offline is not delivered for the next member`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository().apply { failMarkRead = true }
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        vm.onItemClick(vm.uiState.value.items[0]); advanceUntilIdle()

        repo.failMarkRead = false
        tokens.signIn("someone else")
        vm.load(); advanceUntilIdle()

        assertEquals(false, vm.uiState.value.items[0].isRead)
        assertEquals(emptyList(), repo.markReadIds)
    }

    @Test
    fun `read all flips every item`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        vm.onReadAll(); advanceUntilIdle()
        assertTrue(vm.uiState.value.allRead)
        assertEquals(1, repo.markAllReadCalls)
    }

    @Test
    fun `load more appends next page`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        vm.loadMore(); advanceUntilIdle()
        assertEquals(3, vm.uiState.value.items.size)
        assertEquals(false, vm.uiState.value.hasNext)
    }

    @Test
    fun `load failure surfaces error`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository().apply { failList = true }
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        assertTrue(vm.uiState.value.error != null)
    }

    @Test
    fun `delete removes the item and calls repository`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        vm.delete(vm.uiState.value.items[0]); advanceUntilIdle()
        assertEquals(1, vm.uiState.value.items.size)
        assertEquals(listOf("n1"), repo.deletedIds)
    }

    @Test
    fun `delete all empties the list and calls repository`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        vm.deleteAll(); advanceUntilIdle()
        assertTrue(vm.uiState.value.items.isEmpty())
        assertEquals(1, repo.deleteAllCalls)
    }

    @Test
    fun `delete failure resyncs from the server`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository().apply { failDelete = true }
        val vm = NotificationListViewModel(repo, push, NotificationReadReceipts(repo, tokens))
        vm.load(); advanceUntilIdle()
        vm.delete(vm.uiState.value.items[0]); advanceUntilIdle()
        // Optimistic removal is rolled back by a reload after the failed delete.
        assertEquals(2, vm.uiState.value.items.size)
    }
}

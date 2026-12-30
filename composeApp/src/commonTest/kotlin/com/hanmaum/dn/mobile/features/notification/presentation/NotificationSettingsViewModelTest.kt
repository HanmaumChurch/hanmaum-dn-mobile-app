package com.hanmaum.dn.mobile.features.notification.presentation

import com.hanmaum.dn.mobile.core.push.NotificationPermissionPrompt
import com.hanmaum.dn.mobile.core.push.PushManager
import com.hanmaum.dn.mobile.core.push.PushPreferencesImpl
import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationPage
import com.hanmaum.dn.mobile.features.notification.domain.model.UnreadStatus
import com.russhwolf.settings.MapSettings
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationSettingsViewModelTest {
    // Nested (not top-level) because NotificationListViewModelTest.kt already declares a
    // top-level `private class FakeNotificationRepository` in this same package — Kotlin
    // private top-level classes still bind to a single package-level JVM class name, so a
    // second one collides at compile time. Nesting it here keeps this file's fake local to
    // this file per the brief while avoiding that clash.
    private class FakeNotificationRepository : NotificationRepository {
        var pushEnabled = true
        val setPushEnabledCalls = mutableListOf<Boolean>()
        var failSetPush = false
        /** Failures to apply to the next saves in order, then success. */
        val saveOutcomes = ArrayDeque<Boolean>()
        var saveDurationMillis = 0L

        override suspend fun getNotifications(page: Int) =
            Result.success(NotificationPage(emptyList(), hasNext = false))
        override fun observeUnreadStatus() = emptyFlow<UnreadStatus>()
        override suspend fun getUnseenCount() = Result.success(0)
        override suspend fun markAllSeen(): Result<Unit> = Result.success(Unit)
        override suspend fun markRead(publicId: String): Result<Unit> = Result.success(Unit)
        override suspend fun markAllRead(): Result<Unit> = Result.success(Unit)
        override suspend fun delete(publicId: String): Result<Unit> = Result.success(Unit)
        override suspend fun deleteAll(): Result<Unit> = Result.success(Unit)
        override suspend fun getPushEnabled() = Result.success(pushEnabled)
        override suspend fun setPushEnabled(enabled: Boolean): Result<Unit> {
            setPushEnabledCalls += enabled
            delay(saveDurationMillis)
            val fail = saveOutcomes.removeFirstOrNull()?.not() ?: failSetPush
            return if (fail) Result.failure(RuntimeException("boom")) else Result.success(Unit)
        }
        override suspend fun registerDeviceToken(token: String, platform: String) = Result.success(Unit)
        override suspend fun deleteDeviceToken(token: String) = Result.success(Unit)
    }

    private class FakePushManager(var granted: Boolean = true) : PushManager {
        override val platform: String = "ANDROID"
        var settingsOpened = 0
        override suspend fun currentToken(): String? = null
        override suspend fun isPermissionGranted(): Boolean = granted
        var grantedByOpening: Boolean? = null
        override suspend fun openNotificationSettings() {
            settingsOpened++
            grantedByOpening?.let { granted = it }
        }
    }

    private val dispatcher = StandardTestDispatcher()
    private val push = FakePushManager()
    private val prompt = NotificationPermissionPrompt(PushPreferencesImpl(MapSettings()))

    private fun viewModel(repo: FakeNotificationRepository) = NotificationSettingsViewModel(repo, push, prompt)

    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `load reads server flag`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        repo.pushEnabled = false
        val vm = viewModel(repo)
        vm.load(); advanceUntilIdle()
        assertEquals(false, vm.uiState.value.pushEnabled)
    }

    @Test
    fun `toggle optimistically updates and calls server`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = viewModel(repo)
        vm.load(); advanceUntilIdle()
        vm.onToggle(false); advanceUntilIdle()
        assertEquals(false, vm.uiState.value.pushEnabled)
        assertEquals(listOf(false), repo.setPushEnabledCalls)
    }

    @Test
    fun `toggle reverts on server failure`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository().apply { failSetPush = true }
        val vm = viewModel(repo)
        vm.load(); advanceUntilIdle()
        vm.onToggle(false); advanceUntilIdle()
        assertEquals(true, vm.uiState.value.pushEnabled)
    }

    @Test
    fun `failed save shows the last server confirmed value and the error line`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = viewModel(repo)
        vm.load(); advanceUntilIdle()
        vm.onToggle(false); advanceUntilIdle()
        repo.failSetPush = true
        vm.onToggle(true); advanceUntilIdle()
        assertEquals(false, vm.uiState.value.pushEnabled)
        assertTrue(vm.uiState.value.saveFailed)
    }

    @Test
    fun `quick toggles reach the server in order`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = viewModel(repo)
        vm.load(); advanceUntilIdle()
        vm.onToggle(false); vm.onToggle(true); vm.onToggle(false); advanceUntilIdle()
        assertEquals(listOf(false, true, false), repo.setPushEnabledCalls)
        assertEquals(false, vm.uiState.value.pushEnabled)
        assertFalse(vm.uiState.value.saveFailed)
    }

    @Test
    fun `a new toggle clears the error line`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository().apply { saveOutcomes.addAll(listOf(false, true)) }
        val vm = viewModel(repo)
        vm.load(); advanceUntilIdle()
        vm.onToggle(false); advanceUntilIdle()
        assertTrue(vm.uiState.value.saveFailed)
        vm.onToggle(false); advanceUntilIdle()
        assertFalse(vm.uiState.value.saveFailed)
        assertEquals(false, vm.uiState.value.pushEnabled)
    }

    @Test
    fun `no hint while the system state is unknown`() = runTest(dispatcher) {
        val vm = viewModel(FakeNotificationRepository())
        assertEquals(SystemPushPermission.UNKNOWN, vm.uiState.value.systemPermission)
        assertFalse(vm.uiState.value.showPermissionHint)
        assertTrue(vm.uiState.value.toggleEnabled)
    }

    @Test
    fun `denied system permission disables the switch and shows the hint`() = runTest(dispatcher) {
        push.granted = false
        val vm = viewModel(FakeNotificationRepository())
        vm.refreshPermission(); advanceUntilIdle()
        assertTrue(vm.uiState.value.showPermissionHint)
        assertFalse(vm.uiState.value.toggleEnabled)
    }

    @Test
    fun `permission granted in system settings hides the hint on resume`() = runTest(dispatcher) {
        push.granted = false
        val vm = viewModel(FakeNotificationRepository())
        vm.refreshPermission(); advanceUntilIdle()
        push.granted = true
        vm.refreshPermission(); advanceUntilIdle()
        assertFalse(vm.uiState.value.showPermissionHint)
        assertTrue(vm.uiState.value.toggleEnabled)
    }

    @Test
    fun `system permission does not overwrite the server preference`() = runTest(dispatcher) {
        push.granted = false
        val repo = FakeNotificationRepository().apply { pushEnabled = true }
        val vm = viewModel(repo)
        vm.load(); vm.refreshPermission(); advanceUntilIdle()
        assertTrue(vm.uiState.value.pushEnabled)
        assertTrue(repo.setPushEnabledCalls.isEmpty())
    }

    @Test
    fun `startup dialog answer re-reads the system state`() = runTest(dispatcher) {
        push.granted = false
        val vm = viewModel(FakeNotificationRepository())
        vm.refreshPermission(); advanceUntilIdle()
        push.granted = true
        prompt.onAnswered(); advanceUntilIdle()
        assertEquals(SystemPushPermission.GRANTED, vm.uiState.value.systemPermission)
    }

    @Test
    fun `settings button opens the system notification settings`() = runTest(dispatcher) {
        val vm = viewModel(FakeNotificationRepository())
        vm.openSystemSettings(); advanceUntilIdle()
        assertEquals(1, push.settingsOpened)
    }

    @Test
    fun `a dialog answered from the settings button hides the hint`() = runTest(dispatcher) {
        push.granted = false
        push.grantedByOpening = true
        val vm = viewModel(FakeNotificationRepository())
        vm.refreshPermission(); advanceUntilIdle()
        vm.openSystemSettings(); advanceUntilIdle()
        assertFalse(vm.uiState.value.showPermissionHint)
    }

    @Test
    fun `an early failure is ignored while later saves are still queued`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository().apply {
            saveOutcomes.addAll(listOf(false, true, true))
            saveDurationMillis = 100
        }
        val vm = viewModel(repo)
        vm.load(); advanceUntilIdle()
        vm.onToggle(false); vm.onToggle(true); vm.onToggle(false)
        advanceTimeBy(150) // first save has failed, the other two are still queued
        assertFalse(vm.uiState.value.pushEnabled)
        assertFalse(vm.uiState.value.saveFailed)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.pushEnabled)
        assertFalse(vm.uiState.value.saveFailed)
    }
}

package com.hanmaum.dn.mobile.features.serve

import com.hanmaum.dn.mobile.core.domain.model.MemberStatus
import com.hanmaum.dn.mobile.features.notification.FakeReadInbox
import com.hanmaum.dn.mobile.features.notification.SessionTokens
import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import com.hanmaum.dn.mobile.features.serve.FakeServeRepository.Companion.detail
import com.hanmaum.dn.mobile.features.serve.domain.model.RegisterResult
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeResult
import com.hanmaum.dn.mobile.features.serve.presentation.detail.ServeAction
import com.hanmaum.dn.mobile.features.serve.presentation.detail.ServeDetailProblem
import com.hanmaum.dn.mobile.features.serve.presentation.detail.ServeDetailViewModel
import com.hanmaum.dn.mobile.features.serve.presentation.detail.ServeRefusal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ServeDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeServeRepository
    private lateinit var members: FakeMembers
    private val tokens = SessionTokens().apply { signIn("member") }
    private val inbox = FakeReadInbox()
    private val receipts = NotificationReadReceipts(inbox, tokens)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repo = FakeServeRepository()
        members = FakeMembers()
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.opened(): ServeDetailViewModel =
        ServeDetailViewModel("o1", repo, members, receipts).also { advanceUntilIdle() }

    // ─── Priority: cancelled → registered → started → full → open ────────────────────────

    @Test
    fun aFreeSpotOffersTheSignUp() = runTest {
        repo.answerDetail(ServeResult.Success(detail(count = 8, capacity = 12)))

        val state = opened().uiState.value

        assertEquals(ServeAction.OPEN, state.action)
        assertTrue(state.canRegister)
    }

    @Test
    fun theOwnSignUpWinsOverFullAndStarted() = runTest {
        repo.answerDetail(ServeResult.Success(detail(count = 12, capacity = 12, registered = true, hasStarted = true)))

        val state = opened().uiState.value

        assertEquals(ServeAction.REGISTERED, state.action)
        assertFalse(state.canRegister)
    }

    @Test
    fun startedWinsOverFull() = runTest {
        repo.answerDetail(ServeResult.Success(detail(count = 12, capacity = 12, hasStarted = true)))

        assertEquals(ServeAction.STARTED, opened().uiState.value.action)
    }

    @Test
    fun noFreeSpotIsFull() = runTest {
        repo.answerDetail(ServeResult.Success(detail(count = 12, capacity = 12)))

        val state = opened().uiState.value

        assertEquals(ServeAction.FULL, state.action)
        assertFalse(state.canRegister)
    }

    @Test
    fun cancelledWinsOverEverything() = runTest {
        repo.answerDetail(
            ServeResult.Success(detail(count = 12, capacity = 12, registered = true, hasStarted = true, cancelled = true)),
        )

        val state = opened().uiState.value

        assertEquals(ServeAction.CANCELLED, state.action)
        assertFalse(state.canRegister)
    }

    @Test
    fun aCancelledOpportunityWithFreeSpotsOffersNoSignUp() = runTest {
        repo.answerDetail(ServeResult.Success(detail(count = 1, capacity = 12, cancelled = true)))
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        assertEquals(ServeAction.CANCELLED, vm.uiState.value.action)
        assertEquals(0, repo.registerCalls)
    }

    @Test
    fun aCancellationWhileThePageIsOpenShowsCancelledAndNoError() = runTest {
        repo.answerDetail(ServeResult.Success(detail()))
        repo.answerRegister(RegisterResult.Cancelled)
        repo.answerDetail(ServeResult.Success(detail(cancelled = true)))
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(ServeAction.CANCELLED, state.action)
        assertFalse(state.registerFailed)
        assertNull(state.problem)
        assertEquals(2, repo.detailCalls)
    }

    @Test
    fun aCancellationStaysWhenTheReloadFails() = runTest {
        repo.answerDetail(ServeResult.Success(detail()))
        repo.answerRegister(RegisterResult.Cancelled)
        repo.answerDetail(ServeResult.Failed)
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        assertEquals(ServeAction.CANCELLED, vm.uiState.value.action)
        assertTrue(vm.uiState.value.refreshFailed)
    }

    // ─── Signing up ──────────────────────────────────────────────────────────

    @Test
    fun aSignUpShowsTheServerAnswer() = runTest {
        repo.answerDetail(ServeResult.Success(detail(count = 8)))
        repo.answerRegister(RegisterResult.Success(detail(count = 9, registered = true)))
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        assertEquals(ServeAction.REGISTERED, vm.uiState.value.action)
        assertEquals(9L, vm.uiState.value.detail?.registrationCount)
        assertFalse(vm.uiState.value.isRegistering)
    }

    @Test
    fun aSecondTapWhileSigningUpSendsNothing() = runTest {
        repo.answerDetail(ServeResult.Success(detail()))
        val held = repo.holdRegister()
        val vm = opened()

        vm.register()
        vm.register()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isRegistering)
        assertFalse(vm.uiState.value.canRegister)
        assertEquals(1, repo.registerCalls)

        held.complete(RegisterResult.Success(detail(registered = true)))
        advanceUntilIdle()
        assertEquals(ServeAction.REGISTERED, vm.uiState.value.action)
    }

    @Test
    fun aFailedSignUpIsNotShownAsDoneAndCanBeRetried() = runTest {
        repo.answerDetail(ServeResult.Success(detail()))
        repo.answerRegister(RegisterResult.Failed)
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.registerFailed)
        assertEquals(ServeAction.OPEN, vm.uiState.value.action)
        assertTrue(vm.uiState.value.canRegister)

        // The first attempt had reached the server after all: the retry answers with it.
        repo.answerRegister(RegisterResult.Success(detail(count = 9, registered = true)))
        vm.register()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.registerFailed)
        assertEquals(ServeAction.REGISTERED, vm.uiState.value.action)
        assertEquals(2, repo.registerCalls)
    }

    @Test
    fun startPassingWhileOpenShowsStartedNotFullOrError() = runTest {
        // Loaded while open; by the server's clock it started before the tap.
        repo.answerDetail(ServeResult.Success(detail(count = 12, capacity = 13)))
        repo.answerRegister(RegisterResult.Started)
        repo.answerDetail(ServeResult.Success(detail(count = 12, capacity = 13, hasStarted = true)))
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(ServeAction.STARTED, state.action)
        assertFalse(state.registerFailed)
        assertNull(state.problem)
        assertEquals(2, repo.detailCalls)
    }

    @Test
    fun aRefusalStaysWhenTheReloadFails() = runTest {
        repo.answerDetail(ServeResult.Success(detail(count = 11, capacity = 12)))
        repo.answerRegister(RegisterResult.Full)
        repo.answerDetail(ServeResult.Failed)
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        assertEquals(ServeRefusal.FULL, vm.uiState.value.refusal)
        assertEquals(ServeAction.FULL, vm.uiState.value.action)
        assertTrue(vm.uiState.value.refreshFailed)
        // The loaded 11/12 must not stand next to 마감 as if it were current.
        assertNull(vm.uiState.value.confirmedCount)

        repo.answerDetail(ServeResult.Success(detail(count = 12, capacity = 12)))
        vm.refresh()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.refreshFailed)
        assertNull(vm.uiState.value.refusal)
        assertEquals(12L, vm.uiState.value.confirmedCount)
        assertEquals(ServeAction.FULL, vm.uiState.value.action)
    }

    @Test
    fun aReloadWithNewerDataRestoresTheNormalPriority() = runTest {
        repo.answerDetail(ServeResult.Success(detail(count = 11, capacity = 12)))
        repo.answerRegister(RegisterResult.Full)
        // Someone cancelled meanwhile: a spot is free again.
        repo.answerDetail(ServeResult.Success(detail(count = 10, capacity = 12)))
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        assertEquals(ServeAction.OPEN, vm.uiState.value.action)
    }

    @Test
    fun aVanishedOpportunityIsNotFoundOnSignUp() = runTest {
        repo.answerDetail(ServeResult.Success(detail()))
        repo.answerRegister(RegisterResult.NotFound)
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        assertEquals(ServeDetailProblem.NOT_FOUND, vm.uiState.value.problem)
    }

    @Test
    fun aMissingOpportunityIsNotFoundOnOpen() = runTest {
        repo.answerDetail(ServeResult.NotFound)

        assertEquals(ServeDetailProblem.NOT_FOUND, opened().uiState.value.problem)
    }

    @Test
    fun aFailedLoadOffersARetry() = runTest {
        repo.answerDetail(ServeResult.Failed)
        val vm = opened()
        assertEquals(ServeDetailProblem.FAILED, vm.uiState.value.problem)

        repo.answerDetail(ServeResult.Success(detail()))
        vm.load()
        advanceUntilIdle()

        assertNull(vm.uiState.value.problem)
        assertEquals(ServeAction.OPEN, vm.uiState.value.action)
    }

    // ─── The notification that led here ──────────────────────────────────────

    @Test
    fun aRetryAfterAnOutageAlsoDeliversTheReadReceipt() = runTest {
        inbox.offline = true
        receipts.markRead("n1")
        repo.answerDetail(ServeResult.Failed)
        val vm = opened()
        assertEquals(listOf("n1"), inbox.attempts, "a failed load means there is still no connection")

        inbox.offline = false
        repo.answerDetail(ServeResult.Success(detail()))
        vm.load()
        advanceUntilIdle()

        assertEquals(setOf("n1"), inbox.read)
        assertFalse(receipts.isOpen("n1"))
    }

    @Test
    fun aLogoutBeforeTheRetryDeliversNothing() = runTest {
        inbox.offline = true
        receipts.markRead("n1")
        repo.answerDetail(ServeResult.Failed)
        val vm = opened()

        inbox.offline = false
        tokens.clear()
        receipts.clear()
        tokens.signIn("someone else")
        repo.answerDetail(ServeResult.Success(detail()))
        vm.load()
        advanceUntilIdle()

        assertEquals(emptySet(), inbox.read)
        assertEquals(listOf("n1"), inbox.attempts)
    }

    // ─── 403, like the check-in ──────────────────────────────────────────────

    @Test
    fun aForbiddenSignUpOfAPendingMemberGoesToTheWaitingScreen() = runTest {
        members.status = MemberStatus.PENDING
        repo.answerDetail(ServeResult.Success(detail()))
        repo.answerRegister(RegisterResult.Forbidden)
        val vm = opened()

        vm.register()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.navigateToPending)
        vm.onPendingNavigationHandled()
        assertFalse(vm.uiState.value.navigateToPending)
    }

    @Test
    fun aForbiddenReadOfAnotherStatusShowsTheHint() = runTest {
        members.status = MemberStatus.ACTIVE
        repo.answerDetail(ServeResult.Forbidden)

        val state = opened().uiState.value

        assertEquals(ServeDetailProblem.FORBIDDEN, state.problem)
        assertFalse(state.navigateToPending)
        assertEquals(1, members.profileCalls)
    }

    @Test
    fun aFailedAccountLookupShowsTheHint() = runTest {
        members.status = null
        repo.answerDetail(ServeResult.Forbidden)

        val state = opened().uiState.value

        assertEquals(ServeDetailProblem.FORBIDDEN, state.problem)
        assertFalse(state.navigateToPending)
    }
}

package com.hanmaum.dn.mobile.features.profile

import com.hanmaum.dn.mobile.features.consent.FakeConsentSession
import com.hanmaum.dn.mobile.features.member.domain.repository.AccountDeletionException
import com.hanmaum.dn.mobile.features.member.domain.repository.AccountDeletionFailure
import com.hanmaum.dn.mobile.features.member.domain.repository.AccountRepository
import com.hanmaum.dn.mobile.features.member.domain.repository.LocalMemberData
import com.hanmaum.dn.mobile.features.profile.presentation.DeleteAccountStep
import com.hanmaum.dn.mobile.features.profile.presentation.DeleteAccountUiState
import com.hanmaum.dn.mobile.features.profile.presentation.DeleteAccountViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DeleteAccountViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val session = FakeConsentSession()
    private var answer = CompletableDeferred<Result<Unit>>()
    private var requests = 0
    private var localClears = 0
    private val viewModel = DeleteAccountViewModel(
        accounts = object : AccountRepository {
            override suspend fun deleteMyAccount(): Result<Unit> { requests++; return answer.await() }
        },
        session = session,
        localData = object : LocalMemberData {
            override fun clear() { localClears++ }
        },
    )
    private val state get() = viewModel.uiState.value

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.confirmDeletion() {
        viewModel.start()
        viewModel.proceed()
        viewModel.confirm()
        runCurrent()
    }

    @Test
    fun `nothing is sent before the second confirmation`() = runTest(dispatcher) {
        viewModel.confirm()
        viewModel.start()
        viewModel.confirm()
        viewModel.proceed()
        runCurrent()
        assertEquals(DeleteAccountStep.CONFIRM, state.step)
        viewModel.cancel()
        assertEquals(DeleteAccountUiState(), state)
        assertEquals(0, requests)
    }

    @Test
    fun `a confirmed deletion clears the device and forgets Face ID`() = runTest(dispatcher) {
        confirmDeletion()
        assertEquals(0, session.logoutCalls)
        answer.complete(Result.success(Unit))
        runCurrent()
        assertEquals(DeleteAccountStep.DELETED, state.step)
        assertTrue(state.isAccountGone)
        assertEquals(1, localClears)
        assertEquals(1, session.logoutCalls)
        assertTrue(session.forgotBiometric)
    }

    @Test
    fun `a failure keeps the member signed in and can be repeated`() = runTest(dispatcher) {
        confirmDeletion()
        answer.complete(Result.failure(AccountDeletionException(AccountDeletionFailure.REFUSED)))
        runCurrent()
        assertEquals(DeleteAccountUiState(DeleteAccountStep.CONFIRM, AccountDeletionFailure.REFUSED), state)
        assertNotNull(session.scope())
        assertEquals(0, localClears)
        assertEquals(0, session.logoutCalls)

        answer = CompletableDeferred(Result.success(Unit))
        viewModel.confirm()
        runCurrent()
        assertEquals(DeleteAccountStep.DELETED, state.step)
    }

    @Test
    fun `an unknown failure does not claim the account is unchanged`() = runTest(dispatcher) {
        confirmDeletion()
        answer.complete(Result.failure(IllegalStateException()))
        runCurrent()
        assertEquals(AccountDeletionFailure.UNCONFIRMED, state.failure)
    }

    @Test
    fun `a running deletion cannot be sent twice or dismissed`() = runTest(dispatcher) {
        confirmDeletion()
        viewModel.confirm()
        viewModel.cancel()
        runCurrent()
        assertEquals(1, requests)
        assertEquals(DeleteAccountStep.DELETING, state.step)
    }

    @Test
    fun `leaving the login screen ends only a finished deletion`() = runTest(dispatcher) {
        confirmDeletion()
        viewModel.onLoginLeft()
        assertEquals(DeleteAccountStep.DELETING, state.step)
        answer.complete(Result.success(Unit))
        runCurrent()
        viewModel.onLoginLeft()
        assertFalse(state.isAccountGone)
        viewModel.start()
        assertEquals(DeleteAccountStep.EXPLAIN, state.step)
    }
}

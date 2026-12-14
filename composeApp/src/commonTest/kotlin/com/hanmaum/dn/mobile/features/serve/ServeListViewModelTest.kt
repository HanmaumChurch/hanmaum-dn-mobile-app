package com.hanmaum.dn.mobile.features.serve

import com.hanmaum.dn.mobile.core.domain.model.MemberStatus
import com.hanmaum.dn.mobile.features.serve.FakeServeRepository.Companion.opportunity
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeResult
import com.hanmaum.dn.mobile.features.serve.presentation.list.ServeListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class ServeListViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeServeRepository
    private lateinit var members: FakeMembers

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repo = FakeServeRepository()
        members = FakeMembers()
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun nothingIsLoadedBeforeTheTabAsks() = runTest {
        ServeListViewModel(repo, members)
        advanceUntilIdle()

        assertEquals(0, repo.listCalls)
    }

    @Test
    fun aRefreshShowsTheRowsInServerOrder() = runTest {
        repo.answerList(ServeResult.Success(listOf(opportunity("a"), opportunity("b"))))
        val vm = ServeListViewModel(repo, members)

        vm.refresh()
        assertTrue(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.count)
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), vm.uiState.value.opportunities.map { it.publicId })
        assertEquals(2, vm.uiState.value.count)
    }

    @Test
    fun comingBackReadsTheCurrentCount() = runTest {
        repo.answerList(ServeResult.Success(listOf(opportunity(count = 8))))
        repo.answerList(ServeResult.Success(listOf(opportunity(count = 9))))
        val vm = ServeListViewModel(repo, members)
        vm.refresh()
        advanceUntilIdle()

        vm.refresh()
        // The rows stay on screen while the reload runs.
        assertFalse(vm.uiState.value.isLoading)
        advanceUntilIdle()

        assertEquals(9L, vm.uiState.value.opportunities.single().registrationCount)
    }

    @Test
    fun anOutdatedAnswerIsDropped() = runTest {
        val slow = repo.holdList()
        repo.answerList(ServeResult.Success(listOf(opportunity(count = 9))))
        val vm = ServeListViewModel(repo, members)

        vm.refresh()
        vm.refresh()
        advanceUntilIdle()
        slow.complete(ServeResult.Success(listOf(opportunity(count = 8))))
        advanceUntilIdle()

        assertEquals(9L, vm.uiState.value.opportunities.single().registrationCount)
    }

    @Test
    fun aFailedReloadDoesNotPassOldCountsAsCurrent() = runTest {
        repo.answerList(ServeResult.Success(listOf(opportunity())))
        repo.answerList(ServeResult.Failed)
        val vm = ServeListViewModel(repo, members)
        vm.refresh()
        advanceUntilIdle()

        vm.refresh()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.hasError)
        assertTrue(vm.uiState.value.opportunities.isEmpty())
        assertNull(vm.uiState.value.count)
    }

    @Test
    fun noOpportunitiesIsEmptyNotAnError() = runTest {
        repo.answerList(ServeResult.Success(emptyList()))
        val vm = ServeListViewModel(repo, members)

        vm.refresh()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.hasError)
        assertEquals(0, vm.uiState.value.count)
    }

    @Test
    fun aForbiddenListSendsAPendingMemberToTheWaitingScreenOnce() = runTest {
        members.status = MemberStatus.PENDING
        repo.answerList(ServeResult.Forbidden)
        repo.answerList(ServeResult.Forbidden)
        val vm = ServeListViewModel(repo, members)

        vm.refresh()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isForbidden)
        assertTrue(vm.uiState.value.navigateToPending)
        vm.onPendingNavigationHandled()

        vm.refresh()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.navigateToPending)
        assertEquals(1, members.profileCalls)
    }

    @Test
    fun aForbiddenListOfAnActiveMemberShowsTheHint() = runTest {
        repo.answerList(ServeResult.Forbidden)
        val vm = ServeListViewModel(repo, members)

        vm.refresh()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isForbidden)
        assertFalse(vm.uiState.value.navigateToPending)
    }
}

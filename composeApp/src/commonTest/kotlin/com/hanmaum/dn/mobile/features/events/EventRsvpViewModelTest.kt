package com.hanmaum.dn.mobile.features.events

import com.hanmaum.dn.mobile.features.events.domain.model.EventRsvp
import com.hanmaum.dn.mobile.features.events.domain.model.RespondResult
import com.hanmaum.dn.mobile.features.events.domain.model.RsvpStatus
import com.hanmaum.dn.mobile.features.events.presentation.EventRsvpViewModel
import com.hanmaum.dn.mobile.features.notification.FakeReadInbox
import com.hanmaum.dn.mobile.features.notification.SessionTokens
import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import kotlinx.coroutines.CompletableDeferred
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class EventRsvpViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeEventRsvpRepository
    private lateinit var prefs: FakeEventRsvpPreferences

    private val base = Instant.parse("2026-08-29T09:00:00Z")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repo = FakeEventRsvpRepository()
        prefs = FakeEventRsvpPreferences()
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun event(id: String, status: RsvpStatus? = null, deadlineInDays: Int = 3) = EventRsvp(
        publicId = id,
        title = "행사 $id",
        windowStart = base,
        windowEnd = base + deadlineInDays.days,
        announcementId = null,
        myStatus = status,
    )

    private val inbox = FakeReadInbox()
    private val receipts = NotificationReadReceipts(inbox, SessionTokens().apply { signIn("member") })

    private fun vm() = EventRsvpViewModel(repo, prefs, receipts)

    @Test
    fun pendingHoldsUnansweredAndMaybeSortedByDeadline() = runTest(dispatcher) {
        repo.activeResult = Result.success(
            listOf(
                event("a", RsvpStatus.GOING, deadlineInDays = 1),
                event("b", null, deadlineInDays = 9),
                event("c", RsvpStatus.MAYBE, deadlineInDays = 4),
                event("d", RsvpStatus.NOT_GOING, deadlineInDays = 2),
            ),
        )
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        assertEquals(listOf("c", "b"), vm.uiState.value.pending.map { it.publicId })
        assertEquals(listOf("a", "d"), vm.uiState.value.answered.map { it.publicId })
        assertEquals(2, vm.uiState.value.pendingCount)
        assertEquals(1, vm.uiState.value.goingCount)
        assertEquals(1, vm.uiState.value.notGoingCount)
    }

    @Test
    fun theSheetIsOfferedOnlyForAGenuinelyUnansweredEvent() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("maybe", RsvpStatus.MAYBE)))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        assertFalse(vm.uiState.value.visible)
    }

    @Test
    fun theSheetStaysDownForAnEventAlreadyPutOff() = runTest(dispatcher) {
        prefs.handled += "a"
        repo.activeResult = Result.success(listOf(event("a")))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        assertFalse(vm.uiState.value.visible)
        // Still pending though — the RSVP screen is the way back to it.
        assertEquals(listOf("a"), vm.uiState.value.pending.map { it.publicId })
    }

    @Test
    fun dismissingAnswersNothing() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a")))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()
        assertTrue(vm.uiState.value.visible)

        vm.dismissSheet()

        assertFalse(vm.uiState.value.visible)
        assertEquals(emptyList(), repo.respondCalls)
        assertNull(vm.uiState.value.events.first().myStatus)
        assertTrue("a" in prefs.handled)
    }

    @Test
    fun respondingAppliesTheStatusImmediately() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a")))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        vm.respond("a", RsvpStatus.NOT_GOING); advanceUntilIdle()

        assertEquals(RsvpStatus.NOT_GOING, vm.uiState.value.events.first().myStatus)
        assertNull(vm.uiState.value.respondingTo)
        assertEquals(listOf("a" to RsvpStatus.NOT_GOING), repo.respondCalls)
    }

    @Test
    fun aRefusedAnswerRevertsToThePreviousStatus() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a", RsvpStatus.MAYBE)))
        repo.respondResults["a"] = RespondResult.WindowClosed
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        vm.respond("a", RsvpStatus.GOING); advanceUntilIdle()

        assertEquals(RsvpStatus.MAYBE, vm.uiState.value.events.first().myStatus)
        assertNotNull(vm.uiState.value.rowErrors["a"])
    }

    @Test
    fun anUndeliveredAnswerIsTakenBackAndCanBeSentAgain() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a")))
        repo.respondResults["a"] = RespondResult.Failed
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        vm.respond("a", RsvpStatus.GOING); advanceUntilIdle()

        assertNull(vm.uiState.value.events.first().myStatus)
        assertNotNull(vm.uiState.value.rowErrors["a"])
        assertFalse("a" in prefs.handled, "only an answer the server confirmed counts as handled")

        repo.respondResults.clear()
        vm.respond("a", RsvpStatus.GOING); advanceUntilIdle()

        assertEquals(RsvpStatus.GOING, vm.uiState.value.events.first().myStatus)
        assertTrue(vm.uiState.value.rowErrors.isEmpty())
        assertTrue("a" in prefs.handled)
    }

    @Test
    fun aLoadThatStartedEarlierDoesNotUndoAConfirmedAnswer() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a"), event("b")))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()
        val load = CompletableDeferred<Unit>().also { repo.holdLoad = it }
        vm.refresh(); advanceUntilIdle()

        vm.respond("b", RsvpStatus.GOING); advanceUntilIdle()
        load.complete(Unit); advanceUntilIdle()

        assertEquals(RsvpStatus.GOING, vm.uiState.value.events.first { it.publicId == "b" }.myStatus)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun aLoadDuringAnAnswerKeepsItBusyUntilTheServerDecides() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a"), event("b", RsvpStatus.MAYBE)))
        repo.respondResults["b"] = RespondResult.Failed
        val vm = vm()
        vm.refresh(); advanceUntilIdle()
        val answer = CompletableDeferred<Unit>().also { repo.holdRespond = it }
        vm.respond("b", RsvpStatus.GOING); advanceUntilIdle()

        vm.refresh(); advanceUntilIdle()

        assertEquals("b", vm.uiState.value.respondingTo)
        assertEquals(RsvpStatus.GOING, vm.uiState.value.events.first { it.publicId == "b" }.myStatus)

        answer.complete(Unit); advanceUntilIdle()

        assertNull(vm.uiState.value.respondingTo)
        assertEquals(RsvpStatus.MAYBE, vm.uiState.value.events.first { it.publicId == "b" }.myStatus)
        assertNotNull(vm.uiState.value.rowErrors["b"])
    }

    @Test
    fun anErrorShownDuringALoadOutlivesIt() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a")))
        repo.respondResults["a"] = RespondResult.Failed
        val vm = vm()
        vm.refresh(); advanceUntilIdle()
        val load = CompletableDeferred<Unit>().also { repo.holdLoad = it }
        vm.refresh(); advanceUntilIdle()
        vm.respond("a", RsvpStatus.GOING); advanceUntilIdle()

        load.complete(Unit); advanceUntilIdle()
        assertNotNull(vm.uiState.value.rowErrors["a"])

        vm.refresh(); advanceUntilIdle()
        assertTrue(vm.uiState.value.rowErrors.isEmpty(), "a load that started afterwards clears it")
    }

    @Test
    fun aLoadThatStartedAfterTheAnswerShowsTheServersVersion() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a")))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()
        vm.respond("a", RsvpStatus.GOING); advanceUntilIdle()

        // Changed on another device meanwhile.
        repo.activeResult = Result.success(listOf(event("a", RsvpStatus.NOT_GOING)))
        vm.refresh(); advanceUntilIdle()

        assertEquals(RsvpStatus.NOT_GOING, vm.uiState.value.events.first().myStatus)
    }

    @Test
    fun onlyTheLatestLoadCounts() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("old")))
        val vm = vm()
        val first = CompletableDeferred<Unit>().also { repo.holdLoad = it }
        vm.refresh(); advanceUntilIdle()
        repo.activeResult = Result.success(listOf(event("new")))
        vm.refresh(); advanceUntilIdle()

        first.complete(Unit); advanceUntilIdle()

        assertEquals(listOf("new"), vm.uiState.value.events.map { it.publicId })
    }

    @Test
    fun repeatingTheSameAnswerIsNotAnError() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a")))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        vm.respond("a", RsvpStatus.GOING); advanceUntilIdle()
        vm.respond("a", RsvpStatus.GOING); advanceUntilIdle()

        assertTrue(vm.uiState.value.rowErrors.isEmpty())
        assertEquals(RsvpStatus.GOING, vm.uiState.value.events.first().myStatus)
        assertEquals(2, repo.respondCalls.size)
    }

    @Test
    fun answeringStopsTheSheetFromAskingAgain() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a")))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        vm.respond("a", RsvpStatus.GOING); advanceUntilIdle()

        assertTrue("a" in prefs.handled)
    }

    @Test
    fun anEmptyListOffersNoSheetAndNoSections() = runTest(dispatcher) {
        repo.activeResult = Result.success(emptyList())
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        assertFalse(vm.uiState.value.visible)
        assertEquals(emptyList(), vm.uiState.value.pending)
        assertEquals(emptyList(), vm.uiState.value.answered)
    }

    @Test
    fun anRsvpIsClosedOnlyOnceTheServerNoLongerListsIt() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("open")))
        val vm = vm()
        assertFalse(vm.uiState.value.isClosed("expired"), "nothing is known before the first load")

        vm.refresh(); advanceUntilIdle()

        assertTrue(vm.uiState.value.isClosed("expired"))
        assertFalse(vm.uiState.value.isClosed("open"))
    }

    @Test
    fun anUnreadableRsvpIsNotClosedAndLoadsWithTheNextTry() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("other")))
        repo.unreadableIds = setOf("a")
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        assertFalse(vm.uiState.value.isClosed("a"))
        assertEquals(setOf("a"), vm.uiState.value.unreadableIds)

        repo.activeResult = Result.success(listOf(event("other"), event("a")))
        repo.unreadableIds = emptySet()
        vm.refresh(); advanceUntilIdle()

        assertTrue(vm.uiState.value.unreadableIds.isEmpty())
        assertEquals(listOf("other", "a"), vm.uiState.value.events.map { it.publicId })
    }

    @Test
    fun aFailedLoadDoesNotCallAnRsvpClosed() = runTest(dispatcher) {
        repo.activeResult = Result.failure(RuntimeException("network down"))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        assertFalse(vm.uiState.value.isClosed("a"))
    }

    @Test
    fun theSheetDoesNotAskAgainForAnAnswerGivenOnTheRsvpScreen() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a")))
        val home = vm()
        home.refresh(); advanceUntilIdle()
        assertTrue(home.uiState.value.visible)
        val screen = vm()
        screen.refresh(); advanceUntilIdle()
        screen.respond("a", RsvpStatus.GOING); advanceUntilIdle()

        // Back on Home, before the server has answered.
        home.refresh()

        assertFalse(home.uiState.value.visible)
    }

    @Test
    fun anOpenSheetStaysWhileTheListReloads() = runTest(dispatcher) {
        repo.activeResult = Result.success(listOf(event("a")))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        vm.refresh()

        assertTrue(vm.uiState.value.visible)
    }

    @Test
    fun aNotificationOpenedOfflineIsMarkedReadWithTheNextLoad() = runTest(dispatcher) {
        inbox.offline = true
        receipts.markRead("n1")
        inbox.offline = false

        repo.activeResult = Result.success(listOf(event("a")))
        vm().refresh(); advanceUntilIdle()

        assertEquals(setOf("n1"), inbox.read)
    }

    @Test
    fun aLoadFailureSurfacesAnErrorWithoutBlockingHome() = runTest(dispatcher) {
        repo.activeResult = Result.failure(RuntimeException("network down"))
        val vm = vm()
        vm.refresh(); advanceUntilIdle()

        assertNotNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.visible)
        assertFalse(vm.uiState.value.isLoading)
    }
}

package com.hanmaum.dn.mobile.features.attendance

import com.hanmaum.dn.mobile.core.domain.model.MemberStatus
import com.hanmaum.dn.mobile.core.location.DeviceLocation
import com.hanmaum.dn.mobile.core.location.LocationResult
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceCheckIn
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceCheckInResult
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceEntry
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceHistory
import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceSummary
import com.hanmaum.dn.mobile.features.attendance.presentation.AttendanceViewModel
import com.hanmaum.dn.mobile.features.member.data.model.MemberResponse
import com.hanmaum.dn.mobile.features.member.domain.model.PreparedProfileImage
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeMemberRepository : MemberRepository {
    var status: MemberStatus = MemberStatus.ACTIVE
    var profileCalls = 0

    override suspend fun getMyProfile(): Result<MemberResponse> {
        profileCalls++
        return Result.success(MemberResponse(publicId = "p1", firstName = "길동", lastName = "홍", status = status))
    }

    override suspend fun updateMyProfile(
        phoneNumber: String?, birthDate: String?,
        street: String?, houseNumber: String?, zipCode: String?, city: String?,
        identityStatus: String?, workOrSchool: String?,
    ): Result<MemberResponse> = getMyProfile()
    override suspend fun uploadProfileImage(
        image: PreparedProfileImage,
        onProgress: (sent: Long, total: Long?) -> Unit,
    ): Result<MemberResponse> = getMyProfile()
    override suspend fun deleteProfileImage(): Result<MemberResponse> = getMyProfile()
}

@OptIn(ExperimentalCoroutinesApi::class)
class AttendanceViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepo: FakeAttendanceRepository
    private lateinit var fakePrefs: FakeAttendancePreferences
    private lateinit var fakeLocationProvider: FakeCurrentLocationProvider
    private lateinit var fakeLocationPrefs: FakeLocationPreferences
    private lateinit var fakeMembers: FakeMemberRepository

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepo = FakeAttendanceRepository()
        fakePrefs = FakeAttendancePreferences()
        fakeLocationProvider = FakeCurrentLocationProvider()
        fakeLocationPrefs = FakeLocationPreferences()
        fakeMembers = FakeMemberRepository()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Returns today's day-of-week name (e.g. "SUNDAY") so the VM's load() picks it up. */
    private fun todayName(): String =
        kotlin.time.Clock.System.now()
            .toLocalDateTime(TimeZone.of("Europe/Berlin"))
            .dayOfWeek.name

    /** Returns today's ISO date string, matching how the VM stamps a check-in. */
    private fun todayIso(): String =
        kotlin.time.Clock.System.now()
            .toLocalDateTime(TimeZone.of("Europe/Berlin"))
            .date.toString()

    private fun todayDefinition() = AttendanceDefinition(
        publicId = "def-1",
        title = "Sunday Service",
        dayOfWeek = todayName(),
        windowStart = "00:00:00",
        windowEnd = "23:59:59",
    )

    private fun newViewModel() =
        AttendanceViewModel(fakeRepo, fakePrefs, fakeLocationProvider, fakeLocationPrefs, fakeMembers)

    @Test
    fun initial_state_has_no_definition_and_is_not_checked_in() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(emptyList())

        val viewModel = newViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.definition)
        assertFalse(state.isCheckedIn)
    }

    @Test
    fun checkIn_success_sets_isCheckedIn_true() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.Success(
            AttendanceCheckIn(definitionPublicId = "def-1", definitionTitle = "Sunday Service", attendanceDate = todayIso()),
        )

        val viewModel = newViewModel()
        advanceUntilIdle()

        // Sanity: definition should be loaded for today
        assertNotNull(viewModel.uiState.value.definition)

        viewModel.checkIn()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isCheckedIn)
        assertNull(viewModel.uiState.value.checkInError)
    }

    @Test
    fun checkIn_forbidden_shows_not_allowed_hint_and_stays_for_active_member() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.NotAllowed
        fakeMembers.status = MemberStatus.ACTIVE

        val viewModel = newViewModel()
        advanceUntilIdle()
        viewModel.checkIn()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isCheckedIn)
        assertFalse(state.isCheckingIn)
        assertTrue(state.checkInNotAllowed)
        assertFalse(state.navigateToPending)
        assertEquals(1, fakeMembers.profileCalls)
    }

    @Test
    fun checkIn_forbidden_for_pending_member_navigates_to_pending() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.NotAllowed
        fakeMembers.status = MemberStatus.PENDING

        val viewModel = newViewModel()
        advanceUntilIdle()
        viewModel.checkIn()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.navigateToPending)
        viewModel.onPendingNavigationHandled()
        assertFalse(viewModel.uiState.value.navigateToPending)
    }

    @Test
    fun checkIn_failure_shows_error_message() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.Failed

        val viewModel = newViewModel()
        advanceUntilIdle()

        viewModel.checkIn()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isCheckedIn)
        val checkInError = state.checkInError
        assertNotNull(checkInError)
        assertEquals(com.hanmaum.dn.mobile.core.i18n.UiMessage.CHECK_IN_FAILED, checkInError)
    }

    @Test
    fun checkIn_success_persists_to_preferences() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.Success(
            AttendanceCheckIn(definitionPublicId = "def-1", definitionTitle = "Sunday Service", attendanceDate = todayIso()),
        )

        val viewModel = newViewModel()
        advanceUntilIdle()
        viewModel.checkIn()
        advanceUntilIdle()

        // The successful check-in must be persisted so a relaunch restores the checked-in state.
        assertTrue(fakePrefs.isCheckedIn("def-1", todayIso()))
    }

    @Test
    fun load_restoresCheckedInFromPreferencesWhenServerHistoryIsUnavailable() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.historyResult = Result.failure(IllegalStateException("offline"))
        // Simulate a prior session: the check-in for today's definition is already persisted.
        fakePrefs.markCheckedIn("def-1", todayIso())

        val viewModel = newViewModel()
        advanceUntilIdle()

        // Without ever pressing the button, the screen must show the already-checked-in state.
        assertTrue(viewModel.uiState.value.isCheckedIn)
    }

    @Test
    fun successfulServerRefreshClearsAStaleLocalCheckIn() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.historyResult = Result.success(
            AttendanceHistory(todayIso(), todayIso(), emptyList()),
        )
        fakePrefs.markCheckedIn("def-1", todayIso())

        val viewModel = newViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isCheckedIn)
        assertFalse(fakePrefs.isCheckedIn("def-1", todayIso()))
    }

    @Test
    fun load_does_not_restore_checkedIn_for_a_different_day() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        // A check-in from a previous date must not carry over to today.
        fakePrefs.markCheckedIn("def-1", "2000-01-01")

        val viewModel = newViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isCheckedIn)
    }

    @Test
    fun checkInFromAttendance_updatesExistingHomeState() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.Success(
            AttendanceCheckIn("def-1", "Sunday Service", todayIso()),
        )
        val homeViewModel = newViewModel()
        val attendanceViewModel = newViewModel()
        advanceUntilIdle()

        attendanceViewModel.checkIn()
        advanceUntilIdle()

        assertTrue(attendanceViewModel.uiState.value.isCheckedIn)
        assertTrue(homeViewModel.uiState.value.isCheckedIn)
    }

    @Test
    fun checkInFromHome_updatesExistingAttendanceState() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.Success(
            AttendanceCheckIn("def-1", "Sunday Service", todayIso()),
        )
        val homeViewModel = newViewModel()
        val attendanceViewModel = newViewModel()
        advanceUntilIdle()

        homeViewModel.checkIn()
        advanceUntilIdle()

        assertTrue(homeViewModel.uiState.value.isCheckedIn)
        assertTrue(attendanceViewModel.uiState.value.isCheckedIn)
    }

    @Test
    fun doubleTap_startsOnlyOneCheckInRequest() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.Success(
            AttendanceCheckIn("def-1", "Sunday Service", todayIso()),
        )
        val viewModel = newViewModel()
        advanceUntilIdle()

        viewModel.checkIn()
        viewModel.checkIn()
        advanceUntilIdle()

        assertEquals(1, fakeRepo.checkInCallCount)
    }

    @Test
    fun alreadyCheckedInResponse_synchronizesInsteadOfShowingError() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.AlreadyCheckedIn
        val viewModel = newViewModel()
        advanceUntilIdle()

        viewModel.checkIn()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isCheckedIn)
        assertTrue(fakePrefs.isCheckedIn("def-1", todayIso()))
        assertNull(viewModel.uiState.value.checkInError)
    }

    @Test
    fun serverHistory_restoresAndSharesTodaysCheckIn() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.historyResult = Result.success(
            AttendanceHistory(
                from = todayIso(),
                to = todayIso(),
                entries = listOf(
                    AttendanceEntry("def-1", "Sunday Service", todayIso(), checkedIn = true),
                ),
            ),
        )
        val homeViewModel = newViewModel()
        val attendanceViewModel = newViewModel()
        advanceUntilIdle()

        assertTrue(homeViewModel.uiState.value.isCheckedIn)
        assertTrue(attendanceViewModel.uiState.value.isCheckedIn)
        assertTrue(fakePrefs.isCheckedIn("def-1", todayIso()))
    }

    @Test
    fun successfulCheckIn_refreshesSummaryAndRecentAttendance() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.Success(
            AttendanceCheckIn("def-1", "Sunday Service", todayIso()),
        )
        val refreshedSummary = AttendanceSummary(
            monthAttended = 1,
            monthTotal = 1,
            yearAttended = 8,
            yearToDateTotal = 10,
            rate = 0.8,
        )
        val refreshedEntry = AttendanceEntry(
            "def-1",
            "Sunday Service",
            todayIso(),
            checkedIn = true,
            checkedInAt = "2026-09-07T09:00:00Z",
        )
        fakeRepo.onCheckIn = {
            fakeRepo.summaryResult = Result.success(refreshedSummary)
            fakeRepo.historyResult = Result.success(
                AttendanceHistory(todayIso(), todayIso(), listOf(refreshedEntry)),
            )
        }
        val viewModel = newViewModel()
        advanceUntilIdle()
        val summaryCallsBefore = fakeRepo.summaryCallCount
        val historyCallsBefore = fakeRepo.historyCallCount

        viewModel.checkIn()
        advanceUntilIdle()

        assertTrue(fakeRepo.summaryCallCount > summaryCallsBefore)
        assertTrue(fakeRepo.historyCallCount > historyCallsBefore)
        assertEquals(refreshedSummary, viewModel.uiState.value.summary)
        assertEquals(listOf(refreshedEntry), viewModel.uiState.value.history)
    }

    @Test
    fun laterResume_refreshesStatusFromServerWithoutDuplicatingInitialLoad() = runTest(testDispatcher) {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        val viewModel = newViewModel()
        advanceUntilIdle()
        val historyCallsAfterInit = fakeRepo.historyCallCount

        viewModel.onResume()
        advanceUntilIdle()
        assertEquals(historyCallsAfterInit, fakeRepo.historyCallCount)

        fakeRepo.historyResult = Result.success(
            AttendanceHistory(
                from = todayIso(),
                to = todayIso(),
                entries = listOf(
                    AttendanceEntry("def-1", "Sunday Service", todayIso(), checkedIn = true),
                ),
            ),
        )
        viewModel.onResume()
        advanceUntilIdle()

        assertTrue(fakeRepo.historyCallCount > historyCallsAfterInit)
        assertTrue(viewModel.uiState.value.isCheckedIn)
    }

    // ── summary and history (#110) ────────────────────────────────────────

    @Test
    fun loadFillsTheSummaryTiles() = runTest {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.summaryResult = Result.success(
            AttendanceSummary(monthAttended = 3, monthTotal = 4, yearAttended = 30, yearToDateTotal = 36, rate = 0.8333),
        )
        val vm = newViewModel()
        advanceUntilIdle()

        val s = assertNotNull(vm.uiState.value.summary)
        assertEquals(3, s.monthAttended)
        assertEquals(30, s.yearAttended)
        assertEquals(83, s.ratePercent)
    }

    @Test
    fun loadFillsTheHistoryNewestFirst() = runTest {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.historyResult = Result.success(
            AttendanceHistory(
                from = "2026-06-06", to = "2026-09-04",
                entries = listOf(
                    AttendanceEntry("d1", "주일예배", "2026-09-03", checkedIn = false),
                    AttendanceEntry("d1", "주일예배", "2026-08-31", checkedIn = true),
                ),
            ),
        )
        val vm = newViewModel()
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.history.size)
        assertEquals("2026-09-03", vm.uiState.value.history.first().date)
        assertTrue(vm.uiState.value.historyLoaded)
    }

    @Test
    fun anEmptyHistoryIsStillMarkedLoaded() = runTest {
        // The screen may only say "nothing recorded" once the call came back.
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.historyResult = Result.success(AttendanceHistory("2026-06-06", "2026-09-04", emptyList()))
        val vm = newViewModel()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.history.isEmpty())
        assertTrue(vm.uiState.value.historyLoaded)
    }

    @Test
    fun aFailedHistoryIsNotMarkedLoaded() = runTest {
        // Otherwise a network failure would read as "you never attended".
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.historyResult = Result.failure(IllegalStateException("offline"))
        val vm = newViewModel()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.history.isEmpty())
        assertFalse(vm.uiState.value.historyLoaded)
    }

    @Test
    fun aFailedSummaryLeavesTheSliderUsable() = runTest {
        // The counters are decoration next to the check-in itself; losing them
        // must not cost the user the ability to check in.
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.summaryResult = Result.failure(IllegalStateException("boom"))
        val vm = newViewModel()
        advanceUntilIdle()

        assertNull(vm.uiState.value.summary)
        assertNotNull(vm.uiState.value.definition)
        assertTrue(vm.uiState.value.isInWindow)
    }

    // ── location sent with the check-in (#146) ───────────────────────────

    private val churchFix = DeviceLocation(latitude = 49.4521, longitude = 11.0767, accuracyMeters = 12.5)

    private fun TestScope.checkInOnce(): AttendanceViewModel {
        fakeRepo.definitionsResult = Result.success(listOf(todayDefinition()))
        fakeRepo.checkInResult = AttendanceCheckInResult.Success(
            AttendanceCheckIn("def-1", "Sunday Service", todayIso()),
        )
        val vm = newViewModel()
        advanceUntilIdle()
        vm.checkIn()
        advanceUntilIdle()
        return vm
    }

    @Test
    fun checkInSendsTheFixWhenSharingIsOn() = runTest(testDispatcher) {
        fakeLocationProvider.result = LocationResult.Success(churchFix)

        val vm = checkInOnce()

        assertEquals(churchFix, fakeRepo.lastCheckInLocation)
        assertTrue(vm.uiState.value.isCheckedIn)
    }

    @Test
    fun firstCheckInWaitsForTheLocationAnswerAndThenSendsOnce() = runTest(testDispatcher) {
        fakeLocationProvider.canAsk = true
        fakeLocationProvider.result = LocationResult.Success(churchFix)

        val vm = checkInOnce()
        assertTrue(vm.uiState.value.requestingLocation)
        assertTrue(vm.uiState.value.isCheckingIn)
        assertEquals(0, fakeRepo.checkInCallCount)

        vm.onLocationAnswered()
        vm.onLocationAnswered()
        advanceUntilIdle()

        assertEquals(1, fakeRepo.checkInCallCount)
        assertEquals(churchFix, fakeRepo.lastCheckInLocation)
        assertFalse(vm.uiState.value.requestingLocation)
        assertTrue(vm.uiState.value.isCheckedIn)
    }

    @Test
    fun refusingTheLocationStillChecksIn() = runTest(testDispatcher) {
        fakeLocationProvider.canAsk = true

        val vm = checkInOnce()
        vm.onLocationAnswered()
        advanceUntilIdle()

        assertNull(fakeRepo.lastCheckInLocation)
        assertTrue(vm.uiState.value.isCheckedIn)
    }

    @Test
    fun checkInDoesNotAskWhenSharingIsOff() = runTest(testDispatcher) {
        fakeLocationPrefs.setSharingEnabled(false)
        fakeLocationProvider.canAsk = true

        val vm = checkInOnce()

        assertFalse(vm.uiState.value.requestingLocation)
        assertTrue(vm.uiState.value.isCheckedIn)
    }

    @Test
    fun checkInNeverAsksForAFixWhenSharingIsOff() = runTest(testDispatcher) {
        fakeLocationPrefs.setSharingEnabled(false)
        fakeLocationProvider.result = LocationResult.Success(churchFix)

        val vm = checkInOnce()

        assertEquals(0, fakeLocationProvider.callCount)
        assertNull(fakeRepo.lastCheckInLocation)
        assertTrue(vm.uiState.value.isCheckedIn)
    }

    @Test
    fun checkInWithoutPermissionStillSucceedsWithoutLocation() = runTest(testDispatcher) {
        fakeLocationProvider.result = LocationResult.PermissionDenied

        val vm = checkInOnce()

        assertEquals(1, fakeRepo.checkInCallCount)
        assertNull(fakeRepo.lastCheckInLocation)
        assertTrue(vm.uiState.value.isCheckedIn)
        assertNull(vm.uiState.value.checkInError)
    }

    @Test
    fun checkInAfterAProviderTimeoutStillSucceedsWithoutLocation() = runTest(testDispatcher) {
        fakeLocationProvider.result = LocationResult.Timeout

        val vm = checkInOnce()

        assertNull(fakeRepo.lastCheckInLocation)
        assertTrue(vm.uiState.value.isCheckedIn)
        assertNull(vm.uiState.value.checkInError)
    }

    @Test
    fun aHangingProviderCannotBlockTheCheckIn() = runTest(testDispatcher) {
        // The platform providers time out themselves, but the check-in must not
        // depend on every implementation getting that right.
        fakeLocationProvider.hangs = true

        val vm = checkInOnce()

        assertEquals(1, fakeRepo.checkInCallCount)
        assertNull(fakeRepo.lastCheckInLocation)
        assertTrue(vm.uiState.value.isCheckedIn)
    }
}

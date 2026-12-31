package com.hanmaum.dn.mobile.features.announcement.presentation

import com.hanmaum.dn.mobile.core.domain.model.MemberStatus
import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.push.PushManager
import com.hanmaum.dn.mobile.features.announcement.domain.model.Announcement
import com.hanmaum.dn.mobile.features.announcement.domain.model.AnnouncementLookup
import com.hanmaum.dn.mobile.features.announcement.domain.repository.AnnouncementRepository
import com.hanmaum.dn.mobile.features.member.data.model.MemberResponse
import com.hanmaum.dn.mobile.features.member.domain.model.PreparedProfileImage
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository
import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationPage
import com.hanmaum.dn.mobile.features.notification.domain.model.UnreadStatus
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository
import com.hanmaum.dn.mobile.features.verse.domain.model.DailyVerse
import com.hanmaum.dn.mobile.features.verse.domain.model.DailyVerseState
import com.hanmaum.dn.mobile.core.domain.repository.RememberedWeeklyVerse
import com.hanmaum.dn.mobile.core.domain.repository.VersePreferences
import com.hanmaum.dn.mobile.features.verse.FakeVersePreferences
import com.hanmaum.dn.mobile.features.verse.domain.model.WeeklyVerse
import com.hanmaum.dn.mobile.features.verse.domain.repository.VerseRepository
import com.hanmaum.dn.mobile.features.verse.FakeVerseRecordRepository
import com.hanmaum.dn.mobile.features.verse.domain.model.VerseRecordKind
import com.hanmaum.dn.mobile.features.verse.domain.model.VerseRecords
import com.hanmaum.dn.mobile.features.verse.records
import com.hanmaum.dn.mobile.features.verse.streak
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import com.hanmaum.dn.mobile.features.calendar.domain.model.CalendarEvent
import com.hanmaum.dn.mobile.features.calendar.domain.repository.CalendarRepository
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeAnnouncementRepository(var feed: List<Announcement> = emptyList()) : AnnouncementRepository {
    override suspend fun getAnnouncements(): List<Announcement> = feed
    override suspend fun getAnnouncementById(id: String): AnnouncementLookup = AnnouncementLookup.NotFound
}

private class FakeNotificationRepository(
    private val unseen: Int = 0,
    private val failCount: Boolean = false,
) : NotificationRepository {
    var unread: Flow<UnreadStatus> = emptyFlow()
    val registeredTokens = mutableListOf<Pair<String, String>>()

    override suspend fun getNotifications(page: Int) =
        Result.success(NotificationPage(emptyList(), hasNext = false))
    override fun observeUnreadStatus() = unread
    override suspend fun getUnseenCount() =
        if (failCount) Result.failure(RuntimeException("boom")) else Result.success(unseen)
    override suspend fun markAllSeen(): Result<Unit> = Result.success(Unit)
    override suspend fun markRead(publicId: String): Result<Unit> = Result.success(Unit)
    override suspend fun markAllRead(): Result<Unit> = Result.success(Unit)
    override suspend fun delete(publicId: String): Result<Unit> = Result.success(Unit)
    override suspend fun deleteAll(): Result<Unit> = Result.success(Unit)
    override suspend fun getPushEnabled() = Result.success(true)
    override suspend fun setPushEnabled(enabled: Boolean) = Result.success(Unit)
    override suspend fun registerDeviceToken(token: String, platform: String): Result<Unit> {
        registeredTokens += token to platform
        return Result.success(Unit)
    }
    override suspend fun deleteDeviceToken(token: String): Result<Unit> = Result.success(Unit)
}

private class FakeMemberRepository : MemberRepository {
    var profile: MemberResponse? = null
    override suspend fun getMyProfile(): Result<MemberResponse> =
        profile?.let { Result.success(it) } ?: Result.failure(IllegalStateException("offline"))

    override suspend fun updateMyProfile(
        phoneNumber: String?,
        birthDate: String?,
        street: String?,
        houseNumber: String?,
        zipCode: String?,
        city: String?,
        identityStatus: String?,
        workOrSchool: String?,
    ): Result<MemberResponse> = Result.failure(UnsupportedOperationException("not needed for these tests"))
    override suspend fun uploadProfileImage(
        image: PreparedProfileImage,
        onProgress: (sent: Long, total: Long?) -> Unit,
    ): Result<MemberResponse> = getMyProfile()
    override suspend fun deleteProfileImage(): Result<MemberResponse> = getMyProfile()
}

private class FakeVerseRepository(
    private val result: Result<DailyVerse?> = Result.success(null),
    private val weekly: Result<WeeklyVerse?> = Result.success(null),
) : VerseRepository {
    override suspend fun getTodayVerse(): Result<DailyVerse?> = result
    override suspend fun getWeeklyVerse(): Result<WeeklyVerse?> = weekly
}

private class FakePushManager(private val token: String?) : PushManager {
    val badges = mutableListOf<Int>()
    override val platform: String = "ANDROID"
    override suspend fun currentToken(): String? = token
    override suspend fun isPermissionGranted(): Boolean = token != null
    override suspend fun openNotificationSettings() = Unit
    override fun syncAppIconBadge(unseenCount: Int) { badges += unseenCount }
}

class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    /**
     * Named defaults rather than five positional fakes: every new collaborator on
     * HomeViewModel used to break all of these calls at once.
     */
    private fun vm(
        announcements: AnnouncementRepository = FakeAnnouncementRepository(),
        notifications: FakeNotificationRepository = FakeNotificationRepository(),
        member: MemberRepository = FakeMemberRepository(),
        verses: VerseRepository = FakeVerseRepository(),
        verseRecords: FakeVerseRecordRepository = FakeVerseRecordRepository(),
        versePreferences: VersePreferences = FakeVersePreferences(),
        push: PushManager = FakePushManager(token = null),
    ) = HomeViewModel(announcements, notifications, member, verses, verseRecords, versePreferences, push,
        object : CalendarRepository {
            override suspend fun getEvents(year: Int, month: Int) = Result.success(emptyList<CalendarEvent>())
            override suspend fun getYearEvents(year: Int) = Result.success(emptyList<CalendarEvent>())
        },
    )

    @Test
    fun onlyPinnedCardsShowAndRefreshUsesTheLatestContact() = runTest(dispatcher) {
        val pinned = Announcement("1", "Notice", "", "2026-01-01", null, true, "NOTICE", contact = " Team ")
        val regular = pinned.copy(id = "2", isPinned = false)
        val repo = FakeAnnouncementRepository()
        val home = vm(announcements = repo)
        fun refresh(item: Announcement): List<Announcement> {
            repo.feed = listOf(regular, item)
            home.loadAnnouncements()
            advanceUntilIdle()
            return home.uiState.value.banners
        }
        assertEquals("문의 Team", refresh(pinned).single().homeContact(KoStrings))
        assertEquals("문의 Office", refresh(pinned.copy(contact = "Office")).single().homeContact(KoStrings))
        for (empty in listOf(null, "", "   ")) {
            assertEquals(null, refresh(pinned.copy(contact = empty)).single().homeContact(KoStrings))
        }
        assertEquals(emptyList(), refresh(pinned.copy(isPinned = false)))
        val list = AnnouncementListViewModel(repo)
        advanceUntilIdle()
        assertEquals(setOf("1", "2"), list.uiState.value.list.map { it.id }.toSet())
    }

    @Test
    fun greetingJoinsOnlySeparateKoreanNameFields() = runTest(dispatcher) {
        val repo = FakeMemberRepository()
        val home = vm(member = repo)
        fun checkName(family: String, given: String, expected: String) {
            repo.profile = MemberResponse("member", given, family, status = MemberStatus.ACTIVE)
            home.loadMember()
            advanceUntilIdle()
            assertEquals(expected, home.uiState.value.memberName)
        }

        checkName("김", "서진", "김서진")
        checkName(" 남궁 ", " 민 수 ", "남궁민 수")
        checkName("김", "Alex", "김 Alex")
        checkName("van der Meer", "Anna Maria", "van der Meer Anna Maria")
        checkName("", "김 민수", "김 민수")
        checkName("김 민수", "", "김 민수")
    }

    @Test
    fun avatarFollowsVersionRemovalFailureAndAccountSwitch() = runTest(dispatcher) {
        val repo = FakeMemberRepository()
        val home = vm(member = repo)
        fun reload(id: String, version: Long, url: String? = "photo") {
            repo.profile = MemberResponse(id, "A", "B", status = MemberStatus.ACTIVE,
                profileImageVersion = version, profileImageUrl = url)
            home.loadMember()
        }
        reload("a", 1); advanceUntilIdle()
        assertEquals("profile:a:1", home.uiState.value.avatar?.cacheKey)
        reload("a", 2); advanceUntilIdle()
        assertEquals("profile:a:2", home.uiState.value.avatar?.cacheKey)
        reload("a", 3, null); advanceUntilIdle()
        assertEquals(null, home.uiState.value.avatar)
        reload("b", 1); advanceUntilIdle()
        assertEquals("profile:b:1", home.uiState.value.avatar?.cacheKey)
        repo.profile = null
        home.loadMember(); advanceUntilIdle()
        assertEquals(null, home.uiState.value.avatar)
    }

    @Test
    fun `release notes never affect the home bell dot or its label`() {
        for (s in listOf(EnStrings, KoStrings)) {
            for (hasReleaseNotes in listOf(false, true)) {
                val status = UnreadStatus(hasUnreadReleaseNotes = hasReleaseNotes)
                assertEquals(false, status.showBellDot)
                assertEquals(s.notifications, status.bellLabel(s))
                val withOther = status.copy(hasUnreadOtherNotifications = true)
                assertEquals(true, withOther.showBellDot)
                assertEquals(s.unreadNotifications, withOther.bellLabel(s))
            }
        }
    }

    @Test
    fun `resume reloads without a push and late replies cannot cross accounts`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val home = vm(notifications = repo, push = FakePushManager(token = null))
        val late = CompletableDeferred<Unit>()
        repo.unread = flow {
            emit(UnreadStatus(true, false))
            withContext(NonCancellable) { late.await() }
            emit(UnreadStatus(true, true))
        }
        home.loadMember()
        advanceUntilIdle()
        assertEquals(UnreadStatus(true, false), home.uiState.value.unreadStatus)
        home.clearMember()
        assertEquals(UnreadStatus(), home.uiState.value.unreadStatus)
        repo.unread = flowOf(UnreadStatus(false, true))
        home.loadMember()
        advanceUntilIdle()
        late.complete(Unit)
        advanceUntilIdle()
        assertEquals(UnreadStatus(false, true), home.uiState.value.unreadStatus)
    }

    @Test
    fun `unseen count alone cannot turn the bell red`() = runTest(dispatcher) {
        val vm = vm(notifications = FakeNotificationRepository(unseen = 5))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertEquals(UnreadStatus(), vm.uiState.value.unreadStatus)
    }

    @Test
    fun `the app icon follows the unseen count`() = runTest(dispatcher) {
        val push = FakePushManager(token = null)
        val notifications = FakeNotificationRepository(unseen = 0)
        val vm = vm(notifications = notifications, push = push)
        vm.loadUnseenCount(); advanceUntilIdle()
        assertEquals(listOf(0), push.badges)
    }

    @Test
    fun `unseen count failure keeps zero`() = runTest(dispatcher) {
        val push = FakePushManager(token = null)
        val vm = vm(notifications = FakeNotificationRepository(failCount = true), push = push)
        vm.loadAnnouncements(); advanceUntilIdle()
        assertEquals(UnreadStatus(), vm.uiState.value.unreadStatus)
        assertEquals(emptyList(), push.badges)
    }

    @Test
    fun `registers device token on load when available`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = vm(notifications = repo, push = FakePushManager(token = "tok1"))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertEquals(listOf("tok1" to "ANDROID"), repo.registeredTokens)
    }

    @Test
    fun `null token skips registration`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = vm(notifications = repo, push = FakePushManager(token = null))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertTrue(repo.registeredTokens.isEmpty())
    }

    @Test
    fun `token registers only once per process`() = runTest(dispatcher) {
        val repo = FakeNotificationRepository()
        val vm = vm(notifications = repo, push = FakePushManager(token = "tok1"))
        vm.loadAnnouncements(); advanceUntilIdle()
        vm.loadAnnouncements(); advanceUntilIdle()
        assertEquals(1, repo.registeredTokens.size)
    }

    @Test
    fun `daily verse lands in ui state`() = runTest(dispatcher) {
        val verse = DailyVerse(
            state = DailyVerseState.PASSAGE,
            referenceKo = "신명기 3:1-11",
            referenceEn = "Deuteronomy 3:1-11",
            translation = "개역개정",
            sourceUrl = "https://bible.asher.design/quiettime.php?qt_date=2026-09-08",
        )
        val vm = vm(verses = FakeVerseRepository(Result.success(verse)))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertEquals(verse, vm.uiState.value.dailyVerse)
        assertEquals(verse.sourceUrl, vm.uiState.value.dailyVerse?.readingUrl)
    }

    @Test
    fun `quiet time opens the Bible homepage when the passage link is missing or blank`() {
        val daily = DailyVerse(DailyVerseState.PASSAGE, "신명기 3:1-11", "", "", null)
        assertEquals("https://bible.asher.design/index.php", daily.readingUrl)
        assertEquals(daily.readingUrl, daily.copy(sourceUrl = "  ").readingUrl)
    }

    @Test
    fun `a day without a passage leaves the card hidden`() = runTest(dispatcher) {
        val vm = vm(verses = FakeVerseRepository(Result.success(null)))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertNull(vm.uiState.value.dailyVerse)
    }

    @Test
    fun `a failing verse call leaves home without an error`() = runTest(dispatcher) {
        val vm = vm(verses = FakeVerseRepository(Result.failure(RuntimeException("boom"))))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertNull(vm.uiState.value.dailyVerse)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `weekly verse lands in ui state`() = runTest(dispatcher) {
        val verse = WeeklyVerse(
            reference = "시편 23:1",
            text = "여호와는 나의 목자시니 내게 부족함이 없으리로다",
            translation = "개역개정",
        )
        val vm = vm(verses = FakeVerseRepository(weekly = Result.success(verse)))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertEquals(verse, vm.uiState.value.weeklyVerse)
    }

    @Test
    fun `no weekly verse published is not an error`() = runTest(dispatcher) {
        // The card stays on screen either way — what tells the two apart is whether
        // an error came with it, because they are worded differently.
        val vm = vm(verses = FakeVerseRepository(weekly = Result.success(null)))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertNull(vm.uiState.value.weeklyVerse)
        assertNull(vm.uiState.value.weeklyVerseError)
        assertTrue(vm.uiState.value.weeklyVerseLoaded)
    }

    @Test
    fun `a failing weekly call is reported rather than swallowed`() = runTest(dispatcher) {
        val vm = vm(verses = FakeVerseRepository(weekly = Result.failure(RuntimeException("boom"))))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertEquals("boom", vm.uiState.value.weeklyVerseError)
        assertTrue(vm.uiState.value.weeklyVerseLoaded)
    }

    @Test
    fun `the remembered verse is offered while the server has none`() = runTest(dispatcher) {
        val kept = RememberedWeeklyVerse("신명기 1:33", LocalDate(2026, 8, 30), LocalDate(2026, 9, 5))
        val vm = vm(
            verses = FakeVerseRepository(weekly = Result.failure(RuntimeException("boom"))),
            versePreferences = FakeVersePreferences(kept),
        )
        vm.loadAnnouncements(); advanceUntilIdle()
        assertEquals(kept, vm.uiState.value.rememberedWeeklyVerse)
    }

    @Test
    fun `a fresh install has nothing remembered`() = runTest(dispatcher) {
        val vm = vm(verses = FakeVerseRepository(weekly = Result.success(null)))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertNull(vm.uiState.value.rememberedWeeklyVerse)
    }

    @Test
    fun `a failing weekly call still lets the daily passage through`() = runTest(dispatcher) {
        // The two calls are independent on purpose: one card going missing must not
        // take the other with it.
        val daily = DailyVerse(DailyVerseState.PASSAGE, "신명기 3:1-11", "Deuteronomy 3:1-11", "개역개정", null)
        val vm = vm(verses = FakeVerseRepository( result = Result.success(daily), weekly = Result.failure(RuntimeException("boom")), ))
        vm.loadAnnouncements(); advanceUntilIdle()
        assertEquals(daily, vm.uiState.value.dailyVerse)
        assertNull(vm.uiState.value.weeklyVerse)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `both streaks land in ui state`() = runTest(dispatcher) {
        val vm = vm(verseRecords = FakeVerseRecordRepository())
        vm.loadAnnouncements(); advanceUntilIdle()

        assertEquals(VerseRecordKind.QUIET_TIME, vm.uiState.value.verseRecords?.quietTime?.kind)
        assertEquals(VerseRecordKind.RECITATION, vm.uiState.value.verseRecords?.recitation?.kind)
    }

    @Test
    fun `marking fills the pill before the request returns`() = runTest(dispatcher) {
        // The optimistic update is the point: marking cannot be undone, so the
        // member has to see the tap land rather than wait for a round trip.
        val repo = FakeVerseRecordRepository(
            Result.success(records(recitation = streak(VerseRecordKind.RECITATION, totalDays = 41))),
        )
        val vm = vm(verseRecords = repo)
        vm.loadAnnouncements(); advanceUntilIdle()

        vm.markVerseRecord(VerseRecordKind.RECITATION)

        // No advanceUntilIdle yet — this is the state the member sees immediately.
        assertTrue(vm.uiState.value.verseRecords!!.recitation.todayMarked)
        assertEquals(42, vm.uiState.value.verseRecords!!.recitation.totalDays)

        advanceUntilIdle()
        assertEquals(listOf(VerseRecordKind.RECITATION), repo.marked)
    }

    @Test
    fun `a failed mark puts the streak back and says so`() = runTest(dispatcher) {
        val repo = FakeVerseRecordRepository(
            Result.success(records(recitation = streak(VerseRecordKind.RECITATION, totalDays = 7))),
            markFails = true,
        )
        val vm = vm(verseRecords = repo)
        vm.loadAnnouncements(); advanceUntilIdle()

        vm.markVerseRecord(VerseRecordKind.RECITATION); advanceUntilIdle()

        assertFalse(vm.uiState.value.verseRecords!!.recitation.todayMarked)
        assertEquals(7, vm.uiState.value.verseRecords!!.recitation.totalDays)
        assertNotNull(vm.uiState.value.verseRecordError)
    }

    @Test
    fun `a day already marked is not marked twice`() = runTest(dispatcher) {
        val repo = FakeVerseRecordRepository(
            Result.success(records(recitation = streak(VerseRecordKind.RECITATION, todayMarked = true))),
        )
        val vm = vm(verseRecords = repo)
        vm.loadAnnouncements(); advanceUntilIdle()

        vm.markVerseRecord(VerseRecordKind.RECITATION); advanceUntilIdle()

        assertTrue(repo.marked.isEmpty())
    }

    @Test
    fun `a day that cannot be marked is not marked`() = runTest(dispatcher) {
        // Sundays for 오늘의 말씀, and any day before a weekly verse is chosen.
        val repo = FakeVerseRecordRepository(
            Result.success(records(quietTime = streak(VerseRecordKind.QUIET_TIME, todayMarkable = false))),
        )
        val vm = vm(verseRecords = repo)
        vm.loadAnnouncements(); advanceUntilIdle()

        vm.markVerseRecord(VerseRecordKind.QUIET_TIME); advanceUntilIdle()

        assertTrue(repo.marked.isEmpty())
    }

    @Test
    fun `a failing records call leaves the verses alone`() = runTest(dispatcher) {
        val daily = DailyVerse(DailyVerseState.PASSAGE, "신명기 3:1-11", "Deuteronomy 3:1-11", "개역개정", null)
        val vm = vm(
            verses = FakeVerseRepository(result = Result.success(daily)),
            verseRecords = FakeVerseRecordRepository(Result.failure(RuntimeException("boom"))),
        )
        vm.loadAnnouncements(); advanceUntilIdle()

        assertEquals(daily, vm.uiState.value.dailyVerse)
        assertNull(vm.uiState.value.verseRecords)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `a failing records call records why instead of swallowing it`() = runTest(dispatcher) {
        // "nothing recorded yet" and "we could not ask" used to render identically
        // as no bar at all, which made a real failure invisible on the device and
        // undiagnosable from the outside.
        val vm = vm(
            verseRecords = FakeVerseRecordRepository(
                Result.failure(RuntimeException("verses/records failed with 404")),
            ),
        )
        vm.loadAnnouncements(); advanceUntilIdle()

        assertNull(vm.uiState.value.verseRecords)
        assertEquals("verses/records failed with 404", vm.uiState.value.verseRecordsError)
    }

    @Test
    fun `a later success clears the earlier reason`() = runTest(dispatcher) {
        val vm = vm(verseRecords = FakeVerseRecordRepository())
        vm.loadAnnouncements(); advanceUntilIdle()

        assertNotNull(vm.uiState.value.verseRecords)
        assertNull(vm.uiState.value.verseRecordsError)
    }
}

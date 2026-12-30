package com.hanmaum.dn.mobile.features.announcement.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanmaum.dn.mobile.core.domain.repository.RememberedWeeklyVerse
import com.hanmaum.dn.mobile.core.domain.repository.VersePreferences
import com.hanmaum.dn.mobile.core.push.PushEventBus
import com.hanmaum.dn.mobile.core.push.PushManager
import com.hanmaum.dn.mobile.features.announcement.domain.model.Announcement
import com.hanmaum.dn.mobile.features.announcement.domain.repository.AnnouncementRepository
import com.hanmaum.dn.mobile.features.calendar.domain.model.CalendarEvent
import com.hanmaum.dn.mobile.features.calendar.domain.repository.CalendarRepository
import com.hanmaum.dn.mobile.features.member.domain.model.ProfileAvatar
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository
import com.hanmaum.dn.mobile.features.notification.domain.model.UnreadStatus
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository
import com.hanmaum.dn.mobile.features.verse.domain.model.DailyVerse
import com.hanmaum.dn.mobile.features.verse.domain.model.VerseRecordKind
import com.hanmaum.dn.mobile.features.verse.domain.model.VerseRecords
import com.hanmaum.dn.mobile.features.verse.domain.model.WeeklyVerse
import com.hanmaum.dn.mobile.features.verse.domain.model.withMark
import com.hanmaum.dn.mobile.features.verse.domain.repository.VerseRecordRepository
import com.hanmaum.dn.mobile.features.verse.domain.repository.VerseRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class HomeUiState(
    val isLoading: Boolean = false,
    val banners: List<Announcement> = emptyList(),
    val serviceEvents: List<CalendarEvent> = emptyList(),
    val feedLoaded: Boolean = false,
    val error: String? = null,
    val unreadStatus: UnreadStatus = UnreadStatus(),
    val avatar: ProfileAvatar? = null,
    /** Greeting name in the header; null until the profile call returns. */
    val memberName: String? = null,
    /**
     * Today's passage, or null when there is none to show — no plan entry for
     * the day (Sundays) or the call failed. Both hide the card; the passage is
     * a nice-to-have and must never turn Home into an error screen.
     */
    val dailyVerse: DailyVerse? = null,
    /**
     * The memory verse the server last gave us, or null when it had none and
     * when the call failed.
     *
     * Unlike [dailyVerse] this does not hide the card. 주간 암송 구절 stays on
     * screen in every case — with the verse, or with a reason and whatever the
     * device still remembers ([rememberedWeeklyVerse]).
     */
    val weeklyVerse: WeeklyVerse? = null,
    /**
     * Why the weekly verse is missing, or null.
     *
     * Separates "nothing published" (loaded, no verse, no error) from "could not
     * ask" (loaded, no verse, error) — the card words the two differently.
     */
    val weeklyVerseError: String? = null,
    /** False until the weekly call has answered, so the card does not flash "nothing published". */
    val weeklyVerseLoaded: Boolean = false,
    /**
     * Reference and week of the last verse this device saw, from local storage.
     *
     * The card's fallback when the server has nothing: on a fresh install it is
     * null and the card carries only its message.
     */
    val rememberedWeeklyVerse: RememberedWeeklyVerse? = null,
    /** Both streaks, or null while unloaded or the call failed — the bars stay hidden. */
    val verseRecords: VerseRecords? = null,
    /** Set when a mark could not be saved, so the card can say so once. */
    val verseRecordError: String? = null,
    /**
     * Why the streaks could not be read, or null.
     *
     * Kept apart from [verseRecords] being null because the two mean different
     * things and used to look identical: "nothing recorded yet" and "we could
     * not ask" both rendered as no bar at all. That made a real failure
     * invisible to the member and undiagnosable from the outside.
     */
    val verseRecordsError: String? = null,
)

private fun homeGreetingName(lastName: String, firstName: String): String {
    val family = lastName.trim()
    val given = firstName.trim()
    if (family.isEmpty()) return given
    if (given.isEmpty()) return family

    fun String.isHangulName() = all { it in '가'..'힣' || it in '\u1100'..'\u11FF' || it.isWhitespace() }
    return if (family.isHangulName() && given.isHangulName()) family + given else "$family $given"
}

internal val DailyVerse.readingUrl: String
    get() = sourceUrl?.takeIf { it.isNotBlank() } ?: "https://bible.asher.design/index.php"

class HomeViewModel(
    private val repository: AnnouncementRepository,
    private val notificationRepository: NotificationRepository,
    private val memberRepository: MemberRepository,
    private val verseRepository: VerseRepository,
    private val verseRecordRepository: VerseRecordRepository,
    private val versePreferences: VersePreferences,
    private val pushManager: PushManager,
    private val calendar: CalendarRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState = _uiState.asStateFlow()

    private var calendarLoad: Job? = null

    fun loadServiceEvents(date: LocalDate) {
        calendarLoad?.cancel()
        calendarLoad = viewModelScope.launch {
            val events = calendar.getEvents(date.year, date.month.ordinal + 1).getOrNull().orEmpty()
            if (isActive) _uiState.update { it.copy(serviceEvents = events) }
        }
    }

    private var tokenRegistered = false

    init {
        viewModelScope.launch {
            PushEventBus.tokenRefreshes.collect { token ->
                notificationRepository.registerDeviceToken(token, pushManager.platform)
            }
        }
    }

    private fun registerTokenIfNeeded() {
        if (tokenRegistered) return
        viewModelScope.launch {
            pushManager.currentToken()?.let { token ->
                notificationRepository.registerDeviceToken(token, pushManager.platform)
                    .onSuccess { tokenRegistered = true }
            }
        }
    }

    private var iconLoad: Job? = null
    private var unreadLoad: Job? = null

    fun loadUnseenCount() {
        iconLoad?.cancel()
        iconLoad = viewModelScope.launch {
            notificationRepository.getUnseenCount()
                .onSuccess { count ->
                    if (!isActive) return@launch
                    // The icon keeps the number of the last push until the app lowers it.
                    pushManager.syncAppIconBadge(count)
                }
            // onFailure: keep the previous count; the badge is best-effort.
        }
    }

    private var memberLoad: Job? = null

    fun clearMember() {
        memberLoad?.cancel()
        unreadLoad?.cancel()
        _uiState.update { it.copy(memberName = null, avatar = null, unreadStatus = UnreadStatus()) }
    }

    fun loadMember() {
        clearMember()
        unreadLoad = viewModelScope.launch {
            notificationRepository.observeUnreadStatus().collect { status ->
                if (isActive) _uiState.update { it.copy(unreadStatus = status) }
            }
        }
        memberLoad = viewModelScope.launch {
            val member = memberRepository.getMyProfile().getOrNull() ?: return@launch
            if (!currentCoroutineContext().isActive) return@launch
            val avatar = member.profileImageUrl?.let {
                ProfileAvatar(member.publicId, member.profileImageVersion, it)
            }
            _uiState.update { it.copy(memberName = homeGreetingName(member.lastName, member.firstName), avatar = avatar) }
        }
    }

    /**
     * Reads both verse cards.
     *
     * Two calls rather than one, launched together — they are independent, and
     * a missing weekly verse must not keep the daily passage off the screen.
     *
     * The daily passage still fails silently: it hides its card, exactly as it
     * does when the plan has no entry. The weekly verse does not — its card
     * stays on screen and says which of the two things happened, so a failure
     * is visible to the member instead of looking like an empty week.
     */
    private fun loadVerses() {
        _uiState.update { it.copy(rememberedWeeklyVerse = versePreferences.rememberedWeekly()) }

        viewModelScope.launch {
            val result = verseRepository.getTodayVerse()
            _uiState.update {
                it.copy(dailyVerse = result.getOrNull())
            }
        }
        viewModelScope.launch {
            verseRepository.getWeeklyVerse().fold(
                onSuccess = { verse ->
                    _uiState.update {
                        it.copy(
                            weeklyVerse = verse,
                            weeklyVerseError = null,
                            weeklyVerseLoaded = true,
                            // A fresh verse is a fresh memory — re-read rather than
                            // leave the previous one standing next to it.
                            rememberedWeeklyVerse = versePreferences.rememberedWeekly(),
                        )
                    }
                },
                onFailure = { cause ->
                    _uiState.update {
                        it.copy(
                            weeklyVerse = null,
                            weeklyVerseError = cause.message ?: cause::class.simpleName ?: "unknown",
                            weeklyVerseLoaded = true,
                        )
                    }
                },
            )
        }
    }

    private fun loadVerseRecords() {
        viewModelScope.launch {
            verseRecordRepository.getRecords().fold(
                onSuccess = { records ->
                    _uiState.update { it.copy(verseRecords = records, verseRecordsError = null) }
                },
                onFailure = { cause ->
                    // The verse itself still shows — a missing streak must not take
                    // the card with it — but the failure is now on the screen
                    // instead of being swallowed.
                    _uiState.update {
                        it.copy(
                            verseRecords = null,
                            verseRecordsError = cause.message ?: cause::class.simpleName ?: "unknown",
                        )
                    }
                },
            )
        }
    }

    /**
     * Marks today for one of the two practices.
     *
     * Fills the pill before the request returns, because marking cannot be
     * undone and the member has to see the tap land. If the call fails the old
     * streak goes back and the card says so — silently reverting would look
     * like the tap never registered.
     */
    fun markVerseRecord(kind: VerseRecordKind) {
        val before = _uiState.value.verseRecords ?: return
        val streak = before.of(kind)
        if (!streak.todayMarkable || streak.todayMarked) return

        val today = kotlin.time.Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
        _uiState.update {
            it.copy(
                verseRecords = before.replacing(kind, streak.withMark(today)),
                verseRecordError = null,
            )
        }

        viewModelScope.launch {
            verseRecordRepository.mark(kind).fold(
                onSuccess = { fresh ->
                    _uiState.update { it.copy(verseRecords = it.verseRecords?.replacing(kind, fresh)) }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(verseRecords = it.verseRecords?.replacing(kind, streak), verseRecordError = "Record save failed")
                    }
                },
            )
        }
    }

    /** Clears the mark error once the card has shown it. */
    fun consumeVerseRecordError() {
        _uiState.update { it.copy(verseRecordError = null) }
    }

    private var feedLoad: Job? = null

    fun loadAnnouncements() {
        registerTokenIfNeeded()
        loadUnseenCount()
        loadVerses()
        loadVerseRecords()
        feedLoad?.cancel()
        feedLoad = viewModelScope.launch {
            val hadData = _uiState.value.feedLoaded
            try {
                _uiState.update { it.copy(isLoading = !hadData, error = null) }

                val fetchedList = repository.getAnnouncements()
                if (!isActive) return@launch

                val banners = fetchedList.filter { it.isPinned }.sortedByDescending { it.id }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        banners = banners,
                        feedLoaded = true,
                    )
                }
            } catch (e: Exception) {
                if (!isActive) return@launch
                _uiState.update { it.copy(isLoading = false, error = if (hadData) null else e.message) }
            }
        }
    }
}

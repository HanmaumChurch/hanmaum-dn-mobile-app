package com.hanmaum.dn.mobile.features.announcement.presentation

import com.hanmaum.dn.mobile.features.attendance.presentation.components.CheckInLocationRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hanmaum.dn.mobile.core.i18n.AppStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.i18n.message
import com.hanmaum.dn.mobile.core.presentation.components.DnBackground
import com.hanmaum.dn.mobile.core.presentation.components.DnDock
import com.hanmaum.dn.mobile.core.presentation.components.DnGlassIconButton
import com.hanmaum.dn.mobile.core.presentation.components.dnPressable
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.AppSize
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.DnPillShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.HomeLayout
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.attendance.presentation.AttendanceUiState
import com.hanmaum.dn.mobile.features.attendance.presentation.AttendanceViewModel
import com.hanmaum.dn.mobile.features.attendance.presentation.churchTimeZone
import com.hanmaum.dn.mobile.features.attendance.presentation.components.SlideToCheckIn
import com.hanmaum.dn.mobile.features.bulletin.presentation.BulletinViewModel
import com.hanmaum.dn.mobile.features.member.domain.model.ProfileAvatar
import com.hanmaum.dn.mobile.features.notification.domain.model.UnreadStatus
import com.hanmaum.dn.mobile.features.profile.presentation.ProfileAvatarImage
import com.hanmaum.dn.mobile.features.verse.domain.model.DailyVerseState
import com.hanmaum.dn.mobile.features.verse.domain.model.VerseRecordKind
import com.hanmaum.dn.mobile.features.verse.presentation.components.StreakBar
import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.home_horizon_dark
import hanmaumdnapp.composeapp.generated.resources.home_horizon_light
import kotlinx.coroutines.delay
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onAnnouncementClick: (String) -> Unit,
    onViewAllClick: () -> Unit,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onBulletinClick: (LocalDate) -> Unit,
    onLocationGranted: () -> Unit,
) {
    val viewModel: HomeViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bulletinViewModel: BulletinViewModel = koinViewModel()
    val bulletin by bulletinViewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(bulletinViewModel) {
        bulletinViewModel.refreshIfStale()
        onPauseOrDispose { }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.loadAnnouncements()
        viewModel.loadMember()
        onPauseOrDispose { viewModel.clearMember() }
    }

    val attendanceViewModel: AttendanceViewModel = koinViewModel()
    val attendance by attendanceViewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(attendanceViewModel) {
        attendanceViewModel.onResume()
        onPauseOrDispose { }
    }

    CheckInLocationRequest(attendance.requestingLocation, attendanceViewModel, onLocationGranted)

    var now by remember { mutableStateOf(localNow()) }
    val today = now.date
    LaunchedEffect(attendanceViewModel) {
        while (true) {
            delay(30_000)
            attendanceViewModel.updateServiceWindow()
            val previous = now.date
            now = localNow()
            if (previous != now.date) {
                viewModel.loadAnnouncements()
                bulletinViewModel.refreshIfStale()
            }
        }
    }
    val scheduled = attendance.displayService(today)
    LaunchedEffect(scheduled?.date) { scheduled?.let { viewModel.loadServiceEvents(it.date) } }
    val strings = LocalStrings.current
    val edition = bulletin.content?.bulletin
    val active = attendance.isInWindow || attendance.isCheckedIn || attendance.isCheckingIn
    val service = remember(scheduled, state.serviceEvents, edition, now, strings, active) {
        scheduled?.details(state.serviceEvents, edition, now, strings, active) ?: edition?.takeIf {
            it.serviceDate >= today && it.serviceDate.dayOfWeek == DayOfWeek.SUNDAY
        }?.let {
            HomeService(it.serviceName.orEmpty(), it.serviceDate, it.serviceStartTime, strings.homeMainHall, false, it.serviceDate)
        }
    }
    HomeContent(
        state, attendance, service, today, attendanceViewModel::checkIn, viewModel::markVerseRecord,
        onAnnouncementClick, onViewAllClick, onProfileClick, onNotificationsClick, onBulletinClick,
    )
}

@Composable
internal fun HomeContent(
    state: HomeUiState,
    attendance: AttendanceUiState,
    service: HomeService?,
    today: LocalDate,
    onCheckIn: () -> Unit,
    onMark: (VerseRecordKind) -> Unit,
    onAnnouncementClick: (String) -> Unit,
    onViewAllClick: () -> Unit,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onBulletinClick: (LocalDate) -> Unit,
) {
    var showSchedule by remember { mutableStateOf(false) }
    val c = DnTheme.colors
    if (showSchedule) ServiceTimes(attendance) { showSchedule = false }
    // Home has a profile and date header over the service artwork instead of a back bar.
    DnBackground {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val bottom = DnDock.contentInset(extra = HomeLayout.gap)
            val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val available = maxHeight - top - bottom
            val compact = available < HomeLayout.compactContentHeight
            val tight = available < HomeLayout.shortContentHeight
            Column(Modifier.fillMaxSize().padding(bottom = bottom)) {
                Box {
                    Image(
                        painterResource(if (c.isDark) Res.drawable.home_horizon_dark else Res.drawable.home_horizon_light),
                        null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds,
                    )
                    Column(Modifier.statusBarsPadding().padding(top = if (tight) AppSpacing.xs else AppSpacing.md)) {
                        HomeHeader(today, state.avatar, state.memberName, onProfileClick, onNotificationsClick, state.unreadStatus)
                        ServicePanel(service, today, attendance, onCheckIn,
                            onBulletinClick, { showSchedule = true }, tight)
                        if (!tight) Spacer(Modifier.height(if (compact) AppSpacing.sm else AppSpacing.xl))
                        Column(Modifier.padding(horizontal = HomeLayout.inset)) {
                            PinnedNewsHeading(onViewAllClick)
                            if (!tight) Spacer(Modifier.height(AppSpacing.sm))
                        }
                    }
                }
                // Reserve the checks before measuring the flexible announcement area.
                Column(Modifier.weight(1f, fill = false).padding(horizontal = HomeLayout.inset)) {
                    PinnedNews(state.banners, onAnnouncementClick, compact)
                }
                Box(Modifier.padding(horizontal = HomeLayout.inset)) {
                    Readings(state, today, onMark, compact)
                }
            }
        }
    }
}

private fun localNow() = kotlin.time.Clock.System.now().toLocalDateTime(churchTimeZone)

@Composable
private fun ServicePanel(
    service: HomeService?,
    today: LocalDate,
    attendance: AttendanceUiState,
    onCheckIn: () -> Unit,
    onBulletin: (LocalDate) -> Unit,
    onSchedule: () -> Unit,
    tight: Boolean,
) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val active = attendance.isInWindow || attendance.isCheckedIn || attendance.isCheckingIn
    Column(
        Modifier.fillMaxWidth().padding(
            start = HomeLayout.inset, end = HomeLayout.inset,
            top = if (tight) AppSpacing.sm else AppSpacing.xl + AppSpacing.lg,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(service?.title?.ifBlank { strings.nextService } ?: strings.nothingScheduled,
            style = DnTheme.typography.display, color = c.textPrimary, textAlign = TextAlign.Center)
        Row(Modifier.heightIn(min = AppSize.touchTarget), verticalAlignment = Alignment.CenterVertically) {
            if (service != null) {
                val day = when {
                    today != service.date -> strings.nurtureMonthDay(service.date.month.ordinal + 1, service.date.day)
                    !active -> strings.notificationsToday
                    else -> null
                }
                val time = service.time?.let(strings::serviceTime)
                val label = listOfNotNull(day, strings.attendanceCheckIn.takeIf { service.checkInTimeOnly }, time)
                    .joinToString(" ")
                val details = listOfNotNull(label.takeIf { it.isNotBlank() }, service.location)
                Text(details.joinToString("   ·   "),
                    Modifier.weight(1f, fill = false), style = DnTheme.typography.headline,
                    color = c.textPrimary, textAlign = TextAlign.Center)
            }
            service?.bulletinDate?.let { date ->
                // Include the link's touch padding in the spacing after the separator.
                Text("·", Modifier.padding(start = HomeLayout.gap, end = HomeLayout.gap - AppSpacing.sm),
                    style = DnTheme.typography.headline, color = c.textPrimary)
                Row(
                    Modifier.dnPressable(shape = DnPillShape) { onBulletin(date) }
                        .heightIn(min = AppSize.touchTarget)
                        .padding(horizontal = AppSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HomeLayout.smallGap),
                ) {
                    Icon(DnIcons.Book, null, Modifier.size(HomeLayout.bulletinIcon), tint = c.textPrimary)
                    Text(strings.homeBulletin, style = DnTheme.typography.headline, color = c.textPrimary)
                    Icon(DnIcons.ChevronRight, null, Modifier.size(HomeLayout.bulletinIcon), tint = c.textPrimary)
                }
            }
        }
        Spacer(Modifier.height(if (tight) AppSpacing.xs else AppSpacing.md))
        if (active) {
            SlideToCheckIn(
                label = if (attendance.isCheckedIn) strings.attendanceCheckedIn else strings.attendanceSlideToCheckIn,
                enabled = attendance.isInWindow && !attendance.isCheckedIn,
                checkedIn = attendance.isCheckedIn,
                isBusy = attendance.isCheckingIn,
                onCheckIn = onCheckIn,
                highlightAvailable = true,
            )
            val error = if (attendance.checkInNotAllowed) strings.attendanceCheckInNotAllowed
                else attendance.checkInError?.let(strings::message)
            error?.let { Text(it, color = c.red, style = DnTheme.typography.caption) }
        } else {
            Row(
                Modifier.fillMaxWidth().heightIn(min = HomeLayout.serviceAction)
                    .dnPressable(shape = HomeLayout.card, onClick = onSchedule)
                    .background(c.surface, HomeLayout.card).padding(horizontal = HomeLayout.inset),
                horizontalArrangement = Arrangement.spacedBy(HomeLayout.gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DnIcons.Clock, null, Modifier.size(HomeLayout.badge), tint = c.blue)
                Text(strings.nextService, Modifier.weight(1f), style = DnTheme.typography.bodyStrong, color = c.textPrimary)
                Text(strings.homeSchedule, style = DnTheme.typography.caption, color = c.textSecondary)
                Icon(DnIcons.ChevronRight, null, Modifier.size(HomeLayout.icon), tint = c.textSecondary)
            }
        }
    }
}

private fun AppStrings.serviceTime(time: LocalTime): String {
    val clock = "${(time.hour + 11) % 12 + 1}:${time.minute.toString().padStart(2, '0')}"
    return serveTimeOfDay(time.hour >= 12, clock)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceTimes(state: AttendanceUiState, onDismiss: () -> Unit) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val schedule = remember(state.definitions) {
        state.definitions.mapNotNull { definition ->
            DayOfWeek.entries.find { it.name == definition.dayOfWeek }?.let { it to definition }
        }.sortedWith(compareBy({ it.first.ordinal }, { it.second.windowStart }))
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surface, contentColor = c.textPrimary) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
            Text(strings.homeSchedule, style = DnTheme.typography.title)
            if (schedule.isEmpty()) Text(strings.nothingScheduled, style = DnTheme.typography.body)
            schedule.forEach { (day, definition) ->
                val weekday = strings.fullWeekdays[(day.ordinal + 1) % 7]
                val times = definition.worshipTimes()
                Column {
                    Text("$weekday · ${definition.title}", style = DnTheme.typography.headline)
                    val label = if (times.isEmpty()) {
                        "${strings.attendanceCheckIn} ${definition.windowStart.take(5)}"
                    } else times.mapIndexed { i, time ->
                        val prefix = if (times.size > 1) "${strings.servicePart(i + 1)} " else ""
                        prefix + strings.serviceTime(time)
                    }.joinToString(" · ")
                    Text(label, style = DnTheme.typography.body, color = c.textSecondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Readings(
    state: HomeUiState,
    today: LocalDate,
    onMark: (VerseRecordKind) -> Unit,
    compact: Boolean,
) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val uri = LocalUriHandler.current
    val weekly = state.weeklyVerse
    val remembered = state.rememberedWeeklyVerse
    if (state.dailyVerse == null && !state.weeklyVerseLoaded && remembered == null) return
    Column(
        Modifier.fillMaxWidth().background(c.surface, HomeLayout.card)
            .padding(
                start = AppSpacing.md,
                top = if (compact) AppSpacing.xs else AppSpacing.md,
                end = AppSpacing.md,
                bottom = AppSpacing.md,
            ),
    ) {
        state.dailyVerse?.let { daily ->
            val sunday = daily.state == DailyVerseState.SUNDAY_SERVICE
            val reference = when {
                sunday -> strings.verseSundayServiceTitle
                strings == KoStrings -> daily.referenceKo.ifBlank { daily.referenceEn }
                else -> daily.referenceEn.ifBlank { daily.referenceKo }
            }
            ReadingTitle(DnIcons.Book, strings.verseTodayTitle, reference) {
                uri.openUri(daily.readingUrl)
            }
            if (sunday) Text(strings.verseSundayServiceHint, style = DnTheme.typography.caption, color = c.textSecondary)
            state.verseRecords?.quietTime?.let { StreakBar(it, today, { onMark(it.kind) }) }
        }
        if (state.weeklyVerseLoaded || remembered != null) {
            var expanded by remember(weekly) { mutableStateOf(false) }
            if (state.dailyVerse != null) Spacer(Modifier.height(if (compact) AppSpacing.sm else AppSpacing.md))
            ReadingTitle(DnIcons.Sparkle, strings.verseWeeklyTitle, weekly?.reference.orEmpty(),
                if (weekly != null) ({ expanded = !expanded }) else null)
            if (weekly != null) {
                if (expanded) {
                    ModalBottomSheet(onDismissRequest = { expanded = false }, containerColor = c.surface) {
                        Column(
                            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(AppSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            Text(weekly.reference, style = DnTheme.typography.title, color = c.textPrimary)
                            Text(weekly.text, style = DnTheme.typography.body, color = c.textPrimary)
                            weekRangeLabel(weekly.weekStart, weekly.weekEnd)?.let {
                                Text(it, style = DnTheme.typography.caption, color = c.textSecondary)
                            }
                        }
                    }
                }
                if (weekly.weekEnd?.let { it < today } == true) {
                    weekRangeLabel(weekly.weekStart, weekly.weekEnd)?.let {
                        Text(it, style = DnTheme.typography.caption, color = c.textSecondary)
                    }
                }
            } else {
                if (state.weeklyVerseLoaded) Text(
                    if (state.weeklyVerseError != null) strings.verseWeeklyUnavailable else strings.verseWeeklyEmpty,
                    style = DnTheme.typography.caption, color = c.textSecondary,
                )
                remembered?.let {
                    Text(listOfNotNull(strings.verseWeeklyRemembered(it.reference), weekRangeLabel(it.weekStart, it.weekEnd))
                        .joinToString(" · "), style = DnTheme.typography.caption, color = c.textSecondary)
                }
            }
            state.verseRecords?.recitation?.let { StreakBar(it, today, { onMark(it.kind) }) }
        }
        (state.verseRecordError ?: state.verseRecordsError)?.let {
            Text(strings.verseRecordsUnavailable(it), style = DnTheme.typography.caption, color = c.textSecondary)
        }
    }
}

@Composable
private fun ReadingTitle(icon: ImageVector, title: String, reference: String, onClick: (() -> Unit)?) {
    val c = DnTheme.colors
    val action = if (onClick != null) Modifier.dnPressable(onClick = onClick) else Modifier
    Row(Modifier.fillMaxWidth().then(action).heightIn(min = AppSize.touchTarget),
        horizontalArrangement = Arrangement.spacedBy(HomeLayout.gap), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(HomeLayout.icon), tint = c.amber)
        Text(title, style = DnTheme.typography.bodyStrong, color = c.textPrimary)
        Text(reference, Modifier.weight(1f), style = DnTheme.typography.caption, color = c.textSecondary)
        if (onClick != null) Icon(DnIcons.ArrowUpRight, null, Modifier.size(HomeLayout.icon), tint = c.textSecondary)
    }
}

internal val UnreadStatus.showBellDot: Boolean get() = hasUnreadOtherNotifications

internal fun UnreadStatus.bellLabel(strings: AppStrings): String =
    if (showBellDot) strings.unreadNotifications else strings.notifications

@Composable
private fun HomeHeader(
    today: LocalDate,
    avatar: ProfileAvatar?,
    memberName: String?,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    unread: UnreadStatus,
) {
    val strings = LocalStrings.current
    val c = DnTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = HomeLayout.inset, vertical = HomeLayout.smallGap),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HomeLayout.gap),
    ) {
        // the avatar is how you reach the profile now that it left the dock
        key(avatar?.cacheKey) {
            ProfileAvatarImage(
                avatar = avatar,
                loader = koinInject(),
                size = AppSize.touchTarget,
                description = strings.navProfile,
                onLoadFailed = { _, _ -> },
                modifier = Modifier.clip(DnPillShape).clickable(onClick = onProfileClick),
            )
        }

        Column(Modifier.weight(1f)) {
            val day = strings.fullWeekdays[(today.dayOfWeek.ordinal + 1) % 7]
            Text("${strings.nurtureMonthDay(today.month.ordinal + 1, today.day)} $day", style = DnTheme.typography.caption, color = c.textSecondary)
            Text(
                text = memberName ?: "…",
                style = DnTheme.typography.headline,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box {
            DnGlassIconButton(DnIcons.Bell, unread.bellLabel(strings), onNotificationsClick)
            if (unread.showBellDot) {
                Box(
                    Modifier.align(Alignment.TopEnd)
                        .size(HomeLayout.notificationDot)
                        .border(HomeLayout.badgeStroke, c.canvas, DnPillShape)
                        .background(c.red, DnPillShape),
                )
            }
        }
    }
}

@Composable
private fun weekRangeLabel(start: LocalDate?, end: LocalDate?): String? {
    if (start == null || end == null) return null
    return LocalStrings.current.verseWeekRange(
        startMonth = start.month.ordinal + 1,
        startDay = start.day,
        endMonth = end.month.ordinal + 1,
        endDay = end.day,
    )
}

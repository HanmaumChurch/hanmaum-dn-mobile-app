package com.hanmaum.dn.mobile.features.attendance.presentation

import com.hanmaum.dn.mobile.features.attendance.presentation.components.CheckInLocationRequest
import com.hanmaum.dn.mobile.core.i18n.AppStrings
import com.hanmaum.dn.mobile.core.i18n.message
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.presentation.components.DnBackground
import com.hanmaum.dn.mobile.core.presentation.components.DnGlows
import com.hanmaum.dn.mobile.core.presentation.components.DnTopBar
import com.hanmaum.dn.mobile.core.presentation.components.pageBottomInset
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnCardShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.DnTileShape
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.attendance.presentation.components.SlideToCheckIn
import com.hanmaum.dn.mobile.features.events.presentation.EventRsvpViewModel
import com.hanmaum.dn.mobile.features.events.presentation.RsvpEntryState
import org.koin.compose.viewmodel.koinViewModel

/**
 * 출석 체크.
 *
 * Check-in, counters and recent attendance are all backed by the attendance
 * endpoints and the shared [AttendanceViewModel] state.
 */
@Composable
fun AttendanceScreen(
    onBackClick: () -> Unit,
    onRsvpClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onNavigateToPending: () -> Unit,
    onLocationGranted: () -> Unit,
    viewModel: AttendanceViewModel = koinViewModel(),
    rsvpViewModel: EventRsvpViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val rsvpState by rsvpViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { rsvpViewModel.refresh() }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    CheckInLocationRequest(state.requestingLocation, viewModel, onLocationGranted)
    LaunchedEffect(state.navigateToPending) {
        if (state.navigateToPending) {
            viewModel.onPendingNavigationHandled()
            onNavigateToPending()
        }
    }
    val c = DnTheme.colors
    val strings = LocalStrings.current

    DnBackground(glows = DnGlows.action()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            DnTopBar(title = strings.navAttendance, onBack = onBackClick)

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(Modifier.height(20.dp))

                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(DnCardShape)
                        .background(c.surface, DnCardShape)
                        .border(1.dp, c.strokeSubtle, DnCardShape)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(c.limeDim),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(DnIcons.UserCheck, null, tint = c.limeInk, modifier = Modifier.size(34.dp))
                    }

                    Text(
                        state.definition?.title ?: strings.attendanceNoService,
                        style = DnTheme.typography.titleLg,
                        color = c.textPrimary,
                    )

                    state.definition?.let { def ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(DnIcons.Clock, null, tint = c.textTertiary, modifier = Modifier.size(14.dp))
                            Text(
                                strings.attendanceWindow.replace("{start}", def.windowStart.take(5)).replace("{end}", def.windowEnd.take(5)),
                                style = DnTheme.typography.caption,
                                color = c.textTertiary,
                            )
                        }
                    }

                    if (state.definition != null) {
                        SlideToCheckIn(
                            label = if (state.isCheckedIn) strings.attendanceCheckedIn else strings.attendanceSlideToCheckIn,
                            disabledLabel = strings.attendanceNotInWindow,
                            enabled = state.isInWindow && !state.isCheckedIn,
                            checkedIn = state.isCheckedIn,
                            isBusy = state.isCheckingIn,
                            onCheckIn = viewModel::checkIn,
                        )
                    }

                    val checkInError =
                        if (state.checkInNotAllowed) strings.attendanceCheckInNotAllowed else state.checkInError?.let(strings::message)
                    checkInError?.let {
                        Text(it, style = DnTheme.typography.caption, color = c.red)
                    }
                }

                Spacer(Modifier.height(20.dp))

                // The way to 행사 참석. Always present: a finished task must not
                // take the route to its own area with it (#163). Only the
                // contents change — open work, or a done state that is still a
                // link and still says so.
                run {
                    val entry = RsvpEntryState.of(rsvpState.pendingCount)
                    val open = entry is RsvpEntryState.Open
                    // Glyph as well as colour: the done state must not rely on
                    // green alone to be understood.
                    val glyph = if (open) DnIcons.Ticket else DnIcons.Check
                    val accent = if (open) c.amber else c.limeInk
                    val accentDim = if (open) c.amberDim else c.limeDim
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(DnTileShape)
                            .background(c.surface, DnTileShape)
                            .border(1.dp, accent.copy(alpha = 0.45f), DnTileShape)
                            .clickable(onClick = onRsvpClick)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(36.dp).clip(RoundedCornerShape(13.dp)).background(accentDim),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(glyph, null, tint = accent, modifier = Modifier.size(19.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                if (open) {
                                    strings.rsvpPendingCount
                                        .replace("{n}", (entry as RsvpEntryState.Open).count.toString())
                                } else {
                                    strings.rsvpAllAnswered
                                },
                                style = DnTheme.typography.captionStrong,
                                color = c.textPrimary,
                            )
                            Text(
                                if (open) strings.rsvpPendingHint else strings.rsvpAllAnsweredHint,
                                style = DnTheme.typography.caption,
                                color = c.textTertiary,
                            )
                        }
                        // The chevron is what keeps the done state reading as a
                        // way onward rather than as a disabled status badge.
                        Icon(DnIcons.ChevronRight, null, tint = c.textTertiary, modifier = Modifier.size(20.dp))
                    }

                    Spacer(Modifier.height(20.dp))
                }

                // The dash is not decoration: it means the summary has not
                // arrived. A zero would claim the member attended nothing.
                val summary = state.summary
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(
                        Triple(strings.sectionThisMonth, c.limeInk, summary?.let { "${it.monthAttended}" }),
                        Triple(strings.attendanceYear, c.blue, summary?.let { "${it.yearAttended}" }),
                        Triple(strings.attendanceRate, c.amber, summary?.let { "${it.ratePercent}%" }),
                    ).forEach { (label, accent, value) ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(DnTileShape)
                                .background(c.surface, DnTileShape)
                                .border(1.dp, c.strokeSubtle, DnTileShape)
                                .padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(value ?: "–", style = DnTheme.typography.stat, color = accent)
                            Text(label, style = DnTheme.typography.label, color = c.textTertiary)
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.attendanceRecent, style = DnTheme.typography.headline, color = c.textPrimary)
                    // Always offered, including on an empty record: the full
                    // view is where a member goes to look, not only to scroll.
                    Text(
                        strings.attendanceViewAll,
                        style = DnTheme.typography.captionStrong,
                        color = c.limeInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onHistoryClick)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))

                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(DnTileShape)
                        .background(c.surface, DnTileShape)
                        .border(1.dp, c.strokeSubtle, DnTileShape)
                        .padding(vertical = 6.dp),
                ) {
                    if (state.history.isEmpty()) {
                        // Only claim "nothing recorded" once the call actually
                        // came back — an empty list and a failed request must
                        // not look the same.
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(DnIcons.Clock, null, tint = c.textTertiary, modifier = Modifier.size(22.dp))
                            Text(
                                if (state.historyLoaded) strings.attendanceNoRecords else "…",
                                style = DnTheme.typography.captionStrong,
                                color = c.textSecondary,
                            )
                        }
                    } else {
                        // Five newest. The repository already sorts by date
                        // descending, so this is a preview of the top, not an
                        // arbitrary slice of an unsorted response.
                        state.history.take(RECENT_LIMIT).forEach { entry ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (entry.checkedIn) DnIcons.Check else DnIcons.X,
                                    contentDescription = null,
                                    tint = if (entry.checkedIn) c.lime else c.textTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        entry.definitionTitle,
                                        style = DnTheme.typography.captionStrong,
                                        color = c.textPrimary,
                                    )
                                    Text(
                                        formatEntryDate(entry.date, strings),
                                        style = DnTheme.typography.caption,
                                        color = c.textTertiary,
                                    )
                                }
                                Text(
                                    if (entry.checkedIn) strings.attendancePresent else strings.attendanceAbsent,
                                    style = DnTheme.typography.label,
                                    color = if (entry.checkedIn) c.lime else c.textTertiary,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(pageBottomInset()))
            }
        }
    }
}

/**
 * "2026-09-03" as "9월 3일". Falls back to the raw value rather than throwing:
 * a date the server sends in an unexpected shape should degrade to something
 * readable, not take the screen down.
 */
private fun formatEntryDate(iso: String, strings: AppStrings): String = try {
    val d = kotlinx.datetime.LocalDate.parse(iso)
    strings.rsvpDate(d, includeWeekday = false)
} catch (_: IllegalArgumentException) {
    iso
}

/** How many entries 최근 출석 previews before pointing at 출석 확인 (#164). */
private const val RECENT_LIMIT = 5

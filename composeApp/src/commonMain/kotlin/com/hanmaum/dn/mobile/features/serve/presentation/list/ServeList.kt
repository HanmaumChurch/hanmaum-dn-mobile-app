package com.hanmaum.dn.mobile.features.serve.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnStatusPill
import com.hanmaum.dn.mobile.core.presentation.components.dnPressable
import com.hanmaum.dn.mobile.core.presentation.components.pageBottomInset
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.PhotoCardLayout
import com.hanmaum.dn.mobile.core.presentation.theme.ServeCardLayout
import com.hanmaum.dn.mobile.core.presentation.theme.fullLine
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import com.hanmaum.dn.mobile.features.serve.presentation.ServeFormat
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureListSkeleton
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureMessageCard
import kotlinx.datetime.LocalDate

/**
 * The 단기 사역 list: loading, 403, error, empty, or the cards grouped by day.
 * No names of other members anywhere — the row carries the count only.
 */
@Composable
internal fun ServeList(
    state: ServeListUiState,
    listState: LazyListState,
    onRetry: () -> Unit,
    onOpportunityClick: (String) -> Unit,
) {
    val strings = LocalStrings.current
    val edge = Modifier.padding(horizontal = PhotoCardLayout.inset, vertical = PhotoCardLayout.listGap)

    when {
        state.isLoading -> NurtureListSkeleton(edge)
        state.isForbidden ->
            NurtureMessageCard(DnIcons.Lock, strings.serveNotAllowed, edge, body = strings.serveNotAllowedBody)
        state.hasError -> DnErrorState(
            onRetry = onRetry,
            title = strings.serveLoadFailed,
            body = strings.serveLoadFailedBody,
        )
        state.opportunities.isEmpty() ->
            NurtureMessageCard(DnIcons.Calendar, strings.serveEmpty, edge, body = strings.serveEmptyBody)
        else -> {
            val days = remember(state.opportunities) { ServeFormat.byDay(state.opportunities).entries.toList() }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = PhotoCardLayout.inset, top = PhotoCardLayout.listGap,
                    end = PhotoCardLayout.inset, bottom = pageBottomInset(),
                ),
            ) {
                days.forEachIndexed { index, (date, opportunities) ->
                    item(key = date.toString()) {
                        DayHeading(
                            date,
                            Modifier.padding(
                                top = if (index == 0) 0.dp else ServeCardLayout.dayGap - ServeCardLayout.cardGap,
                                bottom = ServeCardLayout.dayTitleGap,
                            ),
                        )
                    }
                    items(opportunities, key = { it.publicId }) { opportunity ->
                        Box(Modifier.padding(bottom = ServeCardLayout.cardGap)) {
                            ServeCard(opportunity, onClick = { onOpportunityClick(opportunity.publicId) })
                        }
                    }
                }
            }
        }
    }
}

/** 12월 12일 토요일 */
@Composable
private fun DayHeading(date: LocalDate, modifier: Modifier = Modifier) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    Row(
        modifier.semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(ServeCardLayout.weekdayGap),
    ) {
        Text(
            ServeFormat.day(strings, date), Modifier.alignByBaseline(),
            style = DnTheme.typography.titleLg.fullLine(), color = c.textPrimary,
        )
        Text(
            ServeFormat.weekday(strings, date), Modifier.alignByBaseline(),
            style = DnTheme.typography.bodyStrong.fullLine(), color = c.textSecondary,
        )
    }
}

/**
 * One opportunity: time, title, then place and count. The badge only says what the member must
 * know — signed up, or closed; an open row stays quiet.
 */
@Composable
private fun ServeCard(opportunity: ServeOpportunity, onClick: () -> Unit) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val full = opportunity.registrationCount >= opportunity.capacity && !opportunity.registered
    Column(
        Modifier
            .fillMaxWidth()
            .dnPressable(shape = ServeCardLayout.shape, onClick = onClick)
            .background(c.surface, ServeCardLayout.shape)
            .border(ServeCardLayout.stroke, c.strokeSubtle, ServeCardLayout.shape)
            .padding(
                start = ServeCardLayout.inset, top = ServeCardLayout.top,
                end = ServeCardLayout.inset, bottom = ServeCardLayout.bottom,
            ),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = ServeCardLayout.badgeRow),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                ServeFormat.time(strings, opportunity.startsAt),
                Modifier.padding(top = ServeCardLayout.timeTop),
                style = DnTheme.typography.captionStrong.fullLine(),
                color = c.blue,
            )
            when {
                opportunity.registered -> DnStatusPill(strings.serveRegisteredBadge, c.limeDim, c.limeInk)
                full -> DnStatusPill(strings.serveFull, c.surface2, c.textSecondary)
            }
        }
        Spacer(Modifier.height(ServeCardLayout.titleGap))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            Text(
                opportunity.title,
                Modifier.weight(1f),
                style = DnTheme.typography.headline.fullLine(),
                color = c.textPrimary,
            )
            Icon(DnIcons.ChevronRight, null, Modifier.offset(y = ServeCardLayout.chevronDrop).size(ServeCardLayout.chevron), tint = c.textSecondary)
        }
        Spacer(Modifier.height(ServeCardLayout.metaGap))
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
            ServeMeta(DnIcons.MapPin, opportunity.location, Modifier.weight(ServeCardLayout.PLACE_WEIGHT))
            ServeMeta(
                DnIcons.Users,
                strings.serveCardCount(opportunity.registrationCount, opportunity.capacity),
                Modifier.weight(ServeCardLayout.COUNT_WEIGHT),
            )
        }
    }
}

@Composable
private fun ServeMeta(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    val c = DnTheme.colors
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ServeCardLayout.iconGap),
    ) {
        Icon(icon, null, Modifier.offset(y = ServeCardLayout.iconDrop).size(ServeCardLayout.icon), tint = c.textSecondary)
        Text(text, style = DnTheme.typography.caption.fullLine(), color = c.textSecondary)
    }
}

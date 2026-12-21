package com.hanmaum.dn.mobile.features.serve.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnDock
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnCardShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnInnerShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import com.hanmaum.dn.mobile.features.serve.presentation.ServeFormat
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureBadge
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureListSkeleton
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureMessageCard

/**
 * The 단기 사역 list: loading, 403, error, empty, or the rows in the server's order.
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
    val edge = Modifier.padding(horizontal = 20.dp)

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
        else -> LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = DnDock.contentInset()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.opportunities, key = { it.publicId }) { opportunity: ServeOpportunity ->
                ServeRow(opportunity, onClick = { onOpportunityClick(opportunity.publicId) })
            }
        }
    }
}

/**
 * One opportunity: title, date in blue, place, then category and count. The badge only says what
 * the member must know — signed up, or closed; an open row stays quiet.
 */
@Composable
private fun ServeRow(opportunity: ServeOpportunity, onClick: () -> Unit) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val full = opportunity.registrationCount >= opportunity.capacity && !opportunity.registered
    Row(
        Modifier
            .fillMaxWidth()
            .clip(DnCardShape)
            .background(c.surface, DnCardShape)
            .border(1.dp, c.strokeSubtle, DnCardShape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(48.dp).clip(DnInnerShape).background(c.blueDim),
            contentAlignment = Alignment.Center,
        ) {
            Icon(DnIcons.Calendar, null, tint = c.blue, modifier = Modifier.size(22.dp))
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    opportunity.title,
                    style = DnTheme.typography.captionStrong,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f, fill = false),
                )
                when {
                    opportunity.registered -> NurtureBadge(strings.serveRegisteredBadge, c.limeDim, c.limeInk)
                    full -> NurtureBadge(strings.serveFull, c.surface3, c.textSecondary)
                }
            }
            Text(
                ServeFormat.startsAt(strings, opportunity.startsAt),
                style = DnTheme.typography.caption,
                color = c.blue,
            )
            ServeMeta(DnIcons.MapPin, opportunity.location)
            ServeMeta(
                DnIcons.Users,
                listOfNotNull(
                    ServeFormat.category(strings, opportunity.category),
                    strings.serveCount(opportunity.registrationCount, opportunity.capacity),
                ).joinToString(" · "),
            )
        }

        Icon(DnIcons.ChevronRight, null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ServeMeta(icon: ImageVector, text: String) {
    val c = DnTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, null, tint = c.textTertiary, modifier = Modifier.size(12.dp))
        Text(text, style = DnTheme.typography.label, color = c.textTertiary)
    }
}

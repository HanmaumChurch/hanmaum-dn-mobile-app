package com.hanmaum.dn.mobile.features.serve.presentation.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.features.ministry.presentation.list.ParticipationRow
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import com.hanmaum.dn.mobile.features.serve.presentation.ServeFormat
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureBadge
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureListSkeleton
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureMessageCard

/**
 * The 단기 사역 tab of 참여: loading, 403, error, empty, or the rows in the server's order.
 * No names of other members anywhere — the row carries the count only.
 */
@Composable
internal fun ServeList(
    state: ServeListUiState,
    listState: LazyListState,
    onRetry: () -> Unit,
    onOpportunityClick: (String) -> Unit,
) {
    val c = DnTheme.colors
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 60.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.opportunities, key = { it.publicId }) { opportunity: ServeOpportunity ->
                ParticipationRow(
                    icon = DnIcons.Users,
                    container = c.limeDim,
                    ink = c.limeInk,
                    name = opportunity.title,
                    description = listOfNotNull(
                        ServeFormat.category(strings, opportunity.category),
                        opportunity.location,
                    ).joinToString(" · "),
                    metaIcon = DnIcons.Calendar,
                    meta = ServeFormat.startsAt(strings, opportunity.startsAt),
                    badge = { ServeCountBadge(opportunity) },
                    onClick = { onOpportunityClick(opportunity.publicId) },
                    nameMaxLines = Int.MAX_VALUE,
                    descriptionMaxLines = Int.MAX_VALUE,
                )
            }
        }
    }
}

/** "8/12명"; red once every spot is taken, unless one of them is the member's own. */
@Composable
private fun ServeCountBadge(opportunity: ServeOpportunity) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val full = opportunity.registrationCount >= opportunity.capacity && !opportunity.registered
    NurtureBadge(
        label = strings.serveCount(opportunity.registrationCount, opportunity.capacity),
        container = if (full) c.redDim else c.limeDim,
        ink = if (full) c.red else c.limeInk,
    )
}

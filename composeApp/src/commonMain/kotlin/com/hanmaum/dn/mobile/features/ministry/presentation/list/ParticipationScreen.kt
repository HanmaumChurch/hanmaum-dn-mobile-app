package com.hanmaum.dn.mobile.features.ministry.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnDock
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnBackground
import com.hanmaum.dn.mobile.core.presentation.components.DnGlows
import com.hanmaum.dn.mobile.core.presentation.components.DnScrollEdge
import com.hanmaum.dn.mobile.core.presentation.components.DnTopBar
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnCardShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.serve.presentation.list.ServeList
import com.hanmaum.dn.mobile.features.serve.presentation.list.ServeListViewModel
import com.hanmaum.dn.mobile.features.training.domain.model.Training
import com.hanmaum.dn.mobile.features.training.presentation.TrainingFormat
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureListSkeleton
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureMessageCard
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureOpenBadge
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureUnavailableCard
import com.hanmaum.dn.mobile.features.training.presentation.list.TrainingListUiState
import com.hanmaum.dn.mobile.features.training.presentation.list.TrainingListViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun NurtureListScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm: TrainingListViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    ParticipationPage(s.nurtureTitle, s.participationNurtureHeadline, s.participationNurtureCaption, onBack) {
        NurtureList(state, rememberLazyListState(), vm::load, onOpen)
    }
}

@Composable
internal fun ServeListScreen(onBack: () -> Unit, onOpen: (String) -> Unit, onNavigateToPending: () -> Unit) {
    val vm: ServeListViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    LifecycleResumeEffect(vm) {
        vm.refresh()
        onPauseOrDispose { }
    }
    LaunchedEffect(state.navigateToPending) {
        if (state.navigateToPending) {
            vm.onPendingNavigationHandled()
            onNavigateToPending()
        }
    }
    ParticipationPage(s.serveTitle, s.participationServeHeadline, s.participationServeCaption, onBack) {
        ServeList(state, rememberLazyListState(), vm::refresh, onOpen)
    }
}

@Composable
private fun ParticipationPage(
    title: String,
    headline: String,
    caption: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val c = DnTheme.colors
    DnBackground(glows = DnGlows.action()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            DnTopBar(title = title, onBack = onBack)
            Spacer(Modifier.height(18.dp))
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(headline, style = DnTheme.typography.titleLg, color = c.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(caption, style = DnTheme.typography.caption, color = c.textSecondary)
            }
            Spacer(Modifier.height(18.dp))
            content()
        }
        DnScrollEdge()
    }
}

@Composable
private fun NurtureList(
    state: TrainingListUiState,
    listState: LazyListState,
    onRetry: () -> Unit,
    onNurtureClick: (String) -> Unit,
) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val edge = Modifier.padding(horizontal = 20.dp)

    when {
        state.isLoading -> NurtureListSkeleton(edge)
        state.isUnavailable -> NurtureUnavailableCard(edge)
        state.hasError -> DnErrorState(onRetry = onRetry)
        state.trainings.isEmpty() -> NurtureMessageCard(DnIcons.Book, strings.nurtureEmpty, edge)
        else -> LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = DnDock.contentInset()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.trainings, key = { it.publicId }) { training: Training ->
                ParticipationRow(
                    icon = DnIcons.Book,
                    container = c.blueDim,
                    ink = c.blue,
                    name = training.name,
                    description = training.description,
                    metaIcon = if (training.window.isAlwaysOpen) DnIcons.Clock else DnIcons.Calendar,
                    meta = TrainingFormat.window(strings, training.window),
                    badge = { NurtureOpenBadge(open = training.openForRegistration) },
                    onClick = { onNurtureClick(training.publicId) },
                )
            }
        }
    }
}

/** One row of either list. Also used by 단기 사역, which lives in its own feature package. */
@Composable
internal fun ParticipationRow(
    icon: ImageVector,
    container: Color,
    ink: Color,
    name: String,
    description: String?,
    metaIcon: ImageVector,
    meta: String?,
    badge: (@Composable () -> Unit)?,
    onClick: () -> Unit,
    /** 단기 사역 wraps its texts instead of cutting them off; the 양육 rows keep the limits. */
    nameMaxLines: Int = 1,
    descriptionMaxLines: Int = 2,
) {
    val c = DnTheme.colors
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
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(22.dp))
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    name,
                    style = DnTheme.typography.captionStrong,
                    color = c.textPrimary,
                    maxLines = nameMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                badge?.invoke()
            }
            description?.let {
                Text(
                    it,
                    style = DnTheme.typography.caption,
                    color = c.textSecondary,
                    maxLines = descriptionMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            meta?.let {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(metaIcon, null, tint = c.textTertiary, modifier = Modifier.size(12.dp))
                    Text(it, style = DnTheme.typography.label, color = c.textTertiary)
                }
            }
        }

        Icon(DnIcons.ChevronRight, null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
    }
}

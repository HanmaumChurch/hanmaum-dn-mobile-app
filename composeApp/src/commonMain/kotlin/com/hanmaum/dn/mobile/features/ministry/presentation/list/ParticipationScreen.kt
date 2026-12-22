package com.hanmaum.dn.mobile.features.ministry.presentation.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnBackground
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnGlow
import com.hanmaum.dn.mobile.core.presentation.components.DnGlows
import com.hanmaum.dn.mobile.core.presentation.components.DnPhotoCard
import com.hanmaum.dn.mobile.core.presentation.components.DnScrollEdge
import com.hanmaum.dn.mobile.core.presentation.components.DnSegmented
import com.hanmaum.dn.mobile.core.presentation.components.DnStatusPill
import com.hanmaum.dn.mobile.core.presentation.components.DnTopBar
import com.hanmaum.dn.mobile.core.presentation.components.pageBottomInset
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.PhotoCardLayout
import com.hanmaum.dn.mobile.core.presentation.theme.fullLine
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.serve.presentation.list.ServeList
import com.hanmaum.dn.mobile.features.serve.presentation.list.ServeListViewModel
import com.hanmaum.dn.mobile.features.training.domain.model.Training
import com.hanmaum.dn.mobile.features.training.presentation.TrainingFormat
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureListSkeleton
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureMessageCard
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureUnavailableCard
import com.hanmaum.dn.mobile.features.training.presentation.list.TrainingFilter
import com.hanmaum.dn.mobile.features.training.presentation.list.TrainingListUiState
import com.hanmaum.dn.mobile.features.training.presentation.list.TrainingListViewModel
import com.hanmaum.dn.mobile.features.training.presentation.list.trainingPhoto
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun NurtureListScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm: TrainingListViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    ParticipationPage(LocalStrings.current.nurtureTitle, onBack, DnGlows.participation(), dock = false) {
        NurtureList(state, vm::load, onOpen)
    }
}

@Composable
internal fun ServeListScreen(onBack: () -> Unit, onOpen: (String) -> Unit, onNavigateToPending: () -> Unit) {
    val vm: ServeListViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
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
    ParticipationPage(LocalStrings.current.serveTitle, onBack, DnGlows.participation(), dock = false) {
        ServeList(state, rememberLazyListState(), vm::refresh, onOpen)
    }
}

/** The frame 소개, 사역, 양육 and 단기 사역 share. A null [onBack] marks the 소개 tab itself. */
@Composable
internal fun ParticipationPage(
    title: String,
    onBack: (() -> Unit)?,
    glows: List<DnGlow>,
    /** Whether the page sits behind the dock and fades out towards it. */
    dock: Boolean = true,
    content: @Composable () -> Unit,
) {
    DnBackground(glows = glows) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            DnTopBar(title = title, onBack = onBack)
            content()
        }
        if (dock) DnScrollEdge()
    }
}

@Composable
internal fun NurtureList(
    state: TrainingListUiState,
    onRetry: () -> Unit,
    onNurtureClick: (String) -> Unit,
) {
    val strings = LocalStrings.current
    val edge = Modifier.padding(horizontal = PhotoCardLayout.inset, vertical = PhotoCardLayout.listGap)
    var filter by rememberSaveable { mutableStateOf(TrainingFilter.ALL) }

    when {
        state.isLoading -> NurtureListSkeleton(edge)
        state.isUnavailable -> NurtureUnavailableCard(edge)
        state.hasError -> DnErrorState(onRetry = onRetry)
        state.trainings.isEmpty() -> NurtureMessageCard(DnIcons.Book, strings.nurtureEmpty, edge)
        else -> {
            val shown = filter.apply(state.trainings)
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = PhotoCardLayout.inset, top = PhotoCardLayout.listGap,
                    end = PhotoCardLayout.inset, bottom = pageBottomInset(),
                ),
                verticalArrangement = Arrangement.spacedBy(PhotoCardLayout.listGap),
            ) {
                item(key = "filter") {
                    DnSegmented(
                        options = TrainingFilter.entries.map {
                            val label = when (it) {
                                TrainingFilter.ALL -> strings.nurtureFilterAll
                                TrainingFilter.OPEN -> strings.nurtureOpen
                                TrainingFilter.CLOSED -> strings.nurtureClosed
                            }
                            "$label  ${it.apply(state.trainings).size}"
                        },
                        selectedIndex = filter.ordinal,
                        onSelect = { filter = TrainingFilter.entries[it] },
                        modifier = Modifier.fillMaxWidth().padding(bottom = PhotoCardLayout.filterGap),
                        track = DnTheme.colors.surface,
                        weights = PhotoCardLayout.filterWeights,
                        tabPadding = PhotoCardLayout.filterTabPadding,
                    )
                }
                if (shown.isEmpty()) {
                    item(key = "empty") { NurtureMessageCard(DnIcons.Book, strings.nurtureFilterEmpty) }
                }
                items(shown, key = { it.publicId }) { training ->
                    NurtureCard(training, onClick = { onNurtureClick(training.publicId) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NurtureCard(training: Training, onClick: () -> Unit) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val open = training.openForRegistration
    DnPhotoCard(
        title = training.name,
        description = training.description,
        minHeight = PhotoCardLayout.height,
        onClick = onClick,
        photo = trainingPhoto(training.name),
        photoAlpha = if (open) 1f else PhotoCardLayout.CLOSED_PHOTO_ALPHA,
        ink = c.textSecondary,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(PhotoCardLayout.statusGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (open) DnStatusPill(strings.nurtureOpen, c.limeDim, c.limeInk)
            else DnStatusPill(strings.nurtureClosed, c.surface2, c.textSecondary)
            TrainingFormat.deadline(strings, training.window, open)?.let {
                Text(it, style = DnTheme.typography.captionStrong.fullLine(), color = c.textSecondary)
            }
        }
    }
}

package com.hanmaum.dn.mobile.features.ministry.presentation.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnDock
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnGlows
import com.hanmaum.dn.mobile.core.presentation.components.DnPhotoCard
import com.hanmaum.dn.mobile.core.presentation.components.DnStatusPill
import com.hanmaum.dn.mobile.core.presentation.components.pageBottomInset
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.DnDarkColors
import com.hanmaum.dn.mobile.core.presentation.theme.DnLightColors
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.LocalDnColors
import com.hanmaum.dn.mobile.core.presentation.theme.PhotoCardLayout
import com.hanmaum.dn.mobile.core.presentation.theme.fullLine
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.ministry.domain.model.Ministry
import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.about_ministries
import hanmaumdnapp.composeapp.generated.resources.about_pastors
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun AboutScreen(onBack: () -> Unit, onMinistries: () -> Unit) {
    val s = LocalStrings.current
    ParticipationPage(s.ministryAbout, onBack = onBack, glows = DnGlows.action()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PhotoCardLayout.inset, top = PhotoCardLayout.inset,
                end = PhotoCardLayout.inset, bottom = DnDock.contentInset(),
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
        ) {
            item {
                DarkPhotoCards {
                    DnPhotoCard(
                        title = s.ministryListTitle,
                        description = s.aboutMinistriesBody,
                        minHeight = PhotoCardLayout.height,
                        onClick = onMinistries,
                        photo = Res.drawable.about_ministries,
                        titleGap = PhotoCardLayout.entryGap,
                        bottom = PhotoCardLayout.entryBottom,
                    )
                }
            }
            item {
                DarkPhotoCards {
                    DnPhotoCard(
                        title = s.aboutPastorsTitle,
                        description = s.aboutPastorsBody,
                        minHeight = PhotoCardLayout.height,
                        onClick = null,
                        photo = Res.drawable.about_pastors,
                        muted = true,
                    ) {
                        DnStatusPill(s.aboutComingSoon, DnLightColors.surface, DnLightColors.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
internal fun MinistryListScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm: MinistryListViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    MinistryListContent(state, vm::loadMinistries, onBack, onOpen)
}

@Composable
internal fun MinistryListContent(
    state: MinistryListUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val s = LocalStrings.current
    val c = DnTheme.colors
    ParticipationPage(s.ministryListTitle, onBack, DnGlows.action(), dock = false) {
        when (state) {
            MinistryListUiState.Loading -> Centered { CircularProgressIndicator(color = c.lime) }
            is MinistryListUiState.Error -> Centered { DnErrorState(onRetry = onRetry) }
            is MinistryListUiState.Success -> if (state.ministries.isEmpty()) {
                Centered { Text(s.ministryListEmpty, style = DnTheme.typography.body, color = c.textSecondary) }
            } else LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = PhotoCardLayout.inset, top = PhotoCardLayout.teamListTop,
                    end = PhotoCardLayout.inset, bottom = pageBottomInset(),
                ),
                verticalArrangement = Arrangement.spacedBy(PhotoCardLayout.teamGap),
            ) {
                item { Text(s.ministryListSubtitle, style = DnTheme.typography.body.fullLine(), color = c.textPrimary) }
                items(state.ministries, key = { it.publicId }) { ministry ->
                    DarkPhotoCards { MinistryCard(ministry, onClick = { onOpen(ministry.publicId) }) }
                }
            }
        }
    }
}

@Composable
private fun MinistryCard(ministry: Ministry, onClick: () -> Unit) {
    val s = LocalStrings.current
    val leader = ministry.leaderName?.let(s::ministryLeaderName) ?: s.ministryNoLeader
    DnPhotoCard(
        title = ministry.name,
        description = ministry.shortDescription,
        minHeight = PhotoCardLayout.teamHeight,
        onClick = onClick,
        photo = ministryPhoto(ministry.name),
        imageUrl = ministry.imageUrl?.takeIf { it.isNotBlank() },
        titleGap = PhotoCardLayout.teamCopyGap,
        top = PhotoCardLayout.teamTop,
        bottom = PhotoCardLayout.teamBottom,
    ) {
        Text(
            "$leader   ·   ${s.ministryMemberCount(ministry.memberCount)}",
            style = DnTheme.typography.captionStrong.fullLine(),
            color = DnTheme.colors.textPrimary,
        )
    }
}

/** The 소개 and 사역 cards stay dark in both themes; only the page around them changes. */
@Composable
private fun DarkPhotoCards(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDnColors provides DnDarkColors, content = content)
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

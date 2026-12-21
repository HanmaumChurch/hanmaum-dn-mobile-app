package com.hanmaum.dn.mobile.features.ministry.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.*
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.*
import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.home_ministry
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun AboutScreen(onBack: () -> Unit, onMinistries: () -> Unit) {
    val s = LocalStrings.current
    val c = DnTheme.colors
    AppScreen(s.ministryAbout, compact = true, onBack = onBack, glows = DnGlows.information()) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = AppSpacing.md, end = AppSpacing.md, bottom = DnDock.contentInset())) {
            item {
                Column(
                    Modifier.fillMaxWidth().dnPressable(shape = DnCardShape, onClick = onMinistries)
                        .background(c.surface, DnCardShape).padding(AppSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Icon(painterResource(Res.drawable.home_ministry), null, Modifier.size(AppSize.touchTarget), c.blue)
                        Icon(DnIcons.ChevronRight, null, tint = c.textSecondary)
                    }
                    Text(s.ministryListTitle, style = DnTheme.typography.title, color = c.textPrimary)
                    Text(s.ministryListSubtitle, style = DnTheme.typography.body, color = c.textSecondary)
                }
            }
        }
    }
}

@Composable
internal fun MinistryListScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm: MinistryListViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    val c = DnTheme.colors
    AppScreen(s.ministryListTitle, compact = true, onBack = onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            when (val result = state) {
                MinistryListUiState.Loading -> CircularProgressIndicator(color = c.lime)
                is MinistryListUiState.Error -> DnErrorState(onRetry = vm::loadMinistries)
                is MinistryListUiState.Success -> if (result.ministries.isEmpty()) {
                    Text(s.ministryListEmpty, color = c.textSecondary)
                } else LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(AppSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                ) {
                    item { Text(s.ministryListSubtitle, style = DnTheme.typography.body, color = c.textSecondary) }
                    items(result.ministries, key = { it.publicId }) { ministry ->
                        val leader = ministry.leaderName?.let(s::ministryLeaderName) ?: s.ministryNoLeader
                        ParticipationRow(
                            icon = DnIcons.Users, container = c.blueDim, ink = c.blue,
                            name = ministry.name, description = ministry.shortDescription,
                            metaIcon = DnIcons.User,
                            meta = "$leader · ${s.ministryMemberCount(ministry.memberCount)}",
                            badge = null, onClick = { onOpen(ministry.publicId) },
                        )
                    }
                }
            }
        }
    }
}

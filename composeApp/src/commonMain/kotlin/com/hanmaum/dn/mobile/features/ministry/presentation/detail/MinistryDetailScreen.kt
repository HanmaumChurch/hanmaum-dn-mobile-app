package com.hanmaum.dn.mobile.features.ministry.presentation.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnBackground
import com.hanmaum.dn.mobile.core.presentation.components.DnGlows
import com.hanmaum.dn.mobile.core.presentation.components.DnTopBar
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun MinistryDetailScreen(
    publicId: String,
    onBackClick: () -> Unit,
) {
    val viewModel: MinistryDetailViewModel = koinViewModel(parameters = { parametersOf(publicId) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val c = DnTheme.colors

    DnBackground(glows = DnGlows.action()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            DnTopBar(title = strings.ministryDetailTitle, onBack = onBackClick)

            when (val s = state) {
                is MinistryDetailUiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = c.lime)
                }

                is MinistryDetailUiState.Error ->
                    DnErrorState(onRetry = viewModel::load)

                is MinistryDetailUiState.Success -> Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                ) {
                    Spacer(Modifier.height(18.dp))

                    DetailHero(
                        icon = DnIcons.Users,
                        container = c.limeDim,
                        ink = c.limeInk,
                        eyebrow = strings.ministryDetailEyebrow,
                        name = s.detail.name,
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        s.detail.shortDescription,
                        style = DnTheme.typography.body,
                        color = c.textSecondary,
                    )

                    Spacer(Modifier.height(20.dp))
                    s.detail.longDescription?.takeIf { it.isNotBlank() }?.let {
                        DetailSection(title = strings.ministryAbout, body = it)
                        Spacer(Modifier.height(20.dp))
                    }
                    DetailFacts(
                        rows = buildList {
                            s.detail.schedules.forEach { schedule ->
                                schedule.facts(strings).forEach { fact ->
                                    add(Triple(if (fact.isPlace) DnIcons.MapPin else DnIcons.Clock, fact.label, fact.value))
                                }
                            }
                            add(Triple(DnIcons.User, strings.ministryFactLeader,
                                s.detail.leaderName ?: strings.ministryNoLeader))
                        }
                    )
                    Spacer(Modifier.height(60.dp))
                }
            }
        }
    }
}

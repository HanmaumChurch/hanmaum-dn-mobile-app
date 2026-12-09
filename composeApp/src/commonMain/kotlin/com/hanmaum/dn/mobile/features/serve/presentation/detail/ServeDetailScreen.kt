package com.hanmaum.dn.mobile.features.serve.presentation.detail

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnBackground
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnGlows
import com.hanmaum.dn.mobile.core.presentation.components.DnPrimaryButton
import com.hanmaum.dn.mobile.core.presentation.components.DnTopBar
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnCardShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnPillShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.ministry.presentation.detail.DetailFacts
import com.hanmaum.dn.mobile.features.ministry.presentation.detail.DetailHero
import com.hanmaum.dn.mobile.features.ministry.presentation.detail.DetailSection
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeEligibility
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunityDetail
import com.hanmaum.dn.mobile.features.serve.presentation.ServeFormat
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureMessageCard
import com.hanmaum.dn.mobile.features.training.presentation.components.NurtureSkeleton
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * 단기 사역 detail: what, when, where, who to ask, how many — and the one-tap sign-up.
 *
 * Whether a sign-up is still possible is the server's call (`hasStarted`, 409 codes); the
 * screen only draws [ServeDetailUiState.action]. No other member's name is shown, only the count.
 */
@Composable
fun ServeDetailScreen(
    publicId: String,
    onBackClick: () -> Unit,
    onNavigateToPending: () -> Unit,
) {
    val viewModel: ServeDetailViewModel = koinViewModel(parameters = { parametersOf(publicId) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val edge = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)

    LaunchedEffect(state.navigateToPending) {
        if (state.navigateToPending) {
            viewModel.onPendingNavigationHandled()
            onNavigateToPending()
        }
    }

    DnBackground(glows = DnGlows.action()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            DnTopBar(title = strings.serveTitle, onBack = onBackClick)

            val detail = state.detail
            when {
                state.problem == ServeDetailProblem.NOT_FOUND -> NurtureMessageCard(
                    icon = DnIcons.AlertTriangle,
                    message = strings.serveNotFound,
                    modifier = edge,
                    action = {
                        DnPrimaryButton(
                            label = strings.serveBackToList,
                            onClick = onBackClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )
                state.problem == ServeDetailProblem.FORBIDDEN ->
                    NurtureMessageCard(DnIcons.Lock, strings.serveNotAllowed, edge)
                state.isLoading -> DetailSkeleton()
                state.problem == ServeDetailProblem.FAILED || detail == null ->
                    DnErrorState(onRetry = viewModel::load)
                else -> DetailContent(
                    state = state,
                    detail = detail,
                    onRegister = viewModel::register,
                    onRefresh = viewModel::refresh,
                )
            }
        }
    }
}

@Composable
private fun DetailContent(
    state: ServeDetailUiState,
    detail: ServeOpportunityDetail,
    onRegister: () -> Unit,
    onRefresh: () -> Unit,
) {
    val c = DnTheme.colors
    val strings = LocalStrings.current

    Column(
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
            eyebrow = ServeFormat.category(strings, detail.category) ?: strings.serveTitle,
            name = detail.title,
        )

        Spacer(Modifier.height(20.dp))
        DetailFacts(
            rows = listOf(
                Triple(DnIcons.Calendar, strings.serveTime, ServeFormat.startsAt(strings, detail.startsAt)),
                Triple(DnIcons.MapPin, strings.servePlace, detail.location),
                Triple(DnIcons.User, strings.serveContact, detail.contactPerson),
                Triple(DnIcons.Users, strings.serveSpots, strings.serveCount(detail.registrationCount, detail.capacity)),
                Triple(DnIcons.UserCheck, strings.serveEligibility, ServeFormat.eligibility(strings, detail.eligibility)),
            ),
        )

        // 자격 필요 says what is needed; it informs and does not block the sign-up.
        if (detail.eligibility == ServeEligibility.QUALIFICATION_REQUIRED) {
            detail.qualificationText?.let {
                Spacer(Modifier.height(12.dp))
                Notice(icon = DnIcons.AlertTriangle, title = strings.serveQualificationRequired, body = it)
            }
        }

        detail.description?.let {
            Spacer(Modifier.height(22.dp))
            DetailSection(title = strings.serveDescription, body = it)
        }

        Spacer(Modifier.height(22.dp))
        SignUpArea(state = state, onRegister = onRegister, onRefresh = onRefresh)

        Spacer(Modifier.height(60.dp))
    }
}

/** The sign-up in the priority of [ServeDetailUiState.action]: registered → started → full → open. */
@Composable
private fun SignUpArea(
    state: ServeDetailUiState,
    onRegister: () -> Unit,
    onRefresh: () -> Unit,
) {
    val c = DnTheme.colors
    val strings = LocalStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (state.action) {
            ServeAction.REGISTERED ->
                Notice(icon = DnIcons.Check, title = strings.serveRegistered, body = strings.serveRegisteredBody, positive = true)

            ServeAction.STARTED -> {
                DnPrimaryButton(label = strings.serveStarted, onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth())
                Text(strings.serveStartedBody, style = DnTheme.typography.caption, color = c.textSecondary)
            }

            ServeAction.FULL -> {
                DnPrimaryButton(label = strings.serveFull, onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth())
                Text(strings.serveFullBody, style = DnTheme.typography.caption, color = c.textSecondary)
            }

            ServeAction.OPEN, null -> {
                DnPrimaryButton(
                    label = if (state.isRegistering) strings.serveRegistering else strings.serveRegister,
                    leading = DnIcons.UserCheck,
                    onClick = onRegister,
                    enabled = state.canRegister,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.registerFailed) {
                    Text(strings.serveRegisterFailed, style = DnTheme.typography.caption, color = c.red)
                }
            }
        }

        if (state.refreshFailed) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    strings.serveRefreshFailed,
                    style = DnTheme.typography.caption,
                    color = c.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .clip(DnPillShape)
                        .border(1.dp, c.strokeStrong, DnPillShape)
                        .clickable(onClick = onRefresh)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(strings.retry, style = DnTheme.typography.captionStrong, color = c.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun Notice(
    icon: ImageVector,
    title: String,
    body: String,
    positive: Boolean = false,
) {
    val c = DnTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(DnCardShape)
            .background(c.surface, DnCardShape)
            .border(1.dp, if (positive) c.lime else c.strokeSubtle, DnCardShape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (positive) c.limeDim else c.amberDim),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (positive) c.limeInk else c.amber, modifier = Modifier.size(15.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = DnTheme.typography.captionStrong, color = c.textPrimary)
            Text(body, style = DnTheme.typography.caption, color = c.textSecondary)
        }
    }
}

@Composable
private fun DetailSkeleton() {
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NurtureSkeleton(180.dp, 28.dp)
        NurtureSkeleton(300.dp, 14.dp)
        Spacer(Modifier.height(8.dp))
        NurtureSkeleton(353.dp, 200.dp)
        NurtureSkeleton(353.dp, 52.dp)
    }
}

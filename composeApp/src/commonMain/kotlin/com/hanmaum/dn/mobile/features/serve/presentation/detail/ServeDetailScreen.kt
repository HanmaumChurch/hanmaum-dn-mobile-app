package com.hanmaum.dn.mobile.features.serve.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnBackground
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnGlows
import com.hanmaum.dn.mobile.core.presentation.components.DnPrimaryButton
import com.hanmaum.dn.mobile.core.presentation.components.DnTintedButton
import com.hanmaum.dn.mobile.core.presentation.components.DnTopBar
import com.hanmaum.dn.mobile.core.presentation.components.dnPressable
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnInnerShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnPillShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.ministry.presentation.detail.DetailActionBar
import com.hanmaum.dn.mobile.features.ministry.presentation.detail.DetailFacts
import com.hanmaum.dn.mobile.features.ministry.presentation.detail.DetailHero
import com.hanmaum.dn.mobile.features.ministry.presentation.detail.DetailSection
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
    onShowList: () -> Unit,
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
                    body = strings.serveNotFoundBody,
                    action = {
                        DnTintedButton(
                            label = strings.serveBackToList,
                            onClick = onShowList,
                            modifier = Modifier.fillMaxWidth(),
                            tint = DnTheme.colors.textPrimary,
                            container = DnTheme.colors.surface2,
                            showBorder = false,
                        )
                    },
                )
                state.problem == ServeDetailProblem.FORBIDDEN ->
                    NurtureMessageCard(DnIcons.Lock, strings.serveNotAllowed, edge, body = strings.serveNotAllowedBody)
                state.isLoading -> DetailSkeleton()
                state.problem == ServeDetailProblem.FAILED || detail == null ->
                    DnErrorState(
                        onRetry = viewModel::load,
                        title = strings.serveLoadFailed,
                        body = strings.serveLoadFailedBody,
                    )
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
    val density = LocalDensity.current
    var overlayHeight by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(18.dp))
            DetailHero(
                icon = DnIcons.Calendar,
                container = c.blueDim,
                ink = c.limeInk,
                eyebrow = ServeFormat.category(strings, detail.category) ?: strings.serveTitle,
                name = detail.title,
            )

            Spacer(Modifier.height(20.dp))
            DetailFacts(
                rows = listOf(
                    Triple(DnIcons.Clock, strings.serveTime, ServeFormat.startsAt(strings, detail.startsAt)),
                    Triple(DnIcons.MapPin, strings.servePlace, detail.location),
                    Triple(DnIcons.User, strings.serveContact, detail.contactPerson),
                    Triple(
                        DnIcons.Users,
                        strings.serveSpots,
                        state.confirmedCount?.let { strings.serveCount(it, detail.capacity) }
                            ?: strings.serveCountUnavailable,
                    ),
                ),
            )

            Spacer(Modifier.height(22.dp))
            DetailSection(
                title = strings.serveEligibility,
                body = ServeFormat.eligibility(strings, detail.eligibility, detail.qualificationText),
            )

            detail.description?.let {
                Spacer(Modifier.height(22.dp))
                DetailSection(title = strings.serveDescription, body = it)
            }

            // Clears the overlay below, whatever its height: banner, font scale, system inset.
            Spacer(Modifier.height(with(density) { overlayHeight.toDp() } + 8.dp))
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { overlayHeight = it.height },
        ) {
            if (state.refreshFailed) {
                RefreshFailedBanner(onRetry = onRefresh, modifier = Modifier.padding(horizontal = 20.dp))
            }
            DetailActionBar(topPadding = if (state.refreshFailed) 10.dp else 20.dp) {
                SignUpArea(state = state, onRegister = onRegister)
            }
        }
    }
}

/**
 * The sign-up in the priority of [ServeDetailUiState.action]: cancelled → registered → started → full → open.
 * Every state lives in the button itself; a failed sign-up adds one red box above it. A failed
 * reload is [RefreshFailedBanner]'s job, so the confirmed state stays on the button.
 */
@Composable
private fun SignUpArea(
    state: ServeDetailUiState,
    onRegister: () -> Unit,
) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val cta = Modifier.fillMaxWidth()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.registerFailed && !state.refreshFailed) ErrorBox(strings.serveRegisterFailed)

        when {
            state.action == ServeAction.CANCELLED -> DnTintedButton(
                label = strings.serveCancelled,
                onClick = {},
                modifier = cta,
                tint = c.red,
                container = c.redDim,
                icon = DnIcons.AlertTriangle,
                enabled = false,
                showBorder = false,
                iconSize = 18.dp,
            )

            state.action == ServeAction.REGISTERED -> DnTintedButton(
                label = strings.serveRegistered,
                onClick = {},
                modifier = cta,
                tint = c.limeInk,
                container = c.limeDim,
                icon = DnIcons.Check,
                enabled = false,
                showBorder = false,
                iconSize = 18.dp,
            )

            state.action == ServeAction.STARTED -> DnTintedButton(
                label = strings.serveStarted,
                onClick = {},
                modifier = cta,
                tint = c.blue,
                container = c.blueDim,
                icon = DnIcons.Clock,
                enabled = false,
                showBorder = false,
                iconSize = 18.dp,
            )

            state.action == ServeAction.FULL -> DnPrimaryButton(
                label = strings.serveFull,
                onClick = {},
                enabled = false,
                modifier = cta,
                disabledContent = c.textSecondary,
            )

            else -> DnPrimaryButton(
                label = when {
                    state.isRegistering -> strings.serveRegistering
                    state.registerFailed -> strings.retry
                    else -> strings.serveRegister
                },
                leading = if (state.isRegistering) DnIcons.Hourglass else DnIcons.UserCheck,
                onClick = onRegister,
                enabled = state.canRegister,
                modifier = cta,
            )
        }
    }
}

/** The reload failed: says so above the action bar and offers the reload on its own. */
@Composable
private fun RefreshFailedBanner(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    Row(
        modifier
            .fillMaxWidth()
            .background(c.surface, DnInnerShape)
            .border(1.dp, c.red, DnInnerShape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(DnIcons.AlertTriangle, null, tint = c.red, modifier = Modifier.size(18.dp))
        Text(
            strings.serveRefreshFailed,
            style = DnTheme.typography.caption,
            color = c.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .dnPressable(shape = DnPillShape, onClick = onRetry)
                .background(c.surface3, DnPillShape)
                .heightIn(min = 44.dp)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(strings.retry, style = DnTheme.typography.captionStrong, color = c.textPrimary)
        }
    }
}

@Composable
private fun ErrorBox(message: String) {
    val c = DnTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(DnInnerShape)
            .background(c.redDim, DnInnerShape)
            .border(1.dp, c.red, DnInnerShape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(DnIcons.AlertTriangle, null, tint = c.red, modifier = Modifier.size(16.dp))
        Text(message, style = DnTheme.typography.caption, color = c.red)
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

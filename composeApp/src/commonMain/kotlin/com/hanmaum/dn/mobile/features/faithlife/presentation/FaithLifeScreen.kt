package com.hanmaum.dn.mobile.features.faithlife.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnTopBar
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.*
import com.hanmaum.dn.mobile.features.faithlife.domain.model.FaithLife
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Growth
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Streak
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal expect fun LightStatusBarIcons()

internal val FaithLife.showIsland: Boolean
    get() = stage != null || active.isNotEmpty() || past.isNotEmpty() || daisies

@Composable
internal fun FaithLifeScreen(onBack: () -> Unit, viewModel: FaithLifeViewModel = koinViewModel()) {
    LightStatusBarIcons()
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    FaithLifeContent(state, onBack, viewModel::refresh)
}

@Composable
internal fun FaithLifeContent(state: FaithLifeState, onBack: () -> Unit, retry: () -> Unit) {
    val strings = LocalStrings.current
    val colors = DnTheme.colors
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        // The clay illustration and its header share a black sky in both themes.
        CompositionLocalProvider(LocalDnColors provides DnDarkColors) {
            DnTopBar(
                title = strings.faithLifeTitle,
                onBack = onBack,
                modifier = Modifier.background(colors.mediaBackdrop).statusBarsPadding(),
            )
        }
        val life = state.life
        when {
            life != null -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CompositionLocalProvider(LocalDnColors provides DnDarkColors) { IslandHeader(life) }
                if (state.showRetry) {
                    TextButton(onClick = retry) {
                        Text("${strings.errorOccurred} · ${strings.retry}", color = colors.limeInk)
                    }
                }
                Records(life)
                Spacer(Modifier.height(AppSpacing.lg))
            }
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.limeInk)
            }
            else -> DnErrorState(onRetry = retry)
        }
    }
}

@Composable
private fun IslandHeader(life: FaithLife) {
    val strings = LocalStrings.current.faithLife
    val c = DnTheme.colors
    val type = DnTheme.typography
    val heading = when (life.stage) {
        Growth.SEED -> strings.seed
        Growth.SPROUT -> strings.sprout
        Growth.YOUNG -> strings.young
        Growth.MATURE -> if (life.flowers) strings.blooming else strings.mature
        null -> strings.unavailable
    }
    val shape = RoundedCornerShape(bottomStart = DnRadius.tile, bottomEnd = DnRadius.tile)
    Box(Modifier.fillMaxWidth().clip(shape).background(c.mediaBackdrop)) {
        Canvas(Modifier.matchParentSize()) {
            val moon = Offset(size.width * .93f, 16.dp.toPx())
            drawCircle(c.amber, 12.dp.toPx(), moon)
            drawCircle(c.mediaBackdrop, 11.dp.toPx(), moon + Offset(5.dp.toPx(), -4.dp.toPx()))
            repeat(30) { i ->
                val x = ((i * 37 + 9) % 101) / 101f
                val y = ((i * 53 + 7) % 97) / 97f
                if (x < .1f || x > .9f || y > .25f) {
                    drawCircle(c.amber.copy(alpha = .65f), (if (i % 5 == 0) 1.4.dp else .7.dp).toPx(),
                        Offset(x * size.width, y * size.height))
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(top = AppSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(heading, Modifier.padding(horizontal = AppSpacing.xl), style = type.titleLg,
                color = c.textPrimary, textAlign = TextAlign.Center)
            life.age?.let {
                Text(strings.age(it), Modifier.padding(top = AppSpacing.sm), style = type.body, color = c.textSecondary)
            }
            Spacer(Modifier.height(AppSpacing.md))
            if (life.showIsland) {
                FaithIsland(life)
            } else {
                Icon(DnIcons.Hourglass, null, Modifier.size(48.dp), tint = c.textTertiary)
                Spacer(Modifier.height(AppSpacing.xl))
            }
        }
    }
}

@Composable
private fun Records(life: FaithLife) {
    val strings = LocalStrings.current
    val labels = strings.faithLife
    val c = DnTheme.colors
    val type = DnTheme.typography
    Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = AppSpacing.md)) {
        Text(labels.streaks, Modifier.padding(top = AppSpacing.lg, bottom = AppSpacing.sm),
            color = c.textPrimary, style = type.title)
        Column(
            Modifier.fillMaxWidth().background(c.surface, DnTileShape)
                .border(1.dp, c.strokeSubtle, DnTileShape).padding(AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
        ) {
            RecordRow(labels.sunday, life.attendance, DnIcons.Calendar, c.limeInk, c.limeDim, labels.weeks, labels.sundays)
            RecordRow(labels.quietTime, life.quietTime, DnIcons.Book, c.blue, c.blueDim, labels.days)
            RecordRow(labels.recitation, life.recitation, DnIcons.Sparkle, c.amber, c.amberDim, labels.days)
        }
        life.annualAttendance?.let {
            Text("${strings.attendanceThisYear}  $it", Modifier.padding(top = AppSpacing.md),
                style = type.bodyStrong, color = c.textSecondary)
        }
        life.activeCount?.let {
            Text("${strings.profileMinistries}  $it", Modifier.padding(top = AppSpacing.sm),
                style = type.bodyStrong, color = c.textSecondary)
        }
        if (life.incomplete) {
            Text(labels.incomplete, Modifier.padding(top = AppSpacing.sm),
                color = c.textSecondary, style = type.caption)
        }
    }
}

@Composable
private fun RecordRow(
    title: String,
    streak: Streak?,
    icon: ImageVector,
    accent: Color,
    tint: Color,
    unit: (Long) -> String,
    totalUnit: (Long) -> String = unit,
) {
    val c = DnTheme.colors
    val type = DnTheme.typography
    val labels = LocalStrings.current.faithLife
    fun value(count: Long?) = count?.let(unit) ?: "–"
    val lifetime = streak?.total?.let(totalUnit) ?: "–"
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        Box(Modifier.size(44.dp).background(tint, DnInnerShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
            Text(title, style = type.headline, color = c.textPrimary)
            Text("${labels.lifetime} $lifetime", style = type.caption, color = c.textSecondary)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(
                buildAnnotatedString {
                    withStyle(type.caption.toSpanStyle().copy(color = c.textSecondary)) { append("${labels.current}  ") }
                    append(value(streak?.current))
                },
                style = type.titleLg, color = accent, textAlign = TextAlign.End,
            )
            Text("${labels.longest} ${value(streak?.longest)}", style = type.captionStrong,
                color = c.textSecondary, textAlign = TextAlign.End)
        }
    }
}

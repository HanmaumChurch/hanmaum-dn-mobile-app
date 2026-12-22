package com.hanmaum.dn.mobile.features.attendance.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.presentation.components.CompletionMotion
import com.hanmaum.dn.mobile.core.presentation.components.drawCompletionCheck
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.AppMotion
import com.hanmaum.dn.mobile.core.presentation.theme.DnDarkColors
import com.hanmaum.dn.mobile.core.presentation.theme.DnPillShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun canSlideToCheckIn(enabled: Boolean, checkedIn: Boolean, isBusy: Boolean) =
    enabled && !checkedIn && !isBusy

internal fun shouldCheckIn(progress: Float) = progress > .75f

/** The gesture submits once. Only a confirmed check-in reveals the completed track. */
@Composable
fun SlideToCheckIn(
    label: String,
    enabled: Boolean,
    checkedIn: Boolean,
    isBusy: Boolean,
    onCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
    disabledLabel: String = label,
    highlightAvailable: Boolean = false,
) {
    val c = DnTheme.colors
    val density = LocalDensity.current
    val knob = 52.dp
    val inset = 6.dp

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var drag by remember { mutableFloatStateOf(0f) }
    var submission by remember { mutableStateOf<CompletionMotion?>(null) }
    val maxDrag = (trackWidthPx - with(density) { (knob + inset * 2).toPx() }).coerceAtLeast(1f)
    val motion = submission
    LaunchedEffect(checkedIn, isBusy, enabled) {
        if (checkedIn) {
            motion?.attendance()
            submission = null
            drag = 0f
        } else if (!isBusy) {
            submission = null
            drag = 0f
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = if (checkedIn) 1f else drag,
        animationSpec = AppMotion.attendance,
        label = "checkInKnob",
    )
    // A check-in restored from the server has no local gesture to replay.
    val progress by remember(checkedIn, motion) {
        derivedStateOf {
            if (checkedIn && motion == null) 1f else animatedProgress
        }
    }
    val canSlide = canSlideToCheckIn(enabled, checkedIn, isBusy)
    val track = when {
        checkedIn -> if (motion == null) c.surface2 else c.surface3
        enabled || isBusy -> c.limeDim
        else -> c.surface2
    }
    val outline = when {
        checkedIn -> c.strokeStrong
        highlightAvailable -> c.lime
        else -> DnDarkColors.surface3
    }
    Box(
        modifier.fillMaxWidth().height(64.dp)
            .semantics(mergeDescendants = true) { if (!canSlide) disabled() }
            .onSizeChanged { trackWidthPx = it.width.toFloat() },
    ) {
        Canvas(Modifier.matchParentSize().clip(DnPillShape).background(track).border(1.dp, outline, DnPillShape)) {
            if (!checkedIn && (enabled || isBusy || motion != null)) {
                val width = size.height + maxDrag * progress.coerceIn(0f, 1f)
                drawRoundRect(
                    c.lime.copy(alpha = .35f),
                    size = size.copy(width = width),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
            if (checkedIn && motion != null) {
                val radius = knob.toPx() / 2f + size.width * motion.fill.value
                if (motion.fill.value > 0f) {
                    drawCircle(c.surface2, radius, Offset(size.width - center.y, center.y))
                }
            }
        }
        Text(
            text = if (checkedIn || enabled) label else disabledLabel,
            style = DnTheme.typography.bodyStrong,
            color = when {
                checkedIn -> c.textSecondary
                enabled -> c.limeInk
                else -> c.textTertiary
            },
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp).graphicsLayer {
                alpha = if (checkedIn) motion?.label?.value ?: 1f else (1f - 4f * progress).coerceIn(0f, 1f)
            },
        )

        if (canSlide) {
            Icon(
                imageVector = DnIcons.ChevronsRight,
                contentDescription = null,
                tint = c.limeInk.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 22.dp)
                    .size(22.dp)
                    .graphicsLayer { alpha = (1f - progress).coerceIn(0f, 1f) },
            )
        }

        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = inset)
                .offset { IntOffset((progress * maxDrag).coerceIn(0f, maxDrag + inset.toPx()).roundToInt(), 0) }
                .size(knob)
                .graphicsLayer {
                    val pop = if (checkedIn && motion != null) .32f * (motion.bounce.value - 1f) else 0f
                    scaleX = 1f + pop
                    scaleY = 1f + pop
                }
                .background(if (checkedIn) Color.Transparent else if (enabled) c.lime else c.surface3, DnPillShape)
                .then(
                    if (canSlide) {
                        Modifier.draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { delta ->
                                drag = (drag + delta / maxDrag).coerceIn(0f, 1f)
                            },
                            onDragStopped = {
                                if (shouldCheckIn(drag)) {
                                    submission = CompletionMotion()
                                    onCheckIn()
                                } else {
                                    drag = 0f
                                }
                            },
                        )
                    } else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isBusy -> CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = c.onLime,
                )
                checkedIn -> Canvas(Modifier.size(24.dp)) {
                    drawCompletionCheck(c.textSecondary, motion?.check?.value ?: 1f)
                    val burst = motion?.burst?.value ?: 1f
                    if (burst > 0f && burst < 1f) {
                        val color = c.textPrimary.copy(alpha = ((1f - burst) * 3f).coerceAtMost(1f))
                        val radius = (20f + 40f * burst).dp.toPx()
                        drawCircle(color, radius, style = Stroke(1.dp.toPx()))
                        repeat(16) { i ->
                            val angle = i * PI / 8
                            val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                            val start = center + direction * (radius + (i % 3 * 5).dp.toPx())
                            if (i % 2 == 0) drawCircle(color, 2.dp.toPx(), start)
                            else drawLine(color, start, start + direction * 7.dp.toPx(), 2.dp.toPx())
                        }
                    }
                }
                enabled -> Icon(DnIcons.UserCheck, null, tint = c.onLime, modifier = Modifier.size(24.dp))
                else -> Icon(DnIcons.Clock, null, tint = c.textTertiary, modifier = Modifier.size(24.dp))
            }
        }
    }
}

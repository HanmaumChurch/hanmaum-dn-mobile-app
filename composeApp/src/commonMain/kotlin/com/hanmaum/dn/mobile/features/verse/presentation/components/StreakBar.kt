package com.hanmaum.dn.mobile.features.verse.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.CompletionMotion
import com.hanmaum.dn.mobile.core.presentation.components.drawCompletionCheck
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.verse.domain.model.VerseRecordKind
import com.hanmaum.dn.mobile.features.verse.domain.model.VerseStreak
import kotlinx.datetime.LocalDate

private val PillShape = RoundedCornerShape(3.dp)

/** QT uses a dedicated check button. Recitation keeps the original full-row action. */
@Composable
fun StreakBar(
    streak: VerseStreak,
    today: LocalDate,
    onMarkToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val canMark = streak.todayMarkable && !streak.todayMarked
    val interaction = remember { MutableInteractionSource() }

    val quietTime = streak.kind == VerseRecordKind.QUIET_TIME
    var pending by remember(streak.kind, streak.weekStart, today) { mutableStateOf<CompletionMotion?>(null) }
    val motion = pending.takeIf { streak.todayMarked && streak.isMarked(today) }
    LaunchedEffect(motion) {
        if (motion != null) {
            motion.quietTime()
            pending = null
        }
    }

    val showMark by remember(motion) {
        derivedStateOf { motion == null || motion.fill.value >= .55f }
    }
    val rowAction = if (quietTime) Modifier else Modifier.clickable(
        interactionSource = interaction,
        indication = null,
        enabled = canMark,
        onClick = onMarkToday,
    )
    Row(
        modifier.fillMaxWidth().heightIn(min = 44.dp).then(rowAction),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (quietTime) {
            val tint = if (canMark || streak.todayMarked) c.amber else c.textTertiary
            Box(
                Modifier.size(44.dp)
                    .semantics { contentDescription = strings.markQuietTime }
                    .clickable(enabled = canMark, role = Role.Button) {
                        pending = CompletionMotion()
                        onMarkToday()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    Modifier.size(26.dp)
                        .graphicsLayer {
                            val scale = motion?.let { .76f + .24f * it.check.value } ?: 1f
                            scaleX = scale
                            scaleY = scale
                        }
                        .border(1.5.dp, tint, CircleShape)
                        .then(if (streak.todayMarked) Modifier.background(c.amber, CircleShape) else Modifier)
                        .padding(4.dp),
                ) {
                    drawCompletionCheck(if (streak.todayMarked) c.onAmber else tint, motion?.check?.value ?: 1f)
                }
            }
        }
        Row(
            modifier = Modifier.weight(1f, fill = false).widthIn(max = 198.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            streak.week.forEach { day ->
                val marked = streak.isMarked(day)
                val isToday = day == today

                // A marked day reads brightest and today sits just below it, so
                // the state that invites a tap is not the least visible one.
                // There is no third, dimmer state any more: every day of the
                // week can be marked, Sundays included (server #159).
                val filling = isToday && marked && motion != null
                val target = when {
                    filling -> c.amberDim
                    marked -> c.amber
                    isToday && canMark -> c.amberDim
                    else -> c.surface3
                }
                val fill = if (quietTime) target else animateColorAsState(
                    targetValue = target,
                    animationSpec = spring(),
                    label = "pillFill",
                ).value

                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(PillShape)
                        .background(fill, PillShape)
                        .drawBehind {
                            if (filling) {
                                drawRect(c.amber, size = size.copy(width = size.width * motion.fill.value.coerceIn(0f, 1f)))
                            }
                        }
                        .then(
                            // amberDim alone renders darker than an empty pill in
                            // dark mode, which inverts the hierarchy. The stroke
                            // restores it and is legible at 6 dp.
                            if (isToday && (canMark || filling)) Modifier.border(1.dp, c.amber, PillShape)
                            else Modifier,
                        ),
                )
            }
        }

        Text(
            strings.verseStreakRatio(
                if (showMark) streak.markedThisWeek else streak.markedThisWeek - 1,
                streak.week.size,
            ),
            style = DnTheme.typography.caption,
            color = if (quietTime && streak.todayMarked && showMark) c.amber else c.textTertiary,
            modifier = Modifier.padding(start = 8.dp).graphicsLayer {
                val fraction = ((motion?.fill?.value ?: 1f) - .55f).coerceAtLeast(0f) / .45f
                val scale = 1f + .64f * fraction * (1f - fraction)
                scaleX = scale
                scaleY = scale
            },
        )
    }
}

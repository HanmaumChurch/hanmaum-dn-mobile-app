package com.hanmaum.dn.mobile.features.notification.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.i18n.AppStrings
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.dnPressable
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnColors
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.DnTileShape
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.notification.domain.model.Notification
import com.hanmaum.dn.mobile.features.notification.domain.model.NotificationType
import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.home_event
import hanmaumdnapp.composeapp.generated.resources.home_ministry
import hanmaumdnapp.composeapp.generated.resources.home_notice
import hanmaumdnapp.composeapp.generated.resources.release_note
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal data class NotificationStyle(
    val label: String,
    val ink: Color,
    val container: Color,
    val symbol: DrawableResource? = null,
    val vector: ImageVector? = null,
)

internal fun DnColors.notificationStyle(
    type: NotificationType,
    category: String?,
    strings: AppStrings,
): NotificationStyle = when (type) {
    NotificationType.ANNOUNCEMENT -> when (category) {
        "NOTICE" -> NotificationStyle(strings.categoryNotice, blue, blueDim, Res.drawable.home_notice)
        "MINISTRY" -> NotificationStyle(strings.ministryDetailTitle, limeInk, limeDim, Res.drawable.home_ministry)
        "EVENT" -> NotificationStyle(strings.categoryEvent, amber, amberDim, Res.drawable.home_event)
        else -> NotificationStyle(strings.navNews, textSecondary, surface2)
    }
    NotificationType.RELEASE_NOTE -> NotificationStyle(strings.categoryReleaseNote, violet, violetDim, Res.drawable.release_note)
    NotificationType.SERVE_OPPORTUNITY -> NotificationStyle(strings.serveTitle, blue, blueDim, vector = DnIcons.Users)
    NotificationType.EVENT -> NotificationStyle(strings.rsvpSheetTitle, textSecondary, surface2, vector = DnIcons.Ticket)
    NotificationType.UNKNOWN -> NotificationStyle(strings.notifications, textSecondary, surface2)
}

internal fun DnColors.unreadDot(type: NotificationType): Color =
    if (type == NotificationType.RELEASE_NOTE) violet else limeInk

@Composable
fun NotificationRow(
    notification: Notification,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = DnTheme.colors

    val style = c.notificationStyle(notification.type, notification.announcementCategory, LocalStrings.current)
    val icon = style.symbol?.let { painterResource(it) } ?: rememberVectorPainter(style.vector ?: DnIcons.Bell)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .dnPressable(shape = DnTileShape, onClick = onClick)
            .background(c.surface, DnTileShape)
            .border(1.dp, c.strokeSubtle, DnTileShape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(style.container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = style.label, tint = style.ink, modifier = Modifier.size(20.dp))
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                notification.title,
                // Unread carries its weight in the title, not only in the dot —
                // the dot is easy to miss on a long list.
                style = if (notification.isRead) DnTheme.typography.captionStrong else DnTheme.typography.bodyStrong,
                color = if (notification.isRead) c.textSecondary else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (notification.body.isNotBlank()) {
                Text(
                    notification.body,
                    style = DnTheme.typography.caption,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(timeText, style = DnTheme.typography.label, color = c.textTertiary)
        }

        if (!notification.isRead) {
            Spacer(Modifier.size(4.dp))
            Box(Modifier.size(8.dp).clip(CircleShape).background(c.unreadDot(notification.type)))
        }
    }
}

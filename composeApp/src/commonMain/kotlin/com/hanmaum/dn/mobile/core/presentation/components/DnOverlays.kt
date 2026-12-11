package com.hanmaum.dn.mobile.core.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.AppSize
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.DnCardShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnInnerShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography

/**
 * The app's only dropdown menu. Use it instead of Material's `DropdownMenu`.
 *
 * Material's default shape is the theme's `extraSmall`, which this app maps to
 * the pill, so a two-row menu came out as a capsule whose curve cut into the
 * labels. Here the box is an opaque `surface` with the small `inner` radius and
 * a subtle edge, like every other content surface (no shadow, see DESIGN.md).
 *
 * Place it next to the control that opens it, inside the same parent: a popup
 * anchors to its parent's bounds. [DnTopBar] does that for its action button.
 */
@Composable
fun DnDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = DnTheme.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = DnInnerShape,
        containerColor = c.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, c.strokeSubtle),
        content = content,
    )
}

/**
 * One row of a [DnDropdownMenu]. The side padding is wider than the corner
 * radius, so no label ever runs into the rounded edge. A destructive action
 * (delete, leave) is red, everything else neutral.
 */
@Composable
fun DnDropdownMenuItem(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val c = DnTheme.colors
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = DnTheme.typography.body,
                color = when {
                    !enabled -> c.textTertiary
                    destructive -> c.red
                    else -> c.textPrimary
                },
            )
        },
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = AppSpacing.lg),
    )
}

/**
 * Asks before something that cannot be undone. Same card as the consent and
 * 양육 dialogs: warning tile, title, one line of consequence, then 취소 and
 * the action side by side.
 */
@Composable
fun DnConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(DnCardShape)
                .background(c.surface)
                .padding(AppSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
        ) {
            Box(
                Modifier.size(AppSize.dialogIcon).clip(DnInnerShape).background(c.redDim),
                contentAlignment = Alignment.Center,
            ) {
                Icon(DnIcons.AlertTriangle, null, tint = c.red, modifier = Modifier.size(AppSize.dialogIconGlyph))
            }
            Text(title, style = DnTheme.typography.headline, color = c.textPrimary, textAlign = TextAlign.Center)
            Text(body, style = DnTheme.typography.caption, color = c.textSecondary, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                DnTintedButton(
                    strings.cancel, onDismiss, Modifier.weight(1f),
                    tint = c.textPrimary, container = c.surface2, showBorder = false,
                )
                DnTintedButton(confirmLabel, onConfirm, Modifier.weight(1f), showBorder = false)
            }
        }
    }
}

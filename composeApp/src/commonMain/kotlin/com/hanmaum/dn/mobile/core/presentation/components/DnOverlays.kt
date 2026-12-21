package com.hanmaum.dn.mobile.core.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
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

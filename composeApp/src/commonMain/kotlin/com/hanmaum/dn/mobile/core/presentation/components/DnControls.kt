package com.hanmaum.dn.mobile.core.presentation.components

import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.presentation.glass.dnGlass
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnPillShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography

/** Circular glass button used for back, overflow and the notification bell. */
@Composable
fun DnGlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    Box(
        modifier
            .size(size)
            .dnPressable(shape = RoundedCornerShape(percent = 50), onClick = onClick)
            .dnGlass(shape = RoundedCornerShape(percent = 50)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = DnTheme.colors.textPrimary,
            modifier = Modifier.size(size * 0.48f),
        )
    }
}

/**
 * Top bar: back on the left, title centred, one action on the right.
 * Present on every screen except Home, which has its own greeting header.
 *
 * Pass [menu] when the action opens an overflow menu. It is anchored to the
 * action button, so it drops right under it, right-aligned. Don't place a
 * menu next to the bar yourself: it would anchor to the whole bar and open at
 * the left edge.
 */
@Composable
fun DnTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actionIcon: ImageVector? = DnIcons.More,
    actionDescription: String? = null,
    onAction: (() -> Unit)? = null,
    menuExpanded: Boolean = false,
    onMenuDismiss: () -> Unit = {},
    actionText: String? = null,
    menu: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val strings = LocalStrings.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            DnGlassIconButton(DnIcons.ArrowLeft, strings.back, onBack)
        } else {
            Box(Modifier.size(44.dp))
        }
        Text(
            text = title,
            modifier = if (actionText != null) Modifier.weight(1f) else Modifier,
            textAlign = if (actionText != null) TextAlign.Center else null,
            style = DnTheme.typography.title,
            color = DnTheme.colors.textPrimary,
        )
        if (actionText != null && onAction != null) {
            Box(
                Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    .dnPressable(shape = DnPillShape, onClick = onAction)
                    .dnGlass(shape = DnPillShape)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(actionText, style = DnTheme.typography.label, color = DnTheme.colors.textPrimary)
            }
        } else if (actionIcon != null && onAction != null) {
            Box {
                DnGlassIconButton(actionIcon, actionDescription, onAction)
                if (menu != null) {
                    DnDropdownMenu(expanded = menuExpanded, onDismissRequest = onMenuDismiss, content = menu)
                }
            }
        } else {
            Box(Modifier.size(44.dp))
        }
    }
}

/**
 * Filter and navigation chip. The selected state is high-contrast neutral,
 * not the accent — a selected filter is a state, not an action, and the
 * accent budget is reserved for things that do something.
 */
@Composable
fun DnChip(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = DnTheme.colors
    Row(
        modifier
            .dnPressable(shape = DnPillShape, onClick = onClick)
            .background(if (selected) c.inverse else c.surface2, DnPillShape)
            .border(1.dp, if (selected) c.inverse else c.strokeSubtle, DnPillShape)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(
            text = label,
            style = DnTheme.typography.captionStrong,
            color = if (selected) c.textInverse else c.textSecondary,
        )
        trailing?.invoke()
    }
}

/** Two-state segmented control, used for peer lists that share a layout. */
@Composable
fun DnSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    counts: List<String?> = emptyList(),
    track: Color = DnTheme.colors.surface2,
    /** Relative tab widths; equal when empty. */
    weights: List<Float> = emptyList(),
    tabPadding: Dp = 11.dp,
) {
    val c = DnTheme.colors
    Row(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(track, RoundedCornerShape(24.dp))
            .border(1.dp, c.strokeSubtle, RoundedCornerShape(24.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selectedIndex
            Row(
                Modifier
                    .weight(weights.getOrElse(i) { 1f })
                    .semantics { selected = on }
                    .dnPressable(shape = RoundedCornerShape(20.dp), onClick = { onSelect(i) })
                    .background(if (on) c.inverse else Color.Transparent, RoundedCornerShape(20.dp))
                    .padding(vertical = tabPadding),
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = DnTheme.typography.captionStrong,
                    color = if (on) c.textInverse else c.textSecondary,
                )
                counts.getOrNull(i)?.let {
                    Text(
                        text = it,
                        style = DnTheme.typography.label,
                        color = if (on) c.textInverse else c.textTertiary,
                    )
                }
            }
        }
    }
}

/**
 * Stand-in for imagery the backend does not deliver yet.
 *
 * Deliberately framed and dashed rather than a flat block: it reserves the
 * real amount of space so the layout can be judged, while staying obviously
 * unfinished so nobody mistakes it for a design decision.
 */
@Composable
fun DnImagePlaceholder(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    label: String? = null,
) {
    val c = DnTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier
            .clip(shape)
            .background(c.surface2, shape)
            .drawBehind {
                drawRoundRect(
                    color = c.strokeStrong,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                        ),
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx()),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = DnIcons.Image,
                contentDescription = null,
                tint = c.textTertiary,
                modifier = Modifier.size(24.dp),
            )
            if (label != null) {
                Text(label, style = DnTheme.typography.label, color = c.textTertiary)
            }
        }
    }
}

/** Primary action. The only place the lime fill is allowed to dominate. */
@Composable
fun DnPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: ImageVector? = null,
    shape: androidx.compose.ui.graphics.Shape = DnPillShape,
    disabledContainer: Color = DnTheme.colors.surface3,
    disabledContent: Color = DnTheme.colors.textTertiary,
) {
    val c = DnTheme.colors
    Row(
        modifier
            .dnPressable(enabled = enabled, shape = shape, onClick = onClick)
            .background(if (enabled) c.lime else disabledContainer, shape)
            .padding(vertical = 16.dp, horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.let {
            Icon(it, null, tint = if (enabled) c.onLime else c.textTertiary, modifier = Modifier.size(18.dp))
        }
        Text(
            text = label,
            style = DnTheme.typography.bodyStrong,
            color = if (enabled) c.onLime else disabledContent,
        )
    }
}

/** Secondary / destructive action, tinted rather than solid so it yields. */
@Composable
fun DnTintedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = DnTheme.colors.red,
    container: Color = DnTheme.colors.redDim,
    /** Sits left of the label. Face ID is found by its mark, not by its word. */
    icon: ImageVector? = null,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = DnPillShape,
    showBorder: Boolean = true,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    /** Differs from [tint] on the neutral secondary button. */
    borderColor: Color = tint,
    contentPadding: PaddingValues = PaddingValues(vertical = 16.dp, horizontal = 24.dp),
) {
    Row(
        modifier
            .dnPressable(enabled = enabled, shape = shape, onClick = onClick)
            .background(container, shape)
            .then(if (showBorder) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, null, tint = tint, modifier = Modifier.size(iconSize)) }
        Text(label, style = DnTheme.typography.bodyStrong, color = tint)
    }
}

/** Convenience for rows that need a flexible gap. */
@Composable
fun RowScope.DnSpacer() = Box(Modifier.weight(1f))

/** Labelled text field used across the auth and profile forms. */
@Composable
fun DnTextField(
    label: String?,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leading: ImageVector? = null,
    trailing: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null,
    isPassword: Boolean = false,
    keyboardType: androidx.compose.ui.text.input.KeyboardType =
        androidx.compose.ui.text.input.KeyboardType.Text,
    isError: Boolean = false,
    imeAction: androidx.compose.ui.text.input.ImeAction =
        androidx.compose.ui.text.input.ImeAction.Next,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions =
        androidx.compose.foundation.text.KeyboardActions.Default,
    maxLines: Int = 1,
    /** Sits right of the label, e.g. a 필수 badge on a form whose fields come from the server. */
    labelTrailing: (@Composable () -> Unit)? = null,
    /** Sits inside the field before the text, e.g. a tappable dial-code prefix. Wins over [leading]. */
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val strings = LocalStrings.current
    val c = DnTheme.colors
    // A password field owns its own reveal state: every caller wants the same
    // behaviour, and leaving it to them produced an eye icon that did nothing.
    var revealed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(modifier) {
        // A null label is for a field whose purpose its container already
        // states, e.g. the search box of a picker dialog.
        if (label != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(label, style = DnTheme.typography.label, color = c.textTertiary)
                labelTrailing?.invoke()
            }
            androidx.compose.foundation.layout.Spacer(Modifier.size(7.dp))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.surface2, RoundedCornerShape(18.dp))
                // The red outline is what you notice without reading. The
                // message underneath says what to do about it, and the two
                // always appear together — colour alone is not a signal.
                .border(
                    width = if (isError) 1.5.dp else 1.dp,
                    color = if (isError) c.red else c.strokeSubtle,
                    shape = RoundedCornerShape(18.dp),
                )
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else {
                leading?.let { Icon(it, null, tint = c.textTertiary, modifier = Modifier.size(18.dp)) }
            }
            Box(Modifier.weight(1f)) {
                // Driven by a TextFieldValue rather than a raw String so that a
                // caller which reformats what it is handed — the birth date
                // inserts the dots — keeps the caret at the end. With a String
                // the old caret offset survives the reformat and lands *before*
                // the digit just typed, so the next one is inserted ahead of it
                // and the digits transpose ("198712" becomes "198721").
                // For a field that does not transform its input this is inert:
                // the texts match, nothing resyncs, and mid-string edits keep
                // the caret exactly where the user put it.
                var field by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(
                        androidx.compose.ui.text.input.TextFieldValue(
                            text = value,
                            selection = androidx.compose.ui.text.TextRange(value.length),
                        ),
                    )
                }
                if (field.text != value) {
                    field = androidx.compose.ui.text.input.TextFieldValue(
                        text = value,
                        selection = androidx.compose.ui.text.TextRange(value.length),
                    )
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = field,
                    onValueChange = {
                        field = it
                        onValueChange(it.text)
                    },
                    singleLine = maxLines == 1,
                    maxLines = maxLines,
                    textStyle = DnTheme.typography.captionStrong.copy(color = c.textPrimary),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(c.lime),
                    visualTransformation = if (isPassword && !revealed) {
                        androidx.compose.ui.text.input.PasswordVisualTransformation()
                    } else {
                        androidx.compose.ui.text.input.VisualTransformation.None
                    },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = imeAction,
                    ),
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (value.isEmpty() && placeholder != null) {
                    Text(placeholder, style = DnTheme.typography.captionStrong, color = c.textTertiary)
                }
            }
            // The icon itself stays 18 dp and the tap target around it is 44 dp, so
            // it clears the minimum touch size. The two are nested rather than one
            // box: a bare 44 dp target sits in the Row and *drives its height*, so
            // every field carrying a trailing icon stood ~26 dp taller than its
            // neighbours — the password field next to the e-mail field on the login
            // screen was where that showed (#213). requiredSize ignores the 18 dp
            // slot it is measured in, which keeps the target big and the row short.
            val onTrailing = when {
                isPassword -> ({ revealed = !revealed })
                else -> onTrailingClick
            }
            trailing?.let {
                val glyph = if (isPassword && revealed) DnIcons.EyeOff else it
                Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .requiredSize(44.dp)
                            .then(
                                if (onTrailing != null) {
                                    Modifier.dnPressable(
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                        onClick = onTrailing,
                                    )
                                } else {
                                    Modifier.clip(androidx.compose.foundation.shape.CircleShape)
                                }
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            glyph,
                            contentDescription = if (isPassword) {
                                if (revealed) strings.hidePassword else strings.showPassword
                            } else {
                                null
                            },
                            tint = if (isPassword && revealed) c.textPrimary else c.textTertiary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

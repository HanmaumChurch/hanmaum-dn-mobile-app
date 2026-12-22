package com.hanmaum.dn.mobile.core.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal object ProfileLayout {
    val cardShape = RoundedCornerShape(22.dp)
    val inset = 20.dp
    val avatarSize = 92.dp
    val nameGap = 12.dp
    val roleGap = 6.dp
    val rolePadding = 5.dp
    private val cardMinHeight = 96.dp
    private val cardHeight = 128.dp
    val cardGap = 14.dp
    val identityGap = 28.dp
    val cardEnd = 15.dp
    val stroke = 1.dp
    val arrowCircle = 30.dp
    val arrowIcon = 18.dp
    val logoutMinWidth = 120.dp
    val logoutMinHeight = 48.dp
    val logoutPadding = 12.dp

    // Reserve room for the member header and logout. Larger text can still expand the scroll content.
    fun cardMinHeight(available: Dp, nameHeight: Dp, roleHeight: Dp?): Dp {
        val role = if (roleHeight == null) 0.dp else roleGap + roleHeight + rolePadding * 2
        val header = inset + avatarSize + nameGap + nameHeight + role + identityGap
        val remaining = available - header - cardGap * 2 - AppSpacing.lg - logoutMinHeight
        return (remaining / 3).coerceIn(cardMinHeight, cardHeight)
    }
}

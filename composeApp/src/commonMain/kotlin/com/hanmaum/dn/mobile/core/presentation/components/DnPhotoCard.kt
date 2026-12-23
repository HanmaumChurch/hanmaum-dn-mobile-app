package com.hanmaum.dn.mobile.core.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.DnPillShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.PhotoCardLayout
import com.hanmaum.dn.mobile.core.presentation.theme.ProfileLayout
import com.hanmaum.dn.mobile.core.presentation.theme.fullLine
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val MutedPhoto = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.1f) })

/** Surface colour on the left for the copy, the photo showing through on the right. */
@Composable
internal fun rememberPhotoFade(): Brush {
    val surface = DnTheme.colors.surface
    return remember(surface) {
        Brush.horizontalGradient(
            0f to surface.copy(alpha = .99f),
            .33f to surface.copy(alpha = .94f),
            .56f to surface.copy(alpha = .83f),
            .78f to surface.copy(alpha = .16f),
            1f to surface.copy(alpha = .04f),
        )
    }
}

/**
 * A card with its copy on the left and a photo fading in on the right.
 *
 * Grows with its text, so larger font scales never cut anything off. Without [onClick] it has
 * no arrow and no action, for screen readers too. [imageUrl] covers [photo] once it has loaded;
 * with neither, the plain surface keeps the text readable.
 */
@Composable
internal fun DnPhotoCard(
    title: String,
    description: String?,
    minHeight: Dp,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    photo: DrawableResource? = null,
    imageUrl: String? = null,
    photoAlpha: Float = 1f,
    /** Drains most of the photo's colour, for a card that is not available yet. */
    muted: Boolean = false,
    /** Colour of the description and the arrow. */
    ink: Color = DnTheme.colors.textPrimary,
    titleGap: Dp = PhotoCardLayout.copyGap,
    top: Dp = PhotoCardLayout.top,
    bottom: Dp = PhotoCardLayout.bottom,
    footer: (@Composable () -> Unit)? = null,
) {
    val c = DnTheme.colors
    val action = if (onClick != null) {
        Modifier.dnPressable(shape = PhotoCardLayout.shape, onClick = onClick)
    } else {
        Modifier.clip(PhotoCardLayout.shape).semantics(mergeDescendants = true) {}
    }
    Box(modifier.fillMaxWidth().then(action).background(c.surface)) {
        Box(Modifier.matchParentSize().alpha(photoAlpha)) {
            photo?.let {
                Image(
                    painterResource(it), null, Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    colorFilter = if (muted) MutedPhoto else null,
                )
            }
            imageUrl?.let {
                AsyncImage(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            }
            Box(Modifier.matchParentSize().background(rememberPhotoFade()))
        }
        Column(
            Modifier.fillMaxWidth(PhotoCardLayout.COPY_FRACTION)
                .heightIn(min = minHeight)
                .padding(start = PhotoCardLayout.inset, top = top, bottom = bottom),
            verticalArrangement = if (footer == null) {
                Arrangement.spacedBy(titleGap, Alignment.CenterVertically)
            } else {
                FooterArrangement(titleGap)
            },
        ) {
            Text(title, style = DnTheme.typography.title.fullLine(), color = c.textPrimary)
            description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = DnTheme.typography.body.fullLine(), color = ink)
            }
            footer?.let { Box { it() } }
        }
        if (onClick != null) {
            Box(
                Modifier.align(Alignment.CenterEnd).padding(end = PhotoCardLayout.arrowEnd)
                    .size(ProfileLayout.arrowCircle)
                    .background(c.surface.copy(alpha = .88f), DnPillShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(DnIcons.ChevronRight, null, Modifier.size(ProfileLayout.arrowIcon), tint = ink)
            }
        }
    }
}

/**
 * Title on top, footer at the bottom, copy [gap] below the title. Longer copy first moves up
 * towards the title; only then does the card grow.
 */
private class FooterArrangement(private val gap: Dp) : Arrangement.Vertical {
    override val spacing = PhotoCardLayout.tightGap

    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        if (sizes.isEmpty()) return
        val last = sizes.lastIndex
        outPositions[last] = totalSize - sizes[last]
        outPositions[0] = 0
        if (last == 2) {
            val wanted = sizes[0] + gap.roundToPx()
            val lowest = outPositions[last] - PhotoCardLayout.footerGap.roundToPx() - sizes[1]
            outPositions[1] = minOf(wanted, lowest).coerceAtLeast(sizes[0] + spacing.roundToPx())
        }
    }
}

/** Status pill of the list cards: 신청 가능, 마감, Coming soon. */
@Composable
internal fun DnStatusPill(label: String, container: Color, ink: Color, modifier: Modifier = Modifier) {
    Text(
        label,
        modifier.background(container, DnPillShape)
            .padding(horizontal = PhotoCardLayout.pillHorizontal, vertical = PhotoCardLayout.pillVertical),
        style = DnTheme.typography.captionStrong.fullLine(),
        color = ink,
    )
}

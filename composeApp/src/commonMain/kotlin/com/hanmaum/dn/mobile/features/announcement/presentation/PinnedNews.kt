package com.hanmaum.dn.mobile.features.announcement.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.style.TextOverflow
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.dnPressable
import com.hanmaum.dn.mobile.core.presentation.theme.*
import com.hanmaum.dn.mobile.features.announcement.domain.model.Announcement
import hanmaumdnapp.composeapp.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal data class AnnouncementStyle(val background: Color, val ink: Color, val symbol: DrawableResource?)

internal fun DnColors.announcementStyle(category: String) = when (category) {
    "RELEASE_NOTE" -> AnnouncementStyle(violetDim, violet, Res.drawable.release_note)
    "NOTICE" -> AnnouncementStyle(blueDim, blue, Res.drawable.home_notice)
    "MINISTRY" -> AnnouncementStyle(limeDim, limeInk, Res.drawable.home_ministry)
    "EVENT" -> AnnouncementStyle(amberDim, amber, Res.drawable.home_event)
    else -> AnnouncementStyle(surface2, textSecondary, null)
}

@Composable
internal fun CategoryPill(item: Announcement) {
    CategoryLabel(item.category, item.categoryLabel(LocalStrings.current))
}

@Composable
internal fun CategoryLabel(code: String, label: String, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    val style = DnTheme.colors.announcementStyle(code)
    val action = if (onClick == null) Modifier else Modifier
        .dnPressable(shape = DnPillShape, onClick = onClick)
        .heightIn(min = AppSize.touchTarget)
    Row(
        action.background(style.background, DnPillShape)
            .then(if (selected) Modifier.border(HomeLayout.outline, style.ink, DnPillShape) else Modifier)
            .padding(horizontal = HomeLayout.gap, vertical = AppSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(HomeLayout.smallGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        style.symbol?.let { Icon(painterResource(it), null, Modifier.size(HomeLayout.icon), tint = style.ink) }
        Text(label, style = DnTheme.typography.captionStrong, color = style.ink)
    }
}

@Composable
internal fun PinnedNewsHeading(onViewAll: () -> Unit) {
    val strings = LocalStrings.current
    val c = DnTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(strings.homePinned, Modifier.weight(1f), style = DnTheme.typography.headline, color = c.textPrimary)
        Box(
            Modifier.dnPressable(shape = DnPillShape, onClick = onViewAll).sizeIn(
                minHeight = AppSize.touchTarget, minWidth = AppSize.touchTarget,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(strings.homeAllNews, style = DnTheme.typography.caption, color = c.textSecondary)
        }
    }
}

/** Start on the first pin with virtual pages available in both directions. */
internal class PinnedPages(private val size: Int) {
    val pageCount = if (size > 1) Int.MAX_VALUE else size
    val initialPage = if (size > 1) (pageCount / 2 / size) * size else 0

    fun index(page: Int): Int = page % size
}

@Composable
internal fun ColumnScope.PinnedNews(items: List<Announcement>, onClick: (String) -> Unit, compact: Boolean) {
    val c = DnTheme.colors
    if (items.isEmpty()) return
    val pages = PinnedPages(items.size)
    val pager = key(items.map { it.id }) {
        rememberPagerState(initialPage = pages.initialPage) { pages.pageCount }
    }
    // Size the pager independently of the visible title so swipes never move the checks.
    val cardHeight = if (compact) HomeLayout.compactCardHeight else HomeLayout.cardHeight
    HorizontalPager(
        state = pager,
        modifier = Modifier.weight(1f, fill = false).height(cardHeight + HomeLayout.pinnedCardExtraHeight),
        pageSpacing = HomeLayout.gap,
    ) { page ->
        val item = items[pages.index(page)]
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxHeight < HomeLayout.compactCardHeight) {
                val style = c.announcementStyle(item.category)
                Box(
                    Modifier.fillMaxSize().background(style.background, HomeLayout.card)
                        .dnPressable(shape = HomeLayout.card) { onClick(item.id) }
                        .padding(horizontal = AppSpacing.md),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(item.title, style = DnTheme.typography.bodyStrong, color = c.textPrimary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            } else {
                AnnouncementCard(item, modifier = Modifier.fillMaxSize(), compact = maxHeight < HomeLayout.cardHeight) { onClick(item.id) }
            }
        }
    }
    if (items.size > 1) {
        Row(
            Modifier.fillMaxWidth().padding(top = AppSpacing.sm, bottom = HomeLayout.gap),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(items.size) { index ->
                val selected = index == pages.index(pager.currentPage)
                Box(Modifier.weight(1f, fill = false).width(AppSize.touchTarget), contentAlignment = Alignment.Center) {
                    Box(Modifier.height(HomeLayout.dot)
                        .width(if (selected) HomeLayout.selectedDot else HomeLayout.dot)
                        .background(if (selected) c.blue else c.strokeStrong, DnPillShape))
                }
            }
        }
    } else {
        Spacer(Modifier.height(AppSpacing.md))
    }
}

@Composable
internal fun AnnouncementCard(
    item: Announcement,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val style = c.announcementStyle(item.category)
    Box(
        modifier.fillMaxWidth().heightIn(min = HomeLayout.cardHeight)
            .clip(HomeLayout.card).background(style.background)
            .dnPressable(shape = HomeLayout.card, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        // The Figma exports of the three outer rings are clipped at the card edge.
        style.symbol?.let { symbol ->
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                Image(
                    painterResource(Res.drawable.home_rings), null,
                    Modifier.width(HomeLayout.ringsWidth).height(HomeLayout.cardHeight),
                    colorFilter = ColorFilter.tint(style.ink),
                )
                Icon(painterResource(symbol), null,
                    Modifier.padding(end = HomeLayout.symbolEnd).size(HomeLayout.symbol), tint = style.ink)
            }
        }
        Column(
            Modifier.padding(start = HomeLayout.copyInset, end = HomeLayout.artworkInset)
                .padding(vertical = if (compact) AppSpacing.xs else AppSpacing.sm),
            verticalArrangement = if (compact) Arrangement.Top else Arrangement.spacedBy(AppSpacing.xs),
        ) {
            Text(item.categoryLabel(strings), style = DnTheme.typography.captionStrong, color = style.ink)
            Text(item.title, style = DnTheme.typography.title, color = c.textPrimary,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            item.homeContact(strings)?.let { Text(it, style = DnTheme.typography.caption, color = c.textSecondary) }
        }
    }
}

package com.hanmaum.dn.mobile.core.presentation.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp

/**
 * Keeps the whole line height around the text, as Figma does. Compose trims the first and last
 * line by default, which would pull every measured gap below a few dp too tight.
 */
internal fun TextStyle.fullLine(): TextStyle = copy(
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** Measurements of the photo cards on 소개, 사역 and 양육, read from the Figma frames. */
internal object PhotoCardLayout {
    val shape = ProfileLayout.cardShape
    val inset = 20.dp

    /** 소개 and 양육 cards. */
    val height = 166.dp
    val top = 16.dp
    val bottom = 20.dp
    val copyGap = 12.dp

    /** Three lines of copy move up towards the title instead of growing the card. */
    val tightGap = 5.dp
    val footerGap = 7.dp

    /** The 사역 entry on 소개: no footer, copy centred slightly above the middle. */
    val entryBottom = 22.dp
    val entryGap = 14.dp

    /** 사역 team cards. */
    val teamHeight = 136.dp
    val teamTop = 14.dp
    val teamBottom = 16.dp
    val teamCopyGap = 7.dp
    val teamGap = 12.dp
    val teamListTop = 6.dp

    val listGap = 14.dp
    val filterGap = 6.dp
    val filterTabPadding = 10.5.dp
    val statusGap = 12.dp
    val arrowEnd = 14.dp

    /** Tab widths of 전체, 신청 가능 and 신청 마감. */
    val filterWeights = listOf(96f, 116f, 125f)

    /** Text stays on the opaque side of the fade. */
    const val COPY_FRACTION = .64f

    /** A closed course steps back behind the ones that can still be applied for. */
    const val CLOSED_PHOTO_ALPHA = .82f

    val pillHorizontal = 14.dp
    val pillVertical = 4.dp
}

/** Measurements of the 단기 사역 rows, read from the Figma frames. */
internal object ServeCardLayout {
    val shape = ProfileLayout.cardShape
    val inset = 18.dp
    val top = 11.dp
    val bottom = 27.dp
    val badgeRow = 26.dp
    val timeTop = 3.dp
    val titleGap = 5.dp
    val metaGap = 23.dp
    val cardGap = 12.dp
    val dayGap = 21.dp
    val dayTitleGap = 22.dp
    val weekdayGap = 10.dp
    val icon = 16.dp
    val iconGap = 6.dp
    val iconDrop = 1.dp
    val chevron = 17.dp
    val chevronDrop = 5.5.dp
    val stroke = 1.dp

    /** Fixed split, so the counts line up from row to row. */
    const val PLACE_WEIGHT = .7f
    const val COUNT_WEIGHT = .3f
}

package com.hanmaum.dn.mobile.core.presentation.theme

import androidx.compose.ui.unit.dp

/** Measurements of the photo cards on 소개, 사역 and 양육, from the final design exports. */
internal object PhotoCardLayout {
    val shape = ProfileLayout.cardShape
    val inset = 20.dp

    /** 소개 and 양육 cards. */
    val height = 166.dp

    /** 사역 team cards. */
    val teamHeight = 136.dp
    val top = 17.dp
    val bottom = 19.dp
    val teamBottom = 15.dp
    val copyGap = 15.dp
    val footerGap = 6.dp
    val statusGap = 12.dp
    val listGap = 14.dp
    val teamGap = 12.dp

    /** Text stays on the opaque side of the fade. */
    const val COPY_FRACTION = .63f

    /** A closed course steps back behind the ones that can still be applied for. */
    const val CLOSED_PHOTO_ALPHA = .82f

    val pillHorizontal = 14.dp
    val pillVertical = 5.dp
}

/** Measurements of the 단기 사역 rows. */
internal object ServeCardLayout {
    val shape = ProfileLayout.cardShape
    val inset = 18.dp
    val top = 10.dp
    val bottom = 28.dp
    val badgeRow = 26.dp
    val titleGap = 8.dp
    val metaGap = 25.dp
    val cardGap = 12.dp
    val dayGap = 21.dp
    val dayTitleGap = 22.dp
    val weekdayGap = 10.dp
    val icon = 16.dp
    val iconGap = 6.dp
    val chevron = 17.dp
    val stroke = 1.dp

    /** Fixed split, so the counts line up from row to row. */
    const val PLACE_WEIGHT = .7f
    const val COUNT_WEIGHT = .3f
}

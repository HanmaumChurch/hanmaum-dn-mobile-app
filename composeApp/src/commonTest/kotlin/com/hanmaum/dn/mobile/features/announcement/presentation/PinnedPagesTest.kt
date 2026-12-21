package com.hanmaum.dn.mobile.features.announcement.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

class PinnedPagesTest {
    @Test
    fun swipingAcrossEitherEndRepeatsThePinsInOrder() {
        for (size in listOf(2, 3, 5)) {
            val pages = PinnedPages(size)
            val first = pages.initialPage
            val range = first - size..first + size * 2
            val expected = List(3) { (0 until size).toList() }.flatten() + 0
            assertEquals(expected, range.filter { it in 0 until pages.pageCount }.map(pages::index))
        }
    }

    @Test
    fun aSinglePinHasNoExtraPages() {
        val pages = PinnedPages(1)
        assertEquals(1, pages.pageCount)
        assertEquals(0, pages.initialPage)
        assertEquals(0, pages.index(0))
    }
}

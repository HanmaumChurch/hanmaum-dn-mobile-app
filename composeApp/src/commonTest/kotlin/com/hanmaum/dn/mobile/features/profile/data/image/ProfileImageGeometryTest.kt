package com.hanmaum.dn.mobile.features.profile.data.image

import com.hanmaum.dn.mobile.features.profile.domain.PhotoCrop
import com.hanmaum.dn.mobile.features.profile.domain.CropSquare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileImageGeometryTest {

    @Test
    fun theCropIsTheCentredSquare() {
        assertEquals(CropSquare(left = 200, top = 0, size = 800), PhotoCrop(1200, 800).square())
        assertEquals(CropSquare(left = 0, top = 150, size = 600), PhotoCrop(600, 900).square())
        assertEquals(CropSquare(left = 0, top = 0, size = 512), PhotoCrop(512, 512).square())
    }

    @Test
    fun zoomAnchorsTheFocalPointAndCannotRevealEmptyEdges() {
        val crop = PhotoCrop(1200, 800)
        val pinched = crop.transform(0.25f, 0f, 0f, 0f, 2f)
        assertEquals(CropSquare(500, 200, 400), pinched.square())
        val limit = pinched.transform(0f, 0f, -100f, 100f, 99f)
        assertEquals(CropSquare(1040, 0, 160), limit.square())
        assertEquals(CropSquare(400, 0, 800), limit.transform(0f, 0f, 0f, 0f, 0.01f).square())
        val portrait = PhotoCrop(301, 713).transform(0f, 0f, 50f, -50f, 5f)
        assertEquals(CropSquare(0, 653, 60), portrait.square())
    }

    @Test
    fun decodeSizeJustCoversTheEdgeOnTheShortSide() {
        assertEquals(768 to 512, boundedDecodeSize(3000, 2000, 512))
        assertEquals(512 to 683, boundedDecodeSize(3000, 4000, 512))
    }

    @Test
    fun aSmallImageIsNotEnlargedByTheDecoder() {
        assertEquals(300 to 200, boundedDecodeSize(300, 200, 512))
    }

    @Test
    fun aPanoramaIsCappedOnTheLongEdge() {
        val (w, h) = boundedDecodeSize(40_000, 2_000, 512)
        assertEquals(MAX_DECODE_EDGE, w)
        assertEquals(205, h)
        assertEquals(MAX_DECODE_EDGE, boundedMaxPixelSize(40_000, 2_000, 512))
    }

    @Test
    fun sampleSizeKeepsTheShortSideAtLeastTheEdge() {
        assertEquals(1, sampleSizeFor(800, 600, 512))
        assertEquals(4, sampleSizeFor(4032, 3024, 512))
        assertTrue(3024 / sampleSizeFor(4032, 3024, 512) >= 512)
        assertEquals(1, sampleSizeFor(100, 100, 512))
    }
}

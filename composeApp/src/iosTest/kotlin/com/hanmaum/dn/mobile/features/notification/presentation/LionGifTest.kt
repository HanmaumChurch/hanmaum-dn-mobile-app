package com.hanmaum.dn.mobile.features.notification.presentation

import hanmaumdnapp.composeapp.generated.resources.Res
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class LionGifTest {
    @Test
    fun bundledLionsAnimateOnTransparentCanvas() = runTest {
        for (error in NotificationError.entries) {
            val gif = decodeLionGif(Res.readBytes("files/notification/${error.asset}.gif"))
            try {
                fun pixelsAt(time: Int): IntArray {
                    val frame = gif.frameAt(time)
                    return IntArray(frame.width * frame.height).also { frame.readPixels(it) }
                }
                val start = pixelsAt(0)
                assertEquals(0, start.first() ushr 24)
                assertFalse(start.contentEquals(pixelsAt(gif.durationMillis / 2)))
            } finally {
                gif.close()
            }
        }
    }
}

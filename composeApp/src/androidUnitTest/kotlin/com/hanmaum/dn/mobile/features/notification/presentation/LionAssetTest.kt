package com.hanmaum.dn.mobile.features.notification.presentation

import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LionAssetTest {
    @Test
    fun everyLionHasTransparentFramesAtThePlaybackRate() {
        val root = listOf(File("src"), File("composeApp/src")).first { it.isDirectory }
        for (error in NotificationError.entries) {
            val file = File(root, "commonMain/composeResources/files/notification/${error.asset}.gif")
            ImageIO.createImageInputStream(file).use { input ->
                val reader = ImageIO.getImageReaders(input).next()
                try {
                    reader.input = input
                    val count = reader.getNumImages(true)
                    assertTrue(count > 1)
                    for (index in 0 until count) {
                        val metadata = reader.getImageMetadata(index)
                        val tree = metadata.getAsTree(metadata.nativeMetadataFormatName)
                        val control = (0 until tree.childNodes.length)
                            .map { tree.childNodes.item(it) }.first { it.nodeName == "GraphicControlExtension" }
                        assertEquals(FRAME_MILLIS, control.attributes.getNamedItem("delayTime").nodeValue.toInt() * 10)
                    }
                    assertEquals(0, reader.read(0).getRGB(0, 0) ushr 24)
                } finally {
                    reader.dispose()
                }
            }
        }
    }
}

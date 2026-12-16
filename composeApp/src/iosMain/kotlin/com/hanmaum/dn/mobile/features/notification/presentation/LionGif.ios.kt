package com.hanmaum.dn.mobile.features.notification.presentation

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.impl.use

internal actual fun decodeLionGif(bytes: ByteArray): LionGif {
    val codec = Data.makeFromBytes(bytes).use { Codec.makeFromData(it) }
    val pixels = Bitmap().apply { allocPixels(codec.imageInfo) }
    val image = pixels.asComposeImageBitmap()
    return object : LionGif {
        override val durationMillis = codec.frameCount * FRAME_MILLIS

        override fun frameAt(millis: Int): ImageBitmap {
            codec.readPixels(pixels, millis / FRAME_MILLIS)
            pixels.notifyPixelsChanged()
            return image
        }

        override fun close() {
            pixels.close()
            codec.close()
        }
    }
}

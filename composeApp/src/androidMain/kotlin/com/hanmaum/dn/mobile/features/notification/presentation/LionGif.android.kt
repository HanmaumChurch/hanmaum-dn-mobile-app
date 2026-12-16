@file:Suppress("DEPRECATION") // Movie also supports API 24–27, before AnimatedImageDrawable.

package com.hanmaum.dn.mobile.features.notification.presentation

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

internal actual fun decodeLionGif(bytes: ByteArray): LionGif {
    val movie = Movie.decodeByteArray(bytes, 0, bytes.size)
    val pixels = Bitmap.createBitmap(movie.width(), movie.height(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(pixels)
    val image = pixels.asImageBitmap()
    return object : LionGif {
        override val durationMillis = movie.duration()

        override fun frameAt(millis: Int): ImageBitmap {
            pixels.eraseColor(Color.TRANSPARENT)
            movie.setTime(millis)
            movie.draw(canvas, 0f, 0f)
            return image
        }

        override fun close() = Unit // Android owns the bitmap until the last draw is complete.
    }
}

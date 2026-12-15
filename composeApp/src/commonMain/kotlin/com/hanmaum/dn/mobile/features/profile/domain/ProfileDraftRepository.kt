package com.hanmaum.dn.mobile.features.profile.domain

import com.hanmaum.dn.mobile.features.member.data.model.MemberResponse
import com.hanmaum.dn.mobile.features.member.domain.model.PreparedProfileImage
import kotlin.math.roundToInt

interface ProfileDraftRepository {
    suspend fun create(image: PreparedProfileImage, progress: (Long, Long?) -> Unit): Result<String>
    suspend fun confirm(id: String, square: CropSquare): Result<MemberResponse>
    suspend fun discard(id: String): Result<Unit>
}

data class CropSquare(val left: Int, val top: Int, val size: Int)

/** Coordinates in the upright draft, independent of screen size and density. */
data class PhotoCrop(
    val width: Int,
    val height: Int,
    val zoom: Float = 1f,
    val centerX: Float = width / 2f,
    val centerY: Float = height / 2f,
) {
    private val side get() = minOf(width, height) / zoom

    // Focal point and drag are fractions of the viewport, origin at its center.
    fun transform(focusX: Float, focusY: Float, dx: Float, dy: Float, factor: Float): PhotoCrop {
        val scale = (zoom * factor).coerceIn(1f, 5f)
        val next = minOf(width, height) / scale
        val radius = next / 2f
        return copy(
            zoom = scale,
            centerX = (centerX + focusX * (side - next) - dx * next).coerceIn(radius, width - radius),
            centerY = (centerY + focusY * (side - next) - dy * next).coerceIn(radius, height - radius),
        )
    }

    /** Preview and server share exactly the same integer rectangle. */
    fun square(): CropSquare {
        val size = side.roundToInt()
        return CropSquare(
            (centerX - size / 2f).roundToInt().coerceIn(0, width - size),
            (centerY - size / 2f).roundToInt().coerceIn(0, height - size),
            size,
        )
    }
}

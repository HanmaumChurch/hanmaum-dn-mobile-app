package com.hanmaum.dn.mobile.features.announcement.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Announcement(
    val id: String,
    val title: String,
    val body: String,
    val startAt: String,
    val endAt: String?,
    val isPinned: Boolean,
    val category: String,
    /** Cover image; null when the announcement has none. */
    val imageUrl: String? = null,
    /** Free-text place; null when the announcement names none. */
    val location: String? = null,
    val contact: String? = null,
    val tags: List<String> = emptyList(),
    val thumbnailUrl: String? = null,
    val imageVersion: String? = null,
) {
    fun coverUrl(detail: Boolean): String? =
        if (detail) imageUrl else thumbnailUrl ?: imageUrl

    // A card can decode the full URL at preview size when no thumbnail exists.
    fun coverMemoryKey(detail: Boolean): String? =
        coverCacheKey(detail)?.let { if (detail) "$it/detail" else it }

    fun coverCacheKey(detail: Boolean): String? = imageVersion?.let {
        val variant = if (detail || thumbnailUrl == null) "full" else "thumbnail"
        "announcement/$id/$it/$variant"
    }

    fun getAnnouncementCategoryColor(): Long {
        return when(category) {
            "MINISTRY" -> 0xFFE65100 // Orange
            "NOTICE"   -> 0xFFC62828 // Rot
            "EVENT"    -> 0xFF1565C0 // Blau
            else       -> 0xFF757575 // Grau
        }
    }
}


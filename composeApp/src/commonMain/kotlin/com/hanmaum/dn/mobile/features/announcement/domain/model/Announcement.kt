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
) {
    fun getAnnouncementCategoryColor(): Long {
        return when(category) {
            "MINISTRY" -> 0xFFE65100 // Orange
            "NOTICE"   -> 0xFFC62828 // Rot
            "EVENT"    -> 0xFF1565C0 // Blau
            else       -> 0xFF757575 // Grau
        }
    }
}


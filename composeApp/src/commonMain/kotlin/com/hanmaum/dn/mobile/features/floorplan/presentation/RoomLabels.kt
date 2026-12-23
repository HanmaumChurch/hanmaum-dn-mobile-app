package com.hanmaum.dn.mobile.features.floorplan.presentation

import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Point
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Room

internal const val PlanAspectRatio = 1.8f

private val roomNumber = Regex("""^(\d+-\d+)\s+(.+)$""")

internal fun splitRoomName(name: String): Pair<String?, String> {
    val match = roomNumber.matchEntire(name.trim()) ?: return null to name
    return match.groupValues[1] to match.groupValues[2]
}

// The floor plan API provides names and polygons, but no room type.
internal fun isStaircase(name: String): Boolean =
    name.trim() == KoStrings.stairs || name.trim().equals(EnStrings.stairs, ignoreCase = true)

internal fun mapLabel(name: String): String? {
    val (number, title) = splitRoomName(name)
    return number ?: title.takeUnless(::isStaircase)
}

internal fun directoryRooms(rooms: List<Room>): List<Room> =
    rooms.sortedWith(
        compareBy<Room> { isStaircase(it.name) }
            .thenBy { splitRoomName(it.name).first?.substringBefore('-')?.toIntOrNull() }
            .thenBy { splitRoomName(it.name).first?.substringAfter('-')?.toIntOrNull() }
            .thenBy { it.name }
    )

internal fun requiredPlanWidth(points: List<Point>, labelWidth: Float, labelHeight: Float): Float {
    if (points.isEmpty()) return 0f
    val width = points.maxOf { it.x } - points.minOf { it.x }
    val height = points.maxOf { it.y } - points.minOf { it.y }
    if (width <= 0f || height <= 0f) return 0f
    return maxOf(labelWidth / width, labelHeight * PlanAspectRatio / height)
}

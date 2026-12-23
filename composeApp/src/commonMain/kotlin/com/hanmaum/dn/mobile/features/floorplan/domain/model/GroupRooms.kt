package com.hanmaum.dn.mobile.features.floorplan.domain.model

import kotlinx.datetime.LocalDate

/** Where the 나눔 groups meet on [serviceDate]. Not [published] means nobody has announced it yet. */
data class GroupRooms(
    val serviceDate: LocalDate,
    val published: Boolean,
    val groups: List<GroupRoom>,
) {
    fun groupsIn(roomId: String): List<GroupRoom> = groups.filter { it.place?.roomId == roomId }
}

data class GroupRoom(
    val groupId: String,
    val division: String?,
    val name: String,
    /** Null when the group has no room this Sunday. */
    val place: GroupPlace?,
)

data class GroupPlace(
    val roomId: String,
    val roomName: String,
    val floorId: String,
    val floorName: String,
)

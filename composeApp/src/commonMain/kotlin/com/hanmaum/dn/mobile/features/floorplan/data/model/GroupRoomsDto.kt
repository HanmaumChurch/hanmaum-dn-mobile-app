package com.hanmaum.dn.mobile.features.floorplan.data.model

import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupPlace
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupRoom
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupRooms
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/** GET /group-rooms/current */
@Serializable
data class CurrentGroupRoomsDto(
    val serviceDate: LocalDate,
    val published: Boolean,
    val groups: List<GroupRoomDto>,
) {
    fun toDomain() = GroupRooms(serviceDate, published, groups.map { it.toDomain() })
}

@Serializable
data class GroupRoomDto(
    val groupId: String,
    val division: String? = null,
    val groupName: String,
    val room: GroupRoomLocationDto? = null,
) {
    fun toDomain() = GroupRoom(
        groupId = groupId,
        division = division?.takeIf { it.isNotBlank() },
        name = groupName,
        place = room?.let { GroupPlace(it.id, it.name, it.floorId, it.floorName) },
    )
}

@Serializable
data class GroupRoomLocationDto(
    val id: String,
    val name: String,
    val floorId: String,
    val floorName: String,
)

package com.hanmaum.dn.mobile.features.floorplan.presentation

import com.hanmaum.dn.mobile.features.floorplan.domain.model.Floor
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupRooms
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Room

sealed class FloorPlanUiState {
    data object Loading : FloorPlanUiState()
    data class Error(val message: String) : FloorPlanUiState()
    data class Success(
        val floors: List<Floor>,
        val selectedFloor: Floor,
        val rooms: List<Room>,
        val selectedRoom: Room?,
        val groupRooms: GroupRoomsUiState = GroupRoomsUiState.Loading,
    ) : FloorPlanUiState()
}

/** Loaded on its own: the map stays usable while the group rooms are missing. */
sealed interface GroupRoomsUiState {
    data object Loading : GroupRoomsUiState
    data object Failed : GroupRoomsUiState
    data class Loaded(val rooms: GroupRooms) : GroupRoomsUiState
}

package com.hanmaum.dn.mobile.features.floorplan.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Floor
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupPlace
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Room
import com.hanmaum.dn.mobile.features.floorplan.domain.repository.FloorPlanRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FloorPlanViewModel(
    private val repository: FloorPlanRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<FloorPlanUiState>(FloorPlanUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        loadFloors()
    }

    fun loadFloors() {
        viewModelScope.launch {
            try {
                val floors = repository.getFloors()
                if (floors.isEmpty()) {
                    _uiState.value = FloorPlanUiState.Error("No floor information is available.")
                    return@launch
                }
                val first = floors.first()
                val rooms = repository.getRooms(first.id)
                _uiState.value = FloorPlanUiState.Success(
                    floors = floors,
                    selectedFloor = first,
                    rooms = rooms,
                    selectedRoom = null,
                )
                loadGroupRooms()
            } catch (e: Exception) {
                _uiState.value = FloorPlanUiState.Error(e.message ?: "An unexpected error occurred.")
            }
        }
    }

    fun loadGroupRooms() {
        updateSuccess { it.copy(groupRooms = GroupRoomsUiState.Loading) }
        viewModelScope.launch {
            val loaded = repository.getGroupRooms()
                .fold({ GroupRoomsUiState.Loaded(it) }, { GroupRoomsUiState.Failed })
            updateSuccess { it.copy(groupRooms = loaded) }
        }
    }

    /** Shows [place] on the map, switching the floor when needed. */
    fun showOnMap(place: GroupPlace) {
        val current = _uiState.value as? FloorPlanUiState.Success ?: return
        val room = current.rooms.find { it.id == place.roomId }
        if (room != null) {
            selectRoom(room)
        } else {
            current.floors.find { it.id == place.floorId }?.let { selectFloor(it, thenRoomId = place.roomId) }
        }
    }

    private fun updateSuccess(change: (FloorPlanUiState.Success) -> FloorPlanUiState.Success) =
        _uiState.update { if (it is FloorPlanUiState.Success) change(it) else it }

    fun selectFloor(floor: Floor, thenRoomId: String? = null) {
        val current = _uiState.value as? FloorPlanUiState.Success ?: return
        _uiState.value = current.copy(selectedFloor = floor, rooms = emptyList(), selectedRoom = null)
        viewModelScope.launch {
            try {
                val rooms = repository.getRooms(floor.id)
                val latest = _uiState.value as? FloorPlanUiState.Success ?: return@launch
                if (latest.selectedFloor.id == floor.id) {
                    _uiState.value = latest.copy(rooms = rooms, selectedRoom = rooms.find { it.id == thenRoomId })
                }
            } catch (e: Exception) {
                _uiState.value = FloorPlanUiState.Error(e.message ?: "An unexpected error occurred.")
            }
        }
    }

    fun selectRoom(room: Room) {
        val current = _uiState.value as? FloorPlanUiState.Success ?: return
        _uiState.value = current.copy(selectedRoom = room)
    }

    fun clearSelectedRoom() {
        val current = _uiState.value as? FloorPlanUiState.Success ?: return
        _uiState.value = current.copy(selectedRoom = null)
    }
}

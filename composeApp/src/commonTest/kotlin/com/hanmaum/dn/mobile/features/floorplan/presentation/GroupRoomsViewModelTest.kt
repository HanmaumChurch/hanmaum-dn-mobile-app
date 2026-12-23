package com.hanmaum.dn.mobile.features.floorplan.presentation

import com.hanmaum.dn.mobile.core.i18n.EnStrings
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Floor
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupPlace
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupRoom
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupRooms
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Room
import com.hanmaum.dn.mobile.features.floorplan.domain.repository.FloorPlanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

private val dining = GroupPlace("r1", "3-2 식당", "f1", "1층")
private val choir = GroupPlace("r2", "2-2 성가대실", "f2", "2층")
private val plan = GroupRooms(
    LocalDate(2026, 12, 27),
    published = true,
    groups = listOf(
        GroupRoom("g1", "1진", "소망", dining),
        GroupRoom("g2", "1진", "믿음", dining),
        GroupRoom("g3", "2진", "사랑", choir),
        GroupRoom("g4", "2진", "은혜", null),
    ),
)

private class FakeFloorPlanRepository : FloorPlanRepository {
    var groupRooms: Result<GroupRooms> = Result.success(plan)
    override suspend fun getFloors() = listOf(Floor("f1", 1, "1층"), Floor("f2", 2, "2층"))
    override suspend fun getRooms(floorId: String) =
        listOf(dining, choir).filter { it.floorId == floorId }.map { Room(it.roomId, floorId, it.roomName, "", emptyList()) }
    override suspend fun getGroupRooms() = groupRooms
}

@OptIn(ExperimentalCoroutinesApi::class)
class GroupRoomsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeFloorPlanRepository()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val FloorPlanViewModel.success get() = assertIs<FloorPlanUiState.Success>(uiState.value)

    @Test
    fun aFailureKeepsTheMapAndRetryRecovers() = runTest(dispatcher) {
        repository.groupRooms = Result.failure(Exception("down"))
        val vm = FloorPlanViewModel(repository)
        advanceUntilIdle()
        assertEquals(GroupRoomsUiState.Failed, vm.success.groupRooms)
        assertEquals(listOf("r1"), vm.success.rooms.map { it.id })

        repository.groupRooms = Result.success(plan)
        vm.loadGroupRooms()
        assertEquals(GroupRoomsUiState.Loading, vm.success.groupRooms)
        advanceUntilIdle()
        assertEquals(GroupRoomsUiState.Loaded(plan), vm.success.groupRooms)
    }

    @Test
    fun aGroupOpensItsRoomOnTheRightFloor() = runTest(dispatcher) {
        val vm = FloorPlanViewModel(repository)
        advanceUntilIdle()

        vm.showOnMap(dining)
        assertEquals("r1", vm.success.selectedRoom?.id)

        vm.showOnMap(choir)
        advanceUntilIdle()
        assertEquals("f2", vm.success.selectedFloor.id)
        assertEquals("r2", vm.success.selectedRoom?.id)
        assertEquals(GroupRoomsUiState.Loaded(plan), vm.success.groupRooms)

        // Changing the floor by hand must not bring the old selection back.
        vm.selectFloor(vm.success.floors.first())
        advanceUntilIdle()
        assertNull(vm.success.selectedRoom)
    }

    @Test
    fun labelsNameEveryGroupInARoomAndMissingRooms() {
        assertEquals("소망, 믿음", roomGroupsLabel(KoStrings, plan, "r1"))
        assertEquals("배정 없음", roomGroupsLabel(KoStrings, plan, "r9"))
        assertEquals("배정 없음", placeLabel(KoStrings, null))
        assertEquals("1층 · 3-2 식당", placeLabel(KoStrings, dining))
        assertEquals("나눔 장소 · 12월 27일 (일)", groupRoomsHeading(KoStrings, plan))
        assertEquals("Small groups · Sun, Dec 27", groupRoomsHeading(EnStrings, plan))
        assertEquals("아직 공개된 배정표가 없어요", KoStrings.groupRoomsUnpublished)
    }
}

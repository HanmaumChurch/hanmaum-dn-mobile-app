package com.hanmaum.dn.mobile.features.floorplan.presentation

import com.hanmaum.dn.mobile.features.floorplan.domain.model.Point
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Room
import kotlin.test.Test
import kotlin.test.assertEquals

class RoomLabelTest {
    @Test
    fun separatesOnlyExplicitRoomNumbers() {
        assertEquals("1-1" to "대예배실", splitRoomName("1-1 대예배실"))
        assertEquals(null to "대예배실 2층", splitRoomName("대예배실 2층"))
        assertEquals(null to "4-2", splitRoomName("4-2"))
        assertEquals(null to "E1", splitRoomName("E1"))
    }

    @Test
    fun mapUsesNumberEvenWhenTheNameWouldFit() {
        assertEquals("1-1", mapLabel("1-1 대예배실"))
        assertEquals("3-1", mapLabel("3-1 카페테리아"))
        assertEquals("대예배실 2층", mapLabel("대예배실 2층"))
        assertEquals("4-2", mapLabel("4-2"))
        assertEquals(null, mapLabel("계단"))
        assertEquals(null, mapLabel("Stairs"))
    }

    @Test
    fun directoryPlacesUnnumberedHallFirstAndStairsLast() {
        val names = listOf("계단", "4-2 북카페", "2-10 Hall", "대예배실 2층", "2-2 성가대실", "2-1 비전홀")
        val rooms = names.map { Room(it, "2", it, "", emptyList()) }
        assertEquals(
            listOf("대예배실 2층", "2-1 비전홀", "2-2 성가대실", "2-10 Hall", "4-2 북카페", "계단"),
            directoryRooms(rooms).map { it.name },
        )
    }

    @Test
    fun shallowRoomExpandsPlanToFitLargeTextAtTheSameAspectRatio() {
        val points = listOf(Point(0f, 0f), Point(.5f, 0f), Point(.5f, .1f), Point(0f, .1f))
        assertEquals(540f, requiredPlanWidth(points, 40f, 30f), .01f)
    }

    @Test
    fun narrowRoomExpandsPlanToFitTheWholeNumber() {
        val points = listOf(Point(0f, 0f), Point(.1f, 0f), Point(.1f, .5f), Point(0f, .5f))
        assertEquals(400f, requiredPlanWidth(points, 40f, 30f), .01f)
    }

    @Test
    fun degenerateRoomsDoNotEnlargeTheMap() {
        assertEquals(0f, requiredPlanWidth(emptyList(), 40f, 30f))
        assertEquals(0f, requiredPlanWidth(listOf(Point(0f, 0f), Point(1f, 0f)), 40f, 30f))
    }
}

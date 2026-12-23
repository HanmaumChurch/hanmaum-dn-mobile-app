package com.hanmaum.dn.mobile.features.floorplan.presentation

import com.hanmaum.dn.mobile.features.floorplan.domain.model.Point
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Room
import kotlin.test.Test
import kotlin.test.assertEquals

class RoomLabelTest {
    @Test
    fun separatesOnlyExplicitRoomNumbers() {
        assertEquals("1-1" to "대예배실", splitRoomName("1-1 대예배실"))
        assertEquals("2-1" to "대예배실 2층", splitRoomName("2-1 대예배실 2층"))
        assertEquals(null to "2-6", splitRoomName("2-6"))
        assertEquals(null to "E1", splitRoomName("E1"))
    }

    @Test
    fun mapAndDirectoryUseTheSameNumbersOnBothFloors() {
        val floors = listOf(
            listOf("대예배실", "소예배실", "유아유치부실", "E1", "새가족실", "카페테리아", "부엌"),
            listOf("대예배실 2층", "비전홀", "성가대실", "O1", "O2 제자반교실", "북카페", "영접실"),
        )
        floors.forEachIndexed { index, titles ->
            val floor = (index + 1).toString()
            val names = titles.mapIndexed { i, title -> "$floor-${i + 1} $title" } + "계단"
            val rooms = names.reversed().map { Room(it, floor, it, "", emptyList()) }
            val directory = directoryRooms(rooms)
            assertEquals(names, directory.map { it.name })
            assertEquals((1..7).map { "$floor-$it" } + listOf(null), directory.map { mapLabel(it.name) })
            assertEquals(titles + "계단", directory.map { splitRoomName(it.name).second })
        }
    }

    @Test
    fun mapPreservesUnnumberedNamesAndUsesTreadsForStairs() {
        assertEquals("Hall", mapLabel("Hall"))
        assertEquals("2-6", mapLabel("2-6"))
        assertEquals(null, mapLabel("계단"))
        assertEquals(null, mapLabel("Stairs"))
    }

    @Test
    fun directoryOrdersNumbersNumericallyAndKeepsStairsLast() {
        val names = listOf("계단", "2-6 북카페", "2-10 Hall", "Lobby", "2-3 성가대실", "2-2 비전홀")
        val rooms = names.map { Room(it, "2", it, "", emptyList()) }
        assertEquals(
            listOf("Lobby", "2-2 비전홀", "2-3 성가대실", "2-6 북카페", "2-10 Hall", "계단"),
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

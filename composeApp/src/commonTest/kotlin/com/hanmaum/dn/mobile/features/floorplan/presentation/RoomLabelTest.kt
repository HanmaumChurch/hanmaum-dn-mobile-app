package com.hanmaum.dn.mobile.features.floorplan.presentation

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
}

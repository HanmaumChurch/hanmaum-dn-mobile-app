package com.hanmaum.dn.mobile.features.faithlife

import com.hanmaum.dn.mobile.features.faithlife.presentation.islandLayout
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IslandLayoutTest {
    @Test
    fun onlyTheThirdTeamShiftsAndAllKeepEqualSize() {
        val positions = (0..100).map { seed ->
            val layout = islandLayout(seed, 3, false)
            assertTrue(layout.daisies.isEmpty())
            assertEquals(layout.ministries, islandLayout(seed, 3, true).ministries)
            assertEquals(listOf(86, 306), layout.ministries.take(2).map { it.x })
            assertTrue(layout.ministries.all { it.size == 54 })
            layout.ministries.last().x
        }
        assertTrue(positions.any { it < 196 } && positions.any { it > 196 })
        assertTrue(positions.all { abs(it - 196) in 20..32 })
    }

    @Test
    fun meadowVariesBetweenSeedsButStaysClearOfRootsAndTeams() {
        for (count in 0..3) {
            val sizes = mutableSetOf<Int>()
            repeat(1000) { seed ->
                val layout = islandLayout(seed, count, true)
                assertEquals(layout, islandLayout(seed, count, true))
                assertEquals(count, layout.ministries.size)
                assertTrue(layout.daisies.size >= listOf(46, 37, 27, 18)[count], "count=$count seed=$seed flowers=${layout.daisies.size}")
                assertTrue(layout.daisies.any { it.x < 140 })
                assertTrue(layout.daisies.any { it.x > 252 })
                assertTrue(layout.daisies.any { it.bottom < 270 })
                assertTrue(layout.daisies.any { it.bottom >= 295 })
                sizes += layout.daisies.size
                for (flower in layout.daisies) {
                    assertTrue(flower.bottom in 243..304)
                    assertTrue(flower.bottom - flower.size >= 254 || abs(flower.x - 196) >= 52)
                    assertTrue(layout.ministries.none {
                        abs(it.x - flower.x) < it.size / 2 && flower.bottom - flower.size <= it.bottom
                    })
                }
            }
            assertTrue(sizes.size > 1)
        }
    }
}

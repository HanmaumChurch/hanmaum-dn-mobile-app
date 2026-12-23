package com.hanmaum.dn.mobile.features.faithlife.presentation

import kotlin.math.abs
import kotlin.random.Random

// Coordinates in the 393-wide artwork. Each object is anchored at its feet.
internal data class Spot(val x: Int, val bottom: Int, val size: Int)

internal data class IslandLayout(val ministries: List<Spot>, val daisies: List<Spot>)

internal fun islandLayout(seed: Int, activeCount: Int, hasMeadow: Boolean): IslandLayout {
    val random = Random(seed)
    val side = if (random.nextBoolean()) 1 else -1
    val ministries = listOf(
        Spot(86, 275, 54),
        Spot(306, 275, 54),
        Spot(196 + side * random.nextInt(20, 33), 300, 54),
    ).take(activeCount)
    if (!hasMeadow) return IslandLayout(ministries, emptyList())

    // Fill the grass from back to front. The shorter outer rows follow its curved rim.
    // The stagger leaves room for the flower heads while allowing the leaves to overlap.
    val daisies = buildList {
        fun row(columns: IntProgression, bottom: Int) {
            for (column in columns) {
                val x = column + random.nextInt(-3, 4)
                val edge = bottom == 301 && abs(column - 196) >= 96
                val y = if (edge) random.nextInt(295, 299) else bottom + random.nextInt(-3, 4)
                val size = when {
                    edge -> random.nextInt(17, 20)
                    y < 260 -> random.nextInt(17, 22)
                    else -> random.nextInt(20, 27)
                }
                if (y - size < 254 && abs(x - 196) < 52) continue
                // The models draw in front of the meadow. Keep their footprint clear
                // but allow petals to peek out from behind the transparent margins.
                if (ministries.any { abs(x - it.x) < it.size / 2 && y - size <= it.bottom }) continue
                if (random.nextInt(10) == 0) continue
                add(Spot(x, y, size))
            }
        }
        row(100..292 step 16, 246)
        row(60..332 step 16, 260)
        row(52..340 step 16, 274)
        row(60..332 step 16, 288)
        row(84..308 step 16, 301)
    }
    return IslandLayout(ministries, daisies.sortedBy { it.bottom })
}

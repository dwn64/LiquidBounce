/*
 * This file is part of LiquidBounce (https://github.com/CCBlueX/LiquidBounce)
 *
 * Copyright (c) 2015 - 2026 CCBlueX
 *
 * LiquidBounce is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * LiquidBounce is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with LiquidBounce. If not, see <https://www.gnu.org/licenses/>.
 */
package net.ccbluex.liquidbounce.utils.entity.simulation

import net.minecraft.world.phys.Vec3

class Forecast(private val simulatedPlayer: SimulatedPlayer) {

    val input: SimulatedInput
        get() = simulatedPlayer.input

    private val snapshots = ArrayList<PlayerSnapshot>().apply {
        add(PlayerSnapshot(simulatedPlayer))
    }

    fun simulateUntil(tick: Int) {
        val target = tick.coerceAtMost(MAX_TICKS)
        while (snapshots.size <= target) {
            simulatedPlayer.tick()
            snapshots.add(PlayerSnapshot(simulatedPlayer))
        }
    }

    fun getSnapshotAt(tick: Int): PlayerSnapshot {
        val index = tick.coerceIn(0, MAX_TICKS)
        simulateUntil(index)
        return snapshots[index]
    }

    fun simulate(): Sequence<PlayerSnapshot> = (0..MAX_TICKS).asSequence().map(::getSnapshotAt)

    fun getSnapshotsBetween(range: IntRange): List<PlayerSnapshot> {
        if (range.isEmpty()) {
            return emptyList()
        }
        val end = range.last.coerceIn(0, MAX_TICKS)
        val start = range.first.coerceIn(0, end)
        simulateUntil(end)
        return snapshots.subList(start, end + 1)
    }

    fun simulateBetween(range: IntRange): Sequence<PlayerSnapshot> =
        range.asSequence().map(::getSnapshotAt)

    fun asSimulation(): PlayerSimulation = object : PlayerSimulation {
        private var currentTick = 0

        override val predictedPos: Vec3
            get() = getSnapshotAt(currentTick).pos

        override fun tick() {
            currentTick++
        }
    }

    companion object {
        const val MAX_TICKS = 120
    }

}

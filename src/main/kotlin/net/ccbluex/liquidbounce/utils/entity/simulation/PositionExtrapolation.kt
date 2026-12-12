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

import net.ccbluex.liquidbounce.utils.entity.lastPos
import net.ccbluex.liquidbounce.utils.math.fma
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.Vec3
import kotlin.math.floor

fun interface PositionExtrapolation {

    fun getPositionInTicks(ticks: Double): Vec3

    companion object {
        fun constant(pos: Vec3): PositionExtrapolation = PositionExtrapolation { pos }

        fun linear(pos: Vec3, velocity: Vec3): PositionExtrapolation =
            PositionExtrapolation { ticks -> pos.fma(ticks, velocity) }

        fun linear(entity: Entity): PositionExtrapolation =
            linear(entity.position(), entity.position().subtract(entity.lastPos))

        fun of(forecast: Forecast): PositionExtrapolation = PositionExtrapolation { ticks ->
            val clamped = ticks.coerceAtLeast(0.0)
            val lo = floor(clamped).toInt()
            val frac = clamped - lo
            val p0 = forecast.getSnapshotAt(lo).pos
            if (frac == 0.0) {
                p0
            } else {
                p0.lerp(forecast.getSnapshotAt(lo + 1).pos, frac)
            }
        }

        fun of(entity: Entity, forecasts: Forecasts): PositionExtrapolation =
            if (entity is Player) of(forecasts.of(entity)) else linear(entity)
    }

}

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

import net.minecraft.world.entity.MoverType
import net.minecraft.world.phys.Vec2
import net.minecraft.world.phys.Vec3

interface SimulationHooks {

    fun itemUseMultiplier(multiplier: Float): Vec2 = Vec2(multiplier, multiplier)

    fun sneakingSpeed(speed: Double): Double = speed

    fun move(type: MoverType, movement: Vec3): Vec3 = movement

    fun slowedByItemUse(): Boolean = true

    fun isStayingOnGroundSurface(): Boolean = false

    companion object {
        val VANILLA: SimulationHooks = object : SimulationHooks {}
    }

}

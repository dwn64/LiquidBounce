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

data class PlayerSnapshot(
    val pos: Vec3,
    val fallDistance: Double,
    val deltaMovement: Vec3,
    val onGround: Boolean,
    val hasBackedOffEdge: Boolean,
) {

    constructor(player: SimulatedPlayer) : this(
        pos = player.position(),
        fallDistance = player.fallDistance,
        deltaMovement = player.deltaMovement,
        onGround = player.onGround(),
        hasBackedOffEdge = player.hasBackedOffEdge,
    )

}

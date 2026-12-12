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

import net.minecraft.client.player.KeyboardInput
import net.minecraft.util.Mth
import net.minecraft.world.entity.player.Input
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.Vec2
import kotlin.math.cos
import kotlin.math.sin

class SimulatedInput(
    val keys: Input,
    var forceStayOnGroundSurface: Boolean = false,
    var ignoresEdgeBackOff: Boolean = false,
) {

    val moveVector: Vec2
        get() = Vec2(
            KeyboardInput.calculateImpulse(keys.left, keys.right),
            KeyboardInput.calculateImpulse(keys.forward, keys.backward),
        )

    fun hasForwardImpulse(): Boolean = moveVector.y > FORWARD_IMPULSE_EPSILON

    override fun toString(): String =
        "SimulatedInput(keys=$keys, forceStayOnGroundSurface=$forceStayOnGroundSurface, " +
            "ignoresEdgeBackOff=$ignoresEdgeBackOff)"

    companion object {
        private const val FORWARD_IMPULSE_EPSILON = 1.0E-5F
        private const val MOVEMENT_THRESHOLD = 0.02

        fun guess(player: Player): SimulatedInput {
            val dx = player.x - player.xo
            val dz = player.z - player.zo
            val yawRad = (player.yRot * Mth.DEG_TO_RAD).toDouble()
            val sinYaw = sin(yawRad)
            val cosYaw = cos(yawRad)
            val forward = -dx * sinYaw + dz * cosYaw
            val strafe = dx * cosYaw + dz * sinYaw

            return SimulatedInput(
                Input(
                    forward > MOVEMENT_THRESHOLD,
                    forward < -MOVEMENT_THRESHOLD,
                    strafe > MOVEMENT_THRESHOLD,
                    strafe < -MOVEMENT_THRESHOLD,
                    false,
                    player.isShiftKeyDown,
                    player.isSprinting,
                )
            )
        }
    }

}

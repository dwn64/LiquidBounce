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
package net.ccbluex.liquidbounce.features.module.modules.movement

import net.ccbluex.liquidbounce.event.events.MovementInputEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.utils.entity.fromClientPlayer
import net.ccbluex.liquidbounce.utils.entity.simulation.SimulatedInput
import net.ccbluex.liquidbounce.utils.entity.simulation.SimulatedPlayer
import net.ccbluex.liquidbounce.utils.kotlin.EventPriorityConvention.CRITICAL_MODIFICATION

object ModuleParkour : ClientModule("Parkour", ModuleCategories.MOVEMENT) {

    @Suppress("unused")
    private val movementHandler = handler<MovementInputEvent>(priority = CRITICAL_MODIFICATION) { event ->
        if (!event.directionalInput.isMoving || event.sneak) {
            return@handler
        }

        if (!player.onGround() || mc.options.keyJump.isDown || player.deltaMovement.y > 0.0) {
            return@handler
        }

        val input = SimulatedInput.fromClientPlayer(event.directionalInput, jump = false, sneaking = false)
        val simulation = SimulatedPlayer.fromClientPlayer(input)
        simulation.tick()
        if (!simulation.onGround()) {
            event.jump = true
        }
    }

}

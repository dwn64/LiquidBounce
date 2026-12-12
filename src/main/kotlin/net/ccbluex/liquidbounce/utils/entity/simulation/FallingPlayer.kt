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

import net.minecraft.core.BlockPos
import net.minecraft.world.entity.player.Input
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3

class FallingPlayer(
    private val player: Player,
    private val input: SimulatedInput,
    private val hooks: SimulationHooks = SimulationHooks.VANILLA,
    private val motion: Vec3 = player.deltaMovement,
    private val movementYaw: Float = player.yRot,
) {

    data class Landing(
        val pos: BlockPos?,
        val tick: Int,
        val positionBeforeMovement: Vec3,
    )

    fun findCollision(ticks: Int): Landing? {
        val sim = createSimulation(input)
        for (tick in 0 until ticks) {
            val before = sim.position()
            sim.tick()
            if (sim.onGround() || sim.isInWater) {
                return Landing(findSupportingBlock(sim), tick, before)
            }
        }
        return null
    }

    fun canReachBeforeLanding(
        targetPos: BlockPos,
        ticks: Int,
        forceDescending: Boolean = false,
    ): Boolean {
        val effectiveInput = if (forceDescending) {
            val k = input.keys
            SimulatedInput(
                Input(k.forward, k.backward, k.left, k.right, k.jump, true, k.sprint),
                input.forceStayOnGroundSurface,
                input.ignoresEdgeBackOff,
            )
        } else {
            input
        }

        val sim = createSimulation(effectiveInput)
        val reachSq = player.blockInteractionRange() * player.blockInteractionRange()
        val targetCenter = Vec3.atCenterOf(targetPos)

        for (tick in 0 until ticks) {
            sim.tick()
            if (sim.y >= targetPos.y && sim.eyePosition.distanceToSqr(targetCenter) <= reachSq) {
                return true
            }
            if (sim.onGround()) {
                return false
            }
        }
        return false
    }

    fun fallPath(minFallDistance: Float, maxTicks: Int): List<Vec3>? {
        val sim = createSimulation(input)
        val startY = sim.y
        val path = ArrayList<Vec3>()

        for (tick in 0 until maxTicks) {
            sim.tick()
            path.add(sim.position())
            if (sim.onGround() || sim.isInWater) {
                val dropped = (startY - sim.y).coerceAtLeast(sim.fallDistance)
                return if (dropped >= minFallDistance) path else null
            }
        }

        val dropped = (startY - sim.y).coerceAtLeast(sim.fallDistance)
        return if (dropped >= minFallDistance) path else null
    }

    private fun createSimulation(simInput: SimulatedInput): SimulatedPlayer =
        SimulatedPlayer.fromPlayer(
            player = player,
            input = simInput,
            hooks = hooks,
            motion = motion,
            movementYaw = movementYaw,
        )

    private fun findSupportingBlock(sim: SimulatedPlayer): BlockPos? {
        val level = sim.level()
        val direct = BlockPos.containing(sim.x, sim.y - SUPPORT_PROBE_OFFSET, sim.z)
        if (isSupportingBlock(level, direct)) {
            return direct
        }

        val box = sim.boundingBox.move(0.0, -SUPPORT_PROBE_OFFSET, 0.0)
        val minPos = BlockPos.containing(box.minX, box.minY, box.minZ)
        val maxPos = BlockPos.containing(box.maxX, box.maxY, box.maxZ)
        for (pos in BlockPos.betweenClosed(minPos, maxPos)) {
            if (isSupportingBlock(level, pos)) {
                return pos.immutable()
            }
        }
        return null
    }

    private fun isSupportingBlock(level: Level, pos: BlockPos): Boolean {
        val state = level.getBlockState(pos)
        return !state.getCollisionShape(level, pos).isEmpty || !state.fluidState.isEmpty
    }

    companion object {
        private const val SUPPORT_PROBE_OFFSET = 0.05
    }

}

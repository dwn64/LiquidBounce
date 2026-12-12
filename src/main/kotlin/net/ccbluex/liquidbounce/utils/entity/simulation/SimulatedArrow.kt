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
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext

class SimulatedArrow(
    private val world: Level,
    var pos: Vec3,
    var deltaMovement: Vec3,
    private val collideEntities: Boolean = true,
) {

    var isInGround: Boolean = false
        private set

    fun tick(): HitResult? {
        if (isInGround) {
            return null
        }

        val nextPos = pos.add(deltaMovement)
        val blockHit = world.clip(
            ClipContext(
                pos,
                nextPos,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                CollisionContext.empty(),
            )
        )

        val endPos = if (blockHit.type != HitResult.Type.MISS) blockHit.location else nextPos
        val entityHit = if (collideEntities) {
            findEntityHit(pos, endPos)
        } else {
            null
        }

        if (entityHit != null) {
            pos = entityHit.location
            return entityHit
        }

        if (blockHit.type != HitResult.Type.MISS) {
            pos = blockHit.location
            isInGround = true
            return blockHit
        }

        pos = nextPos
        val inWater = !world.getFluidState(BlockPos.containing(pos)).isEmpty
        val drag = if (inWater) WATER_DRAG else DRAG
        deltaMovement = deltaMovement.scale(drag).add(0.0, -GRAVITY, 0.0)
        return null
    }

    private fun findEntityHit(start: Vec3, end: Vec3): EntityHitResult? {
        val searchBox = AABB(start, end).inflate(SEARCH_SIZE)
        var closestEntity: Entity? = null
        var closestPoint: Vec3? = null
        var closestDistSq = Double.MAX_VALUE

        for (entity in world.getEntities(null as Entity?, searchBox) { !it.isSpectator && it.isPickable }) {
            val box = entity.boundingBox.inflate(entity.pickRadius.toDouble())
            val hit = box.clip(start, end).orElse(null) ?: continue
            val distSq = start.distanceToSqr(hit)
            if (distSq < closestDistSq) {
                closestDistSq = distSq
                closestEntity = entity
                closestPoint = hit
            }
        }

        return if (closestEntity != null && closestPoint != null) {
            EntityHitResult(closestEntity, closestPoint)
        } else {
            null
        }
    }

    companion object {
        const val DRAG = 0.99
        const val WATER_DRAG = 0.6
        const val GRAVITY = 0.05
        const val SEARCH_SIZE = 1.0
    }

}

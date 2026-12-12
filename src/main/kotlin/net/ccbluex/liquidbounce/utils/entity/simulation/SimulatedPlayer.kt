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

import net.minecraft.client.player.LocalPlayer
import net.minecraft.core.component.DataComponents
import net.minecraft.sounds.SoundEvent
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.MoverType
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.UseEffects
import net.minecraft.world.level.GameType
import net.minecraft.world.phys.Vec2
import net.minecraft.world.phys.Vec3

@Suppress("TooManyFunctions")
class SimulatedPlayer private constructor(
    source: Player,
    var input: SimulatedInput,
    initialMotion: Vec3,
    private val hooks: SimulationHooks,
    movementYaw: Float,
) : Player(source.level(), source.gameProfile), PlayerSimulation {

    private val sourceGameMode: GameType = source.gameMode() ?: GameType.SURVIVAL
    private val usingItemSlow: Boolean = source.isUsingItem &&
        !(source.useItem[DataComponents.USE_EFFECTS] ?: UseEffects.DEFAULT).canSprint

    var hasBackedOffEdge: Boolean = false
        private set

    override val predictedPos: Vec3
        get() = position()

    init {
        copyPhysicalState(source, initialMotion, movementYaw)
        copyCapabilitiesAndEffects(source)
        withTicking {
            fluidInteraction.update(this, true)
        }
    }

    private fun copyPhysicalState(source: Player, initialMotion: Vec3, movementYaw: Float) {
        setPosRaw(source.x, source.y, source.z)
        xo = source.xo
        yo = source.yo
        zo = source.zo
        xOld = source.xOld
        yOld = source.yOld
        zOld = source.zOld
        dimensions = source.dimensions
        boundingBox = source.boundingBox
        pose = source.pose
        yRot = movementYaw
        xRot = source.xRot
        yRotO = movementYaw
        xRotO = source.xRotO
        yHeadRot = movementYaw
        yHeadRotO = movementYaw
        yBodyRot = movementYaw
        yBodyRotO = movementYaw
        deltaMovement = initialMotion
        setOnGround(source.onGround())
        fallDistance = source.fallDistance
        horizontalCollision = source.horizontalCollision
        verticalCollision = source.verticalCollision
        verticalCollisionBelow = source.verticalCollisionBelow
        minorHorizontalCollision = source.minorHorizontalCollision
        isSprinting = source.isSprinting
        stuckSpeedMultiplier = source.stuckSpeedMultiplier
        noJumpDelay = source.noJumpDelay
        if (source.isFallFlying) {
            startFallFlying()
        }
    }

    private fun copyCapabilitiesAndEffects(source: Player) {
        abilities.flying = source.abilities.flying
        abilities.mayfly = source.abilities.mayfly
        abilities.instabuild = source.abilities.instabuild
        abilities.flyingSpeed = source.abilities.flyingSpeed
        abilities.walkingSpeed = source.abilities.walkingSpeed
        foodData.foodLevel = source.foodData.foodLevel
        attributes.assignAllValues(source.attributes)
        for (effect in source.activeEffects) {
            forceAddEffect(MobEffectInstance(effect), null)
        }
        for (slot in EquipmentSlot.entries) {
            val stack = source.getItemBySlot(slot)
            if (!stack.isEmpty) {
                setItemSlot(slot, stack.copy())
            }
        }
        if (source.isUsingItem) {
            startUsingItem(source.usedItemHand)
        }
    }

    override fun gameMode(): GameType = sourceGameMode

    override fun tick() {
        withTicking {
            hasBackedOffEdge = false
            applySimulatedInput()
            super.tick()
        }
    }

    private fun applySimulatedInput() {
        val raw = input.moveVector
        val modified = modifyInput(raw)
        xxa = modified.x
        zza = modified.y
        jumping = input.keys.jump

        val canSprint = input.hasForwardImpulse() &&
            !isShiftKeyDown &&
            !usingItemSlow &&
            foodData.foodLevel > MIN_SPRINT_FOOD &&
            (!horizontalCollision || minorHorizontalCollision)
        if (input.keys.sprint && canSprint) {
            isSprinting = true
        } else if (!canSprint) {
            isSprinting = false
        }
    }

    private fun modifyInput(raw: Vec2): Vec2 {
        if (raw.lengthSquared() == 0.0F) {
            return raw
        }

        var vec = raw.scale(INPUT_SCALE)
        if (isCrouching || isVisuallyCrawling) {
            val sneakSpeed = hooks.sneakingSpeed(getAttributeValue(Attributes.SNEAKING_SPEED)).toFloat()
            vec = vec.scale(sneakSpeed)
        }
        if (usingItemSlow && hooks.slowedByItemUse()) {
            val multiplier = hooks.itemUseMultiplier(ITEM_USE_MULTIPLIER)
            vec = Vec2(vec.x * multiplier.x, vec.y * multiplier.y)
        }
        return LocalPlayer.modifyInputSpeedForSquareMovement(vec)
    }

    override fun move(type: MoverType, movement: Vec3) {
        super.move(type, hooks.move(type, movement))
    }

    override fun maybeBackOffFromEdge(movement: Vec3, moverType: MoverType): Vec3 {
        val adjusted = super.maybeBackOffFromEdge(movement, moverType)
        if (adjusted != movement) {
            hasBackedOffEdge = true
        }
        return adjusted
    }

    override fun isStayingOnGroundSurface(): Boolean {
        if (input.ignoresEdgeBackOff) {
            return false
        }
        return input.forceStayOnGroundSurface ||
            hooks.isStayingOnGroundSurface() ||
            super.isStayingOnGroundSurface()
    }

    override fun isShiftKeyDown(): Boolean = input.keys.shift

    override fun isCrouching(): Boolean =
        !abilities.flying && !isSwimming && !isPassenger && isShiftKeyDown

    override fun isLocalClientAuthoritative(): Boolean = true

    override fun isClientAuthoritative(): Boolean = true

    override fun isEffectiveAi(): Boolean = true

    override fun pushEntities() = Unit

    override fun playSound(sound: SoundEvent, volume: Float, pitch: Float) = Unit

    override fun makeSound(sound: SoundEvent?) = Unit

    override fun setItemSlot(slot: EquipmentSlot, stack: ItemStack) {
        super.setItemSlot(slot, stack)
    }

    companion object {
        private const val INPUT_SCALE = 0.98F
        private const val ITEM_USE_MULTIPLIER = 0.2F
        private const val MIN_SPRINT_FOOD = 6

        private val ticking = ThreadLocal.withInitial { 0 }

        @JvmStatic
        fun isTicking(): Boolean = ticking.get() > 0

        private inline fun <T> withTicking(block: () -> T): T {
            val depth = ticking.get()
            ticking.set(depth + 1)
            return try {
                block()
            } finally {
                ticking.set(depth)
            }
        }

        fun fromPlayer(
            player: Player,
            input: SimulatedInput,
            hooks: SimulationHooks = SimulationHooks.VANILLA,
            motion: Vec3 = player.deltaMovement,
            movementYaw: Float = player.yRot,
        ): SimulatedPlayer = SimulatedPlayer(player, input, motion, hooks, movementYaw)

        fun fromOtherPlayer(
            player: Player,
            input: SimulatedInput,
            hooks: SimulationHooks = SimulationHooks.VANILLA,
        ): SimulatedPlayer {
            val motion = Vec3(
                player.x - player.xo,
                player.y - player.yo,
                player.z - player.zo,
            )
            return SimulatedPlayer(player, input, motion, hooks, player.yRot)
        }
    }

}

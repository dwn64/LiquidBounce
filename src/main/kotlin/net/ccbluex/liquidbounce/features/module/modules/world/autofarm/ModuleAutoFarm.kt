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
package net.ccbluex.liquidbounce.features.module.modules.world.autofarm

import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup
import net.ccbluex.liquidbounce.event.events.NotificationEvent
import net.ccbluex.liquidbounce.event.tickHandler
import net.ccbluex.liquidbounce.event.waitTicks
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.features.module.modules.player.ModuleBlink
import net.ccbluex.liquidbounce.utils.aiming.RotationManager
import net.ccbluex.liquidbounce.utils.aiming.RotationsValueGroup
import net.ccbluex.liquidbounce.utils.aiming.data.Rotation
import net.ccbluex.liquidbounce.utils.aiming.utils.raytraceBlockRotation
import net.ccbluex.liquidbounce.utils.block.ChunkScanner
import net.ccbluex.liquidbounce.utils.block.SwingMode
import net.ccbluex.liquidbounce.utils.block.doPlacement
import net.ccbluex.liquidbounce.utils.block.state
import net.ccbluex.liquidbounce.utils.client.SilentHotbar
import net.ccbluex.liquidbounce.utils.client.notification
import net.ccbluex.liquidbounce.utils.inventory.HotbarItemSlot
import net.ccbluex.liquidbounce.utils.inventory.Slots
import net.ccbluex.liquidbounce.utils.inventory.findClosestSlot
import net.ccbluex.liquidbounce.utils.inventory.hasInventorySpace
import net.ccbluex.liquidbounce.utils.item.getEnchantment
import net.ccbluex.liquidbounce.utils.kotlin.Priority
import net.ccbluex.liquidbounce.utils.raytracing.traceFromPoint
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.block.SweetBerryBushBlock
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3

object ModuleAutoFarm : ClientModule("AutoFarm", ModuleCategories.WORLD) {

    private val range by float("Range", 5F, 1F..6F)
    private val interactDelay by intRange("InteractDelay", 2..3, 1..15, "ticks")
    private val fortune by boolean("UseFortune", true)
    private val disableOnFullInventory by boolean("DisableOnFullInventory", false)

    private object AutoPlaceCrops : ToggleableValueGroup(this, "AutoPlant", true, aliases = listOf("AutoPlace"))

    internal object AutoUseBoneMeal : ToggleableValueGroup(this, "AutoUseBoneMeal", false) {
        val useDelay by intRange("UseDelay", 20..200, 0..20000, "ms")
    }

    internal val rotations = tree(RotationsValueGroup(this))

    init {
        tree(AutoPlaceCrops)
        tree(AutoUseBoneMeal)
        tree(AutoFarmBlockESP)
    }

    var currentTarget: BlockPos? = null
        private set

    private data class FarmAction(
        val pos: BlockPos,
        val rotation: Rotation,
        val kind: ActionKind,
        val slot: HotbarItemSlot? = null,
        val side: Direction = Direction.UP,
    )

    private enum class ActionKind {
        HARVEST_BREAK,
        HARVEST_USE,
        BONEMEAL,
        PLANT,
    }

    @Suppress("unused")
    private val repeatable = tickHandler {
        if (disableOnFullInventory && !hasInventorySpace()) {
            notification(message("inventoryFull"), message("disabled"), NotificationEvent.Severity.ERROR)
            enabled = false
            return@tickHandler
        }

        if (mc.gui.screen() is AbstractContainerScreen<*> || ModuleBlink.running) {
            currentTarget = null
            return@tickHandler
        }

        val action = findNextAction()
        if (action == null) {
            currentTarget = null
            return@tickHandler
        }

        currentTarget = action.pos
        RotationManager.setRotationTarget(
            rotations.toRotationTarget(action.rotation),
            Priority.IMPORTANT_FOR_USAGE_1,
            this@ModuleAutoFarm,
        )

        val waitTicksCount = performAction(action)
        if (waitTicksCount > 0) {
            waitTicks(waitTicksCount)
        }
    }

    private fun findNextAction(): FarmAction? {
        val eyes = player.eyePosition
        val maxDistSq = range.toDouble() * range.toDouble()

        val candidates = AutoFarmBlockTracker.iterate()
            .asSequence()
            .filter { (pos, _) -> Vec3.atCenterOf(pos).distanceToSqr(eyes) <= maxDistSq }
            .sortedBy { (pos, _) -> Vec3.atCenterOf(pos).distanceToSqr(eyes) }

        for ((pos, tracked) in candidates) {
            val action = buildAction(pos, tracked, eyes)
            if (action != null) {
                return action
            }
        }
        return null
    }

    private fun buildAction(pos: BlockPos, tracked: AutoFarmTrackedState, eyes: Vec3): FarmAction? {
        val state = pos.state ?: return null
        val aimed = raytraceBlockRotation(
            eyes = eyes,
            pos = pos,
            state = state,
            range = range.toDouble(),
            wallsRange = 0.0,
        ) ?: return null

        return when (tracked) {
            AutoFarmTrackedState.ReadyForHarvest -> {
                if (state.block is SweetBerryBushBlock) {
                    FarmAction(pos, aimed.rotation, ActionKind.HARVEST_USE)
                } else {
                    FarmAction(pos, aimed.rotation, ActionKind.HARVEST_BREAK, findFortuneSlot())
                }
            }

            AutoFarmTrackedState.Bonemealable -> {
                Slots.OffhandWithHotbar
                    .takeIf { AutoUseBoneMeal.enabled }
                    ?.findClosestSlot(Items.BONE_MEAL)
                    ?.let { FarmAction(pos, aimed.rotation, ActionKind.BONEMEAL, it) }
            }

            is AutoFarmTrackedState.Plantable -> {
                if (!AutoPlaceCrops.enabled) {
                    null
                } else {
                    val side = tracked.findPlantableSides(pos, state).firstOrNull()
                    val slot = side?.let { Slots.OffhandWithHotbar.findClosestSlot(tracked.items) }
                    if (side != null && slot != null) {
                        FarmAction(pos, aimed.rotation, ActionKind.PLANT, slot, side)
                    } else {
                        null
                    }
                }
            }
        }
    }

    private fun performAction(action: FarmAction): Int {
        val hit = traceFromPoint(
            range = range.toDouble(),
            start = player.eyePosition,
            direction = RotationManager.serverRotation.directionVector,
            entity = player,
        )
        if (hit.type != HitResult.Type.BLOCK || hit.blockPos != action.pos) {
            return 0
        }

        val slot = action.slot
        if (slot != null) {
            SilentHotbar.selectSlotSilently(this, slot, 1)
        }

        return when (action.kind) {
            ActionKind.HARVEST_BREAK -> {
                interaction.startDestroyBlock(action.pos, hit.direction)
                SwingMode.DO_NOT_HIDE.attackSwing()
                interactDelay.random()
            }

            ActionKind.HARVEST_USE -> {
                doPlacement(hit, RotationManager.serverRotation)
                interactDelay.random()
            }

            ActionKind.BONEMEAL -> {
                doPlacement(hit, RotationManager.serverRotation, hand = slot!!.useHand)
                (AutoUseBoneMeal.useDelay.random() / 50).coerceAtLeast(1)
            }

            ActionKind.PLANT -> {
                val plantHit = BlockHitResult(hit.location, action.side, action.pos, false)
                doPlacement(plantHit, RotationManager.serverRotation, hand = slot!!.useHand)
                interactDelay.random()
            }
        }
    }

    private fun findFortuneSlot(): HotbarItemSlot? {
        if (!fortune) {
            return null
        }
        return Slots.Hotbar.maxByOrNull { it.itemStack.getEnchantment(Enchantments.FORTUNE) }
            ?.takeIf { it.itemStack.getEnchantment(Enchantments.FORTUNE) > 0 }
    }

    override fun onEnabled() {
        ChunkScanner.subscribe(AutoFarmBlockTracker)
    }

    override fun onDisabled() {
        ChunkScanner.unsubscribe(AutoFarmBlockTracker)
        SilentHotbar.resetSlot(this)
        currentTarget = null
    }

}

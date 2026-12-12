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
package net.ccbluex.liquidbounce.event.events

import net.ccbluex.liquidbounce.annotations.Tag
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.event.CancellableEvent
import net.ccbluex.liquidbounce.event.Event
import net.ccbluex.liquidbounce.utils.block.bed.BedState
import net.minecraft.client.multiplayer.ServerData
import net.minecraft.world.level.GameType
import net.minecraft.world.level.block.Block

@Tag("clientStart")
object ClientStartEvent : Event()

@Tag("clientShutdown")
object ClientShutdownEvent : Event()

@Tag("clientLanguageChanged")
class ClientLanguageChangedEvent : Event()

@Tag("valueChanged")
class ValueChangedEvent(val value: Value<*>) : Event()

@Tag("moduleActivation")
class ModuleActivationEvent(val moduleName: String) : Event()

@Tag("moduleToggle")
class ModuleToggleEvent(val moduleName: String, val hidden: Boolean, val enabled: Boolean) : Event()

@Tag("refreshArrayList")
object RefreshArrayListEvent : Event()

@Tag("friendChange")
class FriendChangeEvent(val name: String, val added: Boolean) : Event()

@Tag("notification")
class NotificationEvent(val title: String, val message: String, val severity: Severity) : Event() {
    enum class Severity {
        INFO, SUCCESS, ERROR, ENABLED, DISABLED
    }
}

@Tag("gameModeChange")
class GameModeChangeEvent(val gameMode: GameType) : Event()

@Tag("blockCountChange")
class BlockCountChangeEvent(val nextBlock: Block?, val count: Int?) : Event()

@Tag("bedStateChange")
class BedStateChangeEvent(val bedStates: Collection<BedState>) : Event()

@Tag("serverPinged")
class ServerPingedEvent(val server: ServerData) : Event()

@Tag("rotationUpdate")
object RotationUpdateEvent : Event()

@Tag("resourceReload")
object ResourceReloadEvent : Event()

@Tag("scaleFactorChange")
class ScaleFactorChangeEvent(val scaleFactor: Int) : Event()

@Tag("selectHotbarSlotSilently")
class SelectHotbarSlotSilentlyEvent(val requester: Any?, val slot: Int) : CancellableEvent()

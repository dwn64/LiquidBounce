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
package net.ccbluex.liquidbounce.features.misc

import com.mojang.blaze3d.platform.IconSet
import kotlinx.coroutines.cancel
import net.ccbluex.liquidbounce.api.core.ioScope
import net.ccbluex.liquidbounce.config.ConfigSystem
import net.ccbluex.liquidbounce.event.EventManager
import net.ccbluex.liquidbounce.event.EventManager.callEvent
import net.ccbluex.liquidbounce.event.events.ClientShutdownEvent
import net.ccbluex.liquidbounce.features.command.CommandManager
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.ccbluex.liquidbounce.features.module.modules.render.hitfx.HitFXRegistry
import net.ccbluex.liquidbounce.utils.client.mc
import net.ccbluex.liquidbounce.utils.client.modmenu.ModMenuCompatibility
import net.fabricmc.loader.impl.FabricLoaderImpl
import net.minecraft.SharedConstants
import java.lang.Thread.sleep
import kotlin.concurrent.thread
import kotlin.io.path.deleteIfExists

private val modMenuPresent = runCatching {
    Class.forName("com.terraformersmc.modmenu.ModMenu")
    true
}.getOrDefault(false)

object SelfDestruct {

    var isDestructed = false

    fun destructClient() {
        isDestructed = true
        mc.schedule(::restoreVanilla)
        removeTraces()

        ioScope.cancel()

        callEvent(ClientShutdownEvent)
        EventManager.unregisterAll()
        disableModules()
    }

    internal fun removeTraces() {
        if (modMenuPresent) {
            ModMenuCompatibility.INSTANCE.removeModUnchecked("liquidbounce")
        }

        HitFXRegistry.unregisterSounds()

        mc.gui.hud.chat.recentChat.removeIf {
            it.startsWith(CommandManager.GlobalSettings.prefix)
        }
    }

    internal fun disableModules() {
        for (module in ModuleManager) {
            module.enabled = false
        }
        ModuleManager.clear()
    }

    internal fun restoreVanilla() {
        mc.updateTitle()
        mc.window.setIcon(
            mc.vanillaPackResources.fullResources(),
            if (SharedConstants.getCurrentVersion().stable()) IconSet.RELEASE else IconSet.SNAPSHOT
        )
    }

    fun wipeClient() = thread(name = "wipe-client") {
        sleep(1000L)

        mc.gameDirectory.resolve("logs").listFiles()?.forEach {
            runCatching {
                it.delete()
            }
        }

        runCatching {
            ConfigSystem.rootFolder.deleteRecursively()
        }

        FabricLoaderImpl.INSTANCE.allMods.filter {
            it.metadata.id == "liquidbounce"
        }.forEach { mod ->
            runCatching {
                val origin = mod.origin
                for (path in origin.paths) {
                    runCatching {
                        path.deleteIfExists()
                    }
                }
            }

            runCatching {
                FabricLoaderImpl.INSTANCE.modsInternal.remove(mod)
            }
        }

        mc.gui.hud.chat.clearMessages(true)
    }

}

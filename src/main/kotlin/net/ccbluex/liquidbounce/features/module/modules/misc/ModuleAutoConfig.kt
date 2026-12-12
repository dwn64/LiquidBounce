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
package net.ccbluex.liquidbounce.features.module.modules.misc

import net.ccbluex.liquidbounce.config.ConfigSystem
import net.ccbluex.liquidbounce.config.autoconfig.AutoConfig
import net.ccbluex.liquidbounce.event.events.NotificationEvent
import net.ccbluex.liquidbounce.event.events.ServerConnectEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.utils.client.notification
import net.ccbluex.liquidbounce.utils.text.dropPort
import net.ccbluex.liquidbounce.utils.text.rootDomain

object ModuleAutoConfig : ClientModule(
    "AutoConfig",
    ModuleCategories.MISC,
    state = false,
    aliases = listOf("AutoSettings")
) {

    init {
        doNotIncludeAlways()
    }

    private var activeConfigName: String? = null

    override val tag: String?
        get() = activeConfigName

    override fun onEnabled() {
        val currentServerEntry = mc.currentServer
        if (currentServerEntry == null) {
            notification("AutoConfig", "You are not connected to a server.", NotificationEvent.Severity.ERROR)
            return
        }
        loadLocalServerConfig(currentServerEntry.ip.dropPort().rootDomain())
    }

    @Suppress("unused")
    private val handleServerConnect = handler<ServerConnectEvent> { event ->
        val address = event.serverInfo.ip.dropPort().rootDomain()
        loadLocalServerConfig(address)
    }

    private fun loadLocalServerConfig(address: String) {
        val file = ConfigSystem.userConfigsFolder.resolve("$address.json")
        if (!file.isFile) {
            return
        }

        runCatching {
            AutoConfig.withLoading {
                AutoConfig.loadAutoConfig(file.bufferedReader())
            }
            activeConfigName = address
            notification("AutoConfig", "Loaded local config for $address.", NotificationEvent.Severity.SUCCESS)
        }.onFailure { error ->
            logger.error("Failed to load local auto config for $address", error)
            notification("AutoConfig", "Failed to load local config for $address.", NotificationEvent.Severity.ERROR)
        }
    }

}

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
package net.ccbluex.liquidbounce.features.module.modules.render

import com.mojang.blaze3d.platform.InputConstants
import net.ccbluex.liquidbounce.LiquidBounce
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiPanel
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiScreen
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.utils.client.inGame
import net.minecraft.client.gui.screens.Screen

object ModuleClickGui :
    ClientModule("ClickGUI", ModuleCategories.RENDER, bind = InputConstants.KEY_RSHIFT, disableActivation = true) {

    override val running get() = true

    val scale by float("Scale", 1f, 0.5f..2f)
    val panelWidth by int("PanelWidth", 112, 85..180)
    val maxPanelHeight by int("MaxPanelHeight", 240, 120..500)
    val accentColor by color("AccentColor", Color4b.LIQUID_BOUNCE)

    internal val panels = mutableListOf<ClickGuiPanel>()
    internal val expandedEntries = hashSetOf<Any>()

    val isInSearchBar: Boolean
        get() = (mc.gui.screen() as? ClickGuiScreen)?.isTyping == true

    fun isClickGuiScreen(screen: Screen?): Boolean = screen is ClickGuiScreen

    internal fun ensurePanelsInitialized() {
        if (panels.isNotEmpty()) {
            return
        }
        val gap = 8f
        val width = panelWidth.toFloat()
        var x = 10f
        var y = 34f
        val maxRowWidth = (mc.window.guiScaledWidth / scale - width - 10f).coerceAtLeast(width)

        for (category in ModuleCategories.entries) {
            panels += ClickGuiPanel(category, x, y, expanded = true)
            x += width + gap
            if (x > maxRowWidth) {
                x = 10f
                y += 160f
            }
        }
    }

    override fun onEnabled() {
        if (!LiquidBounce.isInitialized || !inGame) {
            return
        }
        mc.execute {
            mc.gui.setScreen(ClickGuiScreen())
        }
        super.onEnabled()
    }

    fun sync() = Unit

}

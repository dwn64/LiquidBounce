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

import net.ccbluex.liquidbounce.config.ConfigSystem
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup
import net.ccbluex.liquidbounce.features.misc.SelfDestruct.isDestructed
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.features.module.modules.render.hud.HudArrayList
import net.ccbluex.liquidbounce.features.module.modules.render.hud.HudNotifications
import net.ccbluex.liquidbounce.features.module.modules.render.hud.HudWatermark
import net.ccbluex.liquidbounce.features.module.modules.render.hud.minimap.HudMinimap
import net.ccbluex.liquidbounce.render.engine.type.Color4b

object ModuleHud : ClientModule("HUD", ModuleCategories.RENDER, state = true, hide = true) {

    override val running
        get() = this.enabled && !isDestructed

    override val baseKey: String
        get() = "${ConfigSystem.KEY_PREFIX}.module.hud"

    object Blur : ToggleableValueGroup(ModuleHud, "Blur", enabled = false) {
        val sigma by float("Sigma", 5.0F, 1.0F..15.0F)
        val alphaBlendRange by floatRange("AlphaBlendRange", 0.0F..0.75F, 0.0F..1.0F)
    }

    val accentColor by color("AccentColor", Color4b.LIQUID_BOUNCE)
    val spaceSeperatedNames by boolean("SpaceSeperatedNames", true)

    val isBlurEffectActive: Boolean
        get() = Blur.enabled && !(mc.gui.hud.isHidden && mc.gui.screen() == null)

    init {
        tree(Blur)
        tree(HudWatermark)
        tree(HudArrayList)
        tree(HudNotifications)
        tree(HudMinimap)
    }

}

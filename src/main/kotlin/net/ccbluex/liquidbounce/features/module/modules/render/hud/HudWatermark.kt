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
package net.ccbluex.liquidbounce.features.module.modules.render.hud

import net.ccbluex.liquidbounce.LiquidBounce
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup
import net.ccbluex.liquidbounce.event.events.OverlayRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleHud
import net.ccbluex.liquidbounce.render.drawQuadXYWH
import net.ccbluex.liquidbounce.render.drawRoundedRect
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.utils.entity.ping

object HudWatermark : ToggleableValueGroup(ModuleHud, "Watermark", true) {

    private val showInfo by boolean("ShowInfo", true)
    private val offsetX by int("X", 6, 0..200)
    private val offsetY by int("Y", 6, 0..200)

    private val bgColor = Color4b(14, 16, 22, 185)
    private val borderColor = Color4b(255, 255, 255, 28)
    private val infoColor = Color4b(190, 198, 212, 255)

    @Suppress("unused")
    private val renderHandler = handler<OverlayRenderEvent> { event ->
        if (mc.gui.hud.isHidden) {
            return@handler
        }

        val ctx = event.context
        val accent = ModuleHud.accentColor
        val title = LiquidBounce.CLIENT_NAME
        val suffix = if (showInfo) {
            "  |  ${LiquidBounce.clientVersion}  |  ${mc.fps} FPS  |  ${player.ping}ms"
        } else {
            ""
        }

        val titleW = HudText.measure(title)
        val suffixW = if (suffix.isNotEmpty()) HudText.measure(suffix) else 0f
        val padX = 6f
        val padY = 4f
        val accentW = 2.5f
        val totalW = accentW + padX * 2 + titleW + suffixW
        val totalH = HudText.lineHeight() + padY * 2

        val x = offsetX.toFloat()
        val y = offsetY.toFloat()

        ctx.drawRoundedRect(
            x1 = x,
            y1 = y,
            x2 = x + totalW,
            y2 = y + totalH,
            radius = 3f,
            fillColor = bgColor,
            outlineColor = borderColor,
        )
        ctx.drawQuadXYWH(x, y + 2f, accentW, totalH - 4f, fillColor = accent)

        val textX = x + accentW + padX
        val textY = y + padY
        HudText.draw(ctx, title, textX, textY, color = accent, shadow = true)
        if (suffix.isNotEmpty()) {
            HudText.draw(ctx, suffix, textX + titleW, textY, color = infoColor, shadow = true)
        }
    }

}

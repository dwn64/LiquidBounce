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
package net.ccbluex.liquidbounce.features.module.modules.render.clickgui

import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui
import net.ccbluex.liquidbounce.features.module.modules.render.hud.HudText
import net.ccbluex.liquidbounce.render.drawQuadXYWH
import net.ccbluex.liquidbounce.render.drawRoundedRect
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.withScissor
import net.ccbluex.liquidbounce.utils.input.InputBind
import net.minecraft.client.gui.GuiGraphicsExtractor

internal data class ClickGuiRenderState(
    val mouseX: Float,
    val mouseY: Float,
    val expanded: Set<Any>,
    val listeningBind: Value<InputBind>?,
    val editingText: Value<String>?,
    val editingBuffer: String,
)

internal object ClickGuiPalette {
    val panelBg = Color4b(16, 18, 25, 225)
    val headerBg = Color4b(24, 28, 39, 245)
    val rowHoverBg = Color4b(255, 255, 255, 18)
    val settingBg = Color4b(12, 14, 20, 210)
    val borderColor = Color4b(255, 255, 255, 32)
    val textPrimary = Color4b(235, 240, 248, 255)
    val textMuted = Color4b(150, 160, 178, 255)
    val sliderTrack = Color4b(40, 46, 62, 255)
    val toggleOff = Color4b(55, 62, 78, 255)
}

internal object ClickGuiRenderer {

    fun drawSearchBar(
        ctx: GuiGraphicsExtractor,
        screenWidth: Float,
        query: String,
        focused: Boolean,
    ) {
        val barW = 190f
        val barH = 18f
        val x = (screenWidth - barW) * 0.5f
        val y = 8f
        val outline = if (focused) ModuleClickGui.accentColor else ClickGuiPalette.borderColor

        ctx.drawRoundedRect(
            x1 = x,
            y1 = y,
            x2 = x + barW,
            y2 = y + barH,
            radius = 4f,
            fillColor = ClickGuiPalette.headerBg,
            outlineColor = outline,
        )

        val display = if (query.isEmpty() && !focused) "Search modules..." else query + if (focused) "_" else ""
        val color = if (query.isEmpty() && !focused) ClickGuiPalette.textMuted else ClickGuiPalette.textPrimary
        HudText.draw(ctx, display, x + 6f, y + 5f, color = color, shadow = false)
    }

    fun drawPanel(
        ctx: GuiGraphicsExtractor,
        panel: ClickGuiPanel,
        rows: List<ClickGuiRow>,
        width: Float,
        maxHeight: Float,
        state: ClickGuiRenderState,
    ) {
        val bodyH = panel.bodyHeight(rows, maxHeight)
        val totalH = ClickGuiPanel.HEADER_HEIGHT + bodyH
        val accent = ModuleClickGui.accentColor

        ctx.drawRoundedRect(
            x1 = panel.x,
            y1 = panel.y,
            x2 = panel.x + width,
            y2 = panel.y + totalH,
            radius = 3f,
            fillColor = ClickGuiPalette.panelBg,
            outlineColor = ClickGuiPalette.borderColor,
        )
        ctx.drawQuadXYWH(panel.x, panel.y, width, ClickGuiPanel.HEADER_HEIGHT, fillColor = ClickGuiPalette.headerBg)
        ctx.drawQuadXYWH(panel.x, panel.y + ClickGuiPanel.HEADER_HEIGHT - 1.5f, width, 1.5f, fillColor = accent)

        HudText.draw(
            ctx = ctx,
            text = panel.category.tag,
            x = panel.x + 6f,
            y = panel.y + 4.5f,
            color = ClickGuiPalette.textPrimary,
            shadow = true,
        )
        val indicator = if (panel.expanded) "-" else "+"
        val indW = HudText.measure(indicator)
        HudText.draw(
            ctx = ctx,
            text = indicator,
            x = panel.x + width - indW - 6f,
            y = panel.y + 4.5f,
            color = ClickGuiPalette.textMuted,
            shadow = false,
        )

        if (bodyH <= 0f) {
            return
        }

        val bodyTop = panel.y + ClickGuiPanel.HEADER_HEIGHT
        ctx.withScissor(panel.x, bodyTop, panel.x + width, bodyTop + bodyH) {
            var y = bodyTop - panel.scroll
            for (row in rows) {
                if (y + row.height >= bodyTop && y <= bodyTop + bodyH) {
                    ClickGuiRowRenderer.drawRow(ctx, row, panel.x, y, width, state)
                }
                y += row.height
            }
        }

        drawScrollbar(ctx, panel, rows, width, bodyTop, bodyH)
    }

    private fun drawScrollbar(
        ctx: GuiGraphicsExtractor,
        panel: ClickGuiPanel,
        rows: List<ClickGuiRow>,
        width: Float,
        bodyTop: Float,
        bodyH: Float,
    ) {
        val contentH = panel.totalContentHeight(rows)
        if (contentH <= bodyH) {
            return
        }
        val thumbH = (bodyH * bodyH / contentH).coerceAtLeast(14f)
        val progress = panel.scroll / (contentH - bodyH)
        val thumbY = bodyTop + (bodyH - thumbH) * progress
        ctx.drawQuadXYWH(panel.x + width - 2.5f, thumbY, 2f, thumbH, fillColor = ModuleClickGui.accentColor.fade(0.7f))
    }

}

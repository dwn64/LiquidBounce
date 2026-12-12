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

import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup
import net.ccbluex.liquidbounce.event.events.OverlayRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleHud
import net.ccbluex.liquidbounce.render.drawQuadXYWH
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.utils.rainbow
import net.ccbluex.liquidbounce.render.utils.shiftHue

object HudArrayList : ToggleableValueGroup(ModuleHud, "ArrayList", true) {

    private val showTags by boolean("Tags", true)
    private val rainbowMode by boolean("Rainbow", false)
    private val background by boolean("Background", true)
    private val marginX by int("MarginX", 4, 0..100)
    private val marginY by int("MarginY", 4, 0..100)

    private val bgColor = Color4b(14, 16, 22, 165)
    private val tagColor = Color4b(170, 176, 190, 255)

    private data class Entry(
        val name: String,
        val tag: String?,
        val nameWidth: Float,
        val totalWidth: Float,
    )

    @Suppress("unused")
    private val renderHandler = handler<OverlayRenderEvent> { event ->
        if (mc.gui.hud.isHidden) {
            return@handler
        }

        val entries = collectEntries()
        if (entries.isEmpty()) {
            return@handler
        }

        val ctx = event.context
        val screenW = mc.window.guiScaledWidth.toFloat()
        val lineH = HudText.lineHeight()
        val rowH = lineH + 4f
        val padX = 4f
        val barW = 2f
        val accent = ModuleHud.accentColor
        var y = marginY.toFloat()

        for ((index, entry) in entries.withIndex()) {
            val rowColor = if (rainbowMode) shiftHue(rainbow(), index * 12) else accent
            val boxW = entry.totalWidth + padX * 2 + barW
            val x = screenW - marginX - boxW

            if (background) {
                ctx.drawQuadXYWH(x, y, boxW, rowH, fillColor = bgColor)
            }
            ctx.drawQuadXYWH(x + boxW - barW, y, barW, rowH, fillColor = rowColor)

            val textX = x + padX
            val textY = y + 2f
            HudText.draw(ctx, entry.name, textX, textY, color = rowColor, shadow = true)
            if (entry.tag != null) {
                HudText.draw(ctx, entry.tag, textX + entry.nameWidth, textY, color = tagColor, shadow = true)
            }
            y += rowH
        }
    }

    private fun collectEntries(): List<Entry> {
        val spaced = ModuleHud.spaceSeperatedNames
        return ModuleManager.mapNotNull { module ->
            if (!module.enabled || module.hidden) {
                return@mapNotNull null
            }
            val displayName = HudText.formatSpaced(module.name, spaced)
            val rawTag = if (showTags) module.tag?.takeIf(String::isNotBlank) else null
            val formattedTag = rawTag?.let { " $it" }
            val nameW = HudText.measure(displayName)
            val tagW = formattedTag?.let(HudText::measure) ?: 0f
            Entry(displayName, formattedTag, nameW, nameW + tagW)
        }.sortedByDescending { it.totalWidth }
    }

}

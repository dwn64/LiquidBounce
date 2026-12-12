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

import net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui
import net.ccbluex.liquidbounce.features.module.modules.render.hud.HudText
import net.ccbluex.liquidbounce.render.drawQuadXYWH
import net.ccbluex.liquidbounce.render.drawRoundedRect
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.minecraft.client.gui.GuiGraphicsExtractor
import java.awt.Color
import java.util.Locale

internal object ClickGuiRowRenderer {

    fun drawRow(
        ctx: GuiGraphicsExtractor,
        row: ClickGuiRow,
        x: Float,
        y: Float,
        width: Float,
        state: ClickGuiRenderState,
    ) {
        val hovered = state.mouseX in x..(x + width) && state.mouseY in y..(y + row.height)
        if (row.depth > 0) {
            ctx.drawQuadXYWH(x, y, width, row.height, fillColor = ClickGuiPalette.settingBg)
        }
        if (hovered) {
            ctx.drawQuadXYWH(x, y, width, row.height, fillColor = ClickGuiPalette.rowHoverBg)
        }

        when (row) {
            is ClickGuiRow.ModuleRow -> drawModuleRow(ctx, row, x, y, width, state)
            is ClickGuiRow.GroupRow -> drawGroupRow(ctx, row, x, y, width, state)
            is ClickGuiRow.ModeRow -> drawModeRow(ctx, row, x, y, width, state)
            is ClickGuiRow.BooleanRow -> drawBooleanRow(ctx, row, x, y, width)
            is ClickGuiRow.IntSliderRow -> ClickGuiSliderRenderer.drawIntSlider(ctx, row, x, y, width)
            is ClickGuiRow.FloatSliderRow -> ClickGuiSliderRenderer.drawFloatSlider(ctx, row, x, y, width)
            is ClickGuiRow.IntRangeRow -> ClickGuiSliderRenderer.drawIntRange(ctx, row, x, y, width)
            is ClickGuiRow.FloatRangeRow -> ClickGuiSliderRenderer.drawFloatRange(ctx, row, x, y, width)
            is ClickGuiRow.ChoiceRow -> drawKeyValueRow(
                ctx, row.value.name, row.value.get().tag, x, y, width, row.depth, ModuleClickGui.accentColor
            )
            is ClickGuiRow.MultiChoiceRow -> {
                val marker = if (row.value in state.expanded) "v" else ">"
                drawKeyValueRow(
                    ctx, row.value.name, "${row.value.get().size} $marker", x, y, width, row.depth,
                    ClickGuiPalette.textMuted,
                )
            }
            is ClickGuiRow.MultiChoiceOptionRow -> drawMultiOptionRow(ctx, row, x, y)
            is ClickGuiRow.ColorRow -> ClickGuiSliderRenderer.drawColorRow(ctx, row, x, y, width)
            is ClickGuiRow.BindRow -> drawBindRow(ctx, row, x, y, width, state)
            is ClickGuiRow.TextRow -> drawTextRow(ctx, row, x, y, width, state)
        }
    }

    private fun drawModuleRow(
        ctx: GuiGraphicsExtractor,
        row: ClickGuiRow.ModuleRow,
        x: Float,
        y: Float,
        width: Float,
        state: ClickGuiRenderState,
    ) {
        val module = row.module
        val accent = ModuleClickGui.accentColor
        if (module.enabled) {
            ctx.drawQuadXYWH(x, y, width, row.height, fillColor = accent.fade(0.22f))
            ctx.drawQuadXYWH(x, y, 2f, row.height, fillColor = accent)
        }

        val nameColor = if (module.enabled) ClickGuiPalette.textPrimary else ClickGuiPalette.textMuted
        HudText.draw(ctx, module.name, x + 6f, y + 3.5f, color = nameColor, shadow = false)

        val expandedMarker = if (module in state.expanded) "v" else ">"
        val rightText = if (state.listeningBind === module.bindValue) {
            "[...]"
        } else if (!module.bind.isUnbound) {
            "[${module.bind.boundKey.displayName.string}] $expandedMarker"
        } else {
            expandedMarker
        }
        val rightW = HudText.measure(rightText, scale = 0.85f)
        HudText.draw(
            ctx = ctx,
            text = rightText,
            x = x + width - rightW - 5f,
            y = y + 4f,
            color = if (state.listeningBind === module.bindValue) accent else ClickGuiPalette.textMuted,
            shadow = false,
            scale = 0.85f,
        )
    }

    private fun drawGroupRow(
        ctx: GuiGraphicsExtractor,
        row: ClickGuiRow.GroupRow,
        x: Float,
        y: Float,
        width: Float,
        state: ClickGuiRenderState,
    ) {
        val indent = 6f + row.depth * 6f
        val toggle = row.toggleable
        val labelColor = if (toggle == null || toggle.enabled) {
            ClickGuiPalette.textPrimary
        } else {
            ClickGuiPalette.textMuted
        }
        val marker = if (row.group in state.expanded) "v" else ">"

        val textX = if (toggle != null) {
            val dotColor = if (toggle.enabled) ModuleClickGui.accentColor else ClickGuiPalette.toggleOff
            ctx.drawQuadXYWH(x + indent, y + 4f, 5f, 5f, fillColor = dotColor)
            x + indent + 8f
        } else {
            x + indent
        }
        HudText.draw(ctx, row.group.name, textX, y + 2.5f, color = labelColor, shadow = false, scale = 0.9f)

        val mw = HudText.measure(marker, scale = 0.85f)
        HudText.draw(
            ctx = ctx,
            text = marker,
            x = x + width - mw - 5f,
            y = y + 3f,
            color = ClickGuiPalette.textMuted,
            shadow = false,
            scale = 0.85f,
        )
    }

    private fun drawModeRow(
        ctx: GuiGraphicsExtractor,
        row: ClickGuiRow.ModeRow,
        x: Float,
        y: Float,
        width: Float,
        state: ClickGuiRenderState,
    ) {
        val marker = if (row.modeGroup in state.expanded) "v" else ">"
        drawKeyValueRow(
            ctx = ctx,
            label = row.modeGroup.name,
            value = "${row.modeGroup.activeMode.tag} $marker",
            x = x,
            y = y,
            width = width,
            depth = row.depth,
            valueColor = ModuleClickGui.accentColor,
        )
    }

    private fun drawBooleanRow(
        ctx: GuiGraphicsExtractor,
        row: ClickGuiRow.BooleanRow,
        x: Float,
        y: Float,
        width: Float,
    ) {
        val indent = 6f + row.depth * 6f
        val enabled = row.value.get()
        HudText.draw(
            ctx = ctx,
            text = row.value.name,
            x = x + indent,
            y = y + 2.5f,
            color = if (enabled) ClickGuiPalette.textPrimary else ClickGuiPalette.textMuted,
            shadow = false,
            scale = 0.9f,
        )
        val boxColor = if (enabled) ModuleClickGui.accentColor else ClickGuiPalette.toggleOff
        ctx.drawRoundedRect(
            x1 = x + width - 14f,
            y1 = y + 3.5f,
            x2 = x + width - 6f,
            y2 = y + 10.5f,
            radius = 1.5f,
            fillColor = boxColor,
        )
    }

    private fun drawMultiOptionRow(
        ctx: GuiGraphicsExtractor,
        row: ClickGuiRow.MultiChoiceOptionRow,
        x: Float,
        y: Float,
    ) {
        val indent = 6f + row.depth * 6f
        val active = row.option in row.value.get()
        val color = if (active) ModuleClickGui.accentColor else ClickGuiPalette.textMuted
        val prefix = if (active) "[x] " else "[ ] "
        HudText.draw(ctx, prefix + row.option.tag, x + indent, y + 2f, color = color, shadow = false, scale = 0.85f)
    }

    private fun drawBindRow(
        ctx: GuiGraphicsExtractor,
        row: ClickGuiRow.BindRow,
        x: Float,
        y: Float,
        width: Float,
        state: ClickGuiRenderState,
    ) {
        val listening = state.listeningBind === row.value
        val bind = row.value.get()
        val text = when {
            listening -> "Press key..."
            bind.isUnbound -> "None"
            else -> bind.boundKey.displayName.string
        }
        val color = if (listening) ModuleClickGui.accentColor else ClickGuiPalette.textMuted
        drawKeyValueRow(ctx, row.value.name, text, x, y, width, row.depth, color)
    }

    private fun drawTextRow(
        ctx: GuiGraphicsExtractor,
        row: ClickGuiRow.TextRow,
        x: Float,
        y: Float,
        width: Float,
        state: ClickGuiRenderState,
    ) {
        val editing = state.editingText === row.value
        val display = if (editing) "${state.editingBuffer}_" else row.value.get().take(16)
        val color = if (editing) ModuleClickGui.accentColor else ClickGuiPalette.textMuted
        drawKeyValueRow(ctx, row.value.name, display, x, y, width, row.depth, color)
    }

    @Suppress("detekt:LongParameterList")
    private fun drawKeyValueRow(
        ctx: GuiGraphicsExtractor,
        label: String,
        value: String,
        x: Float,
        y: Float,
        width: Float,
        depth: Int,
        valueColor: Color4b,
    ) {
        val indent = 6f + depth * 6f
        HudText.draw(
            ctx = ctx,
            text = label,
            x = x + indent,
            y = y + 2.5f,
            color = ClickGuiPalette.textPrimary,
            shadow = false,
            scale = 0.9f,
        )
        val vw = HudText.measure(value, scale = 0.85f)
        HudText.draw(ctx, value, x + width - vw - 5f, y + 2.5f, color = valueColor, shadow = false, scale = 0.85f)
    }

}

internal object ClickGuiSliderRenderer {

    fun drawIntSlider(ctx: GuiGraphicsExtractor, row: ClickGuiRow.IntSliderRow, x: Float, y: Float, width: Float) {
        val min = row.range.first.toFloat()
        val max = row.range.last.toFloat()
        drawBar(
            ctx = ctx,
            label = row.value.name,
            valueText = "${row.value.get()}${row.value.suffix}",
            startFrac = 0f,
            endFrac = fraction(row.value.get().toFloat(), min, max),
            x = x,
            y = y,
            width = width,
            depth = row.depth,
        )
    }

    fun drawFloatSlider(ctx: GuiGraphicsExtractor, row: ClickGuiRow.FloatSliderRow, x: Float, y: Float, width: Float) {
        drawBar(
            ctx = ctx,
            label = row.value.name,
            valueText = "${formatFloat(row.value.get())}${row.value.suffix}",
            startFrac = 0f,
            endFrac = fraction(row.value.get(), row.range.start, row.range.endInclusive),
            x = x,
            y = y,
            width = width,
            depth = row.depth,
        )
    }

    fun drawIntRange(ctx: GuiGraphicsExtractor, row: ClickGuiRow.IntRangeRow, x: Float, y: Float, width: Float) {
        val v = row.value.get()
        val min = row.range.first.toFloat()
        val max = row.range.last.toFloat()
        drawBar(
            ctx = ctx,
            label = row.value.name,
            valueText = "${v.first}..${v.last}${row.value.suffix}",
            startFrac = fraction(v.first.toFloat(), min, max),
            endFrac = fraction(v.last.toFloat(), min, max),
            x = x,
            y = y,
            width = width,
            depth = row.depth,
        )
    }

    fun drawFloatRange(ctx: GuiGraphicsExtractor, row: ClickGuiRow.FloatRangeRow, x: Float, y: Float, width: Float) {
        val v = row.value.get()
        drawBar(
            ctx = ctx,
            label = row.value.name,
            valueText = "${formatFloat(v.start)}..${formatFloat(v.endInclusive)}${row.value.suffix}",
            startFrac = fraction(v.start, row.range.start, row.range.endInclusive),
            endFrac = fraction(v.endInclusive, row.range.start, row.range.endInclusive),
            x = x,
            y = y,
            width = width,
            depth = row.depth,
        )
    }

    fun drawColorRow(ctx: GuiGraphicsExtractor, row: ClickGuiRow.ColorRow, x: Float, y: Float, width: Float) {
        val indent = 6f + row.depth * 6f
        val current = row.value.get()
        HudText.draw(
            ctx = ctx,
            text = row.value.name,
            x = x + indent,
            y = y + 2f,
            color = ClickGuiPalette.textPrimary,
            shadow = false,
            scale = 0.85f,
        )
        ctx.drawQuadXYWH(
            x = x + width - 16f,
            y = y + 2f,
            w = 10f,
            h = 7f,
            fillColor = current,
            outlineColor = ClickGuiPalette.borderColor,
        )

        val barX = x + indent
        val barW = (width - indent - 6f).coerceAtLeast(12f)
        val barY = y + 13f
        val segments = 12
        val segW = barW / segments
        for (i in 0 until segments) {
            val c = Color4b.ofHSB(i.toFloat() / segments, 1f, 1f)
            ctx.drawQuadXYWH(barX + i * segW, barY, segW + 0.5f, 4f, fillColor = c)
        }
        val hsb = Color.RGBtoHSB(current.r, current.g, current.b, null)
        ctx.drawQuadXYWH(barX + barW * hsb[0] - 1f, barY - 1f, 2f, 6f, fillColor = Color4b.WHITE)
    }

    @Suppress("detekt:LongParameterList")
    private fun drawBar(
        ctx: GuiGraphicsExtractor,
        label: String,
        valueText: String,
        startFrac: Float,
        endFrac: Float,
        x: Float,
        y: Float,
        width: Float,
        depth: Int,
    ) {
        val indent = 6f + depth * 6f
        HudText.draw(
            ctx = ctx,
            text = label,
            x = x + indent,
            y = y + 2f,
            color = ClickGuiPalette.textPrimary,
            shadow = false,
            scale = 0.85f,
        )
        val valW = HudText.measure(valueText, scale = 0.85f)
        HudText.draw(
            ctx = ctx,
            text = valueText,
            x = x + width - valW - 5f,
            y = y + 2f,
            color = ClickGuiPalette.textMuted,
            shadow = false,
            scale = 0.85f,
        )

        val barX = x + indent
        val barW = (width - indent - 6f).coerceAtLeast(10f)
        val barY = y + 13f
        val left = barX + barW * startFrac.coerceIn(0f, 1f)
        val right = barX + barW * endFrac.coerceIn(0f, 1f)
        ctx.drawQuadXYWH(barX, barY, barW, 3f, fillColor = ClickGuiPalette.sliderTrack)
        val fillW = if (startFrac == 0f) right - left else (right - left).coerceAtLeast(2f)
        ctx.drawQuadXYWH(left, barY, fillW, 3f, fillColor = ModuleClickGui.accentColor)
    }

    private fun fraction(value: Float, min: Float, max: Float): Float =
        if (max <= min) 0f else ((value - min) / (max - min)).coerceIn(0f, 1f)

    private fun formatFloat(value: Float): String = String.format(Locale.US, "%.2f", value)

}

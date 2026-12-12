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

import com.mojang.blaze3d.platform.InputConstants
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.list.ChoiceListValue
import net.ccbluex.liquidbounce.config.types.list.MultiChoiceListValue
import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.utils.input.InputBind
import java.awt.Color
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class ClickGuiDragTarget(
    val row: ClickGuiRow,
    val panelX: Float,
    val width: Float,
    val pickEnd: Boolean,
)

internal class ClickGuiInteraction {

    var searchQuery: String = ""
    var searchFocused: Boolean = false
    var draggingRow: ClickGuiDragTarget? = null
    var listeningBind: Value<InputBind>? = null
    var editingText: Value<String>? = null
    var editingBuffer: String = ""

    fun handleSearchKey(key: Int, onClose: () -> Unit) {
        when (key) {
            InputConstants.KEY_ESCAPE -> {
                searchFocused = false
                if (searchQuery.isNotEmpty()) {
                    searchQuery = ""
                } else {
                    onClose()
                }
            }
            InputConstants.KEY_BACKSPACE -> {
                if (searchQuery.isNotEmpty()) {
                    searchQuery = searchQuery.dropLast(1)
                }
            }
            InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> searchFocused = false
        }
    }

    fun commitTextEdit() {
        val target = editingText ?: return
        target.set(editingBuffer)
        editingText = null
    }

    fun handleTextKey(key: Int) {
        when (key) {
            InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> commitTextEdit()
            InputConstants.KEY_ESCAPE -> editingText = null
            InputConstants.KEY_BACKSPACE -> {
                if (editingBuffer.isNotEmpty()) {
                    editingBuffer = editingBuffer.dropLast(1)
                }
            }
        }
    }

    fun handleRowClick(
        panel: ClickGuiPanel,
        rows: List<ClickGuiRow>,
        mx: Float,
        my: Float,
        panelW: Float,
        button: Int,
    ) {
        var y = panel.y + ClickGuiPanel.HEADER_HEIGHT - panel.scroll
        for (row in rows) {
            if (my in y..(y + row.height)) {
                clickRow(row, panel.x, panelW, mx, button)
                return
            }
            y += row.height
        }
    }

    fun applyDrag(target: ClickGuiDragTarget, mx: Float) {
        val frac = computeFraction(target.row.depth, target.panelX, target.width, mx)
        when (val row = target.row) {
            is ClickGuiRow.IntSliderRow -> {
                val value = (row.range.first + (row.range.last - row.range.first) * frac).roundToInt()
                row.value.set(value.coerceIn(row.range.first, row.range.last))
            }
            is ClickGuiRow.FloatSliderRow -> {
                val raw = row.range.start + (row.range.endInclusive - row.range.start) * frac
                val rounded = (raw * 100f).roundToInt() / 100f
                row.value.set(rounded.coerceIn(row.range.start, row.range.endInclusive))
            }
            is ClickGuiRow.IntRangeRow -> {
                val cur = row.value.get()
                val picked = (row.range.first + (row.range.last - row.range.first) * frac).roundToInt()
                    .coerceIn(row.range.first, row.range.last)
                val updated = if (target.pickEnd) {
                    cur.first..picked.coerceAtLeast(cur.first)
                } else {
                    picked.coerceAtMost(cur.last)..cur.last
                }
                row.value.set(updated)
            }
            is ClickGuiRow.FloatRangeRow -> {
                val cur = row.value.get()
                val raw = row.range.start + (row.range.endInclusive - row.range.start) * frac
                val picked = ((raw * 100f).roundToInt() / 100f).coerceIn(row.range.start, row.range.endInclusive)
                val updated = if (target.pickEnd) {
                    cur.start..picked.coerceAtLeast(cur.start)
                } else {
                    picked.coerceAtMost(cur.endInclusive)..cur.endInclusive
                }
                row.value.set(updated)
            }
            is ClickGuiRow.ColorRow -> {
                val cur = row.value.get()
                val hsb = Color.RGBtoHSB(cur.r, cur.g, cur.b, null)
                val sat = if (hsb[1] < 0.05f) 1f else hsb[1]
                val bri = if (hsb[2] < 0.05f) 1f else hsb[2]
                row.value.set(Color4b.ofHSB(frac, sat, bri, cur.a / 255f))
            }
            else -> Unit
        }
    }

    @Suppress("detekt:CyclomaticComplexMethod")
    private fun clickRow(row: ClickGuiRow, panelX: Float, width: Float, mx: Float, button: Int) {
        val expanded = ModuleClickGui.expandedEntries
        when (row) {
            is ClickGuiRow.ModuleRow -> when (button) {
                InputConstants.MOUSE_BUTTON_LEFT -> row.module.enabled = !row.module.enabled
                InputConstants.MOUSE_BUTTON_RIGHT -> toggleExpanded(expanded, row.module)
                InputConstants.MOUSE_BUTTON_MIDDLE -> listeningBind = row.module.bindValue
            }
            is ClickGuiRow.GroupRow -> {
                val toggle = row.toggleable
                if (button == InputConstants.MOUSE_BUTTON_LEFT && toggle != null) {
                    toggle.enabled = !toggle.enabled
                } else {
                    toggleExpanded(expanded, row.group)
                }
            }
            is ClickGuiRow.ModeRow -> {
                if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    toggleExpanded(expanded, row.modeGroup)
                } else {
                    val modes = row.modeGroup.modes
                    val nextIndex = (modes.indexOf(row.modeGroup.activeMode) + 1) % modes.size
                    row.modeGroup.setByString(modes[nextIndex].tag)
                }
            }
            is ClickGuiRow.BooleanRow -> row.value.set(!row.value.get())
            is ClickGuiRow.ChoiceRow -> cycleChoice(row.value, forward = button != InputConstants.MOUSE_BUTTON_RIGHT)
            is ClickGuiRow.MultiChoiceRow -> toggleExpanded(expanded, row.value)
            is ClickGuiRow.MultiChoiceOptionRow -> toggleMultiOption(row.value, row.option)
            is ClickGuiRow.BindRow -> listeningBind = row.value
            is ClickGuiRow.TextRow -> {
                editingText = row.value
                editingBuffer = row.value.get()
            }
            is ClickGuiRow.IntSliderRow,
            is ClickGuiRow.FloatSliderRow,
            is ClickGuiRow.ColorRow -> {
                val target = ClickGuiDragTarget(row, panelX, width, pickEnd = false)
                draggingRow = target
                applyDrag(target, mx)
            }
            is ClickGuiRow.IntRangeRow,
            is ClickGuiRow.FloatRangeRow -> startRangeDrag(row, panelX, width, mx)
        }
    }

    private fun startRangeDrag(row: ClickGuiRow, panelX: Float, width: Float, mx: Float) {
        val frac = computeFraction(row.depth, panelX, width, mx)
        val pickEnd = when (row) {
            is ClickGuiRow.IntRangeRow -> {
                val v = row.value.get()
                val min = row.range.first.toFloat()
                val span = (row.range.last - row.range.first).coerceAtLeast(1).toFloat()
                abs(frac - (v.last - min) / span) < abs(frac - (v.first - min) / span)
            }
            is ClickGuiRow.FloatRangeRow -> {
                val v = row.value.get()
                val span = (row.range.endInclusive - row.range.start).coerceAtLeast(1e-5f)
                abs(frac - (v.endInclusive - row.range.start) / span) < abs(frac - (v.start - row.range.start) / span)
            }
            else -> false
        }
        val target = ClickGuiDragTarget(row, panelX, width, pickEnd)
        draggingRow = target
        applyDrag(target, mx)
    }

    private fun computeFraction(depth: Int, panelX: Float, width: Float, mx: Float): Float {
        val barX = panelX + 6f + depth * 6f
        val barW = (width - (6f + depth * 6f) - 6f).coerceAtLeast(10f)
        return ((mx - barX) / barW).coerceIn(0f, 1f)
    }

}

private fun <T : Tagged> cycleChoice(value: ChoiceListValue<T>, forward: Boolean) {
    val list = value.choices.toList()
    if (list.isEmpty()) {
        return
    }
    val idx = list.indexOf(value.get()).coerceAtLeast(0)
    val next = if (forward) (idx + 1) % list.size else (idx - 1 + list.size) % list.size
    value.set(list[next])
}

@Suppress("UNCHECKED_CAST")
private fun <T : Tagged> toggleMultiOption(value: MultiChoiceListValue<T>, option: Tagged) {
    value.toggle(option as T)
}

private fun toggleExpanded(expanded: MutableSet<Any>, key: Any) {
    if (!expanded.remove(key)) {
        expanded.add(key)
    }
}

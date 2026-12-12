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

import net.ccbluex.liquidbounce.config.types.RangedValue
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.group.ModeValueGroup
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup
import net.ccbluex.liquidbounce.config.types.group.ValueGroup
import net.ccbluex.liquidbounce.config.types.list.ChoiceListValue
import net.ccbluex.liquidbounce.config.types.list.MultiChoiceListValue
import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.utils.input.InputBind

internal sealed interface ClickGuiRow {
    val height: Float
    val depth: Int

    data class ModuleRow(val module: ClientModule) : ClickGuiRow {
        override val height: Float get() = MODULE_ROW_HEIGHT
        override val depth: Int get() = 0
    }

    data class GroupRow(
        val group: ValueGroup,
        val toggleable: ToggleableValueGroup?,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = VALUE_ROW_HEIGHT
    }

    data class ModeRow(
        val modeGroup: ModeValueGroup<*>,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = VALUE_ROW_HEIGHT
    }

    data class BooleanRow(
        val value: Value<Boolean>,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = VALUE_ROW_HEIGHT
    }

    data class IntSliderRow(
        val value: RangedValue<Int>,
        val range: IntRange,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = SLIDER_ROW_HEIGHT
    }

    data class FloatSliderRow(
        val value: RangedValue<Float>,
        val range: ClosedFloatingPointRange<Float>,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = SLIDER_ROW_HEIGHT
    }

    data class IntRangeRow(
        val value: RangedValue<IntRange>,
        val range: IntRange,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = SLIDER_ROW_HEIGHT
    }

    data class FloatRangeRow(
        val value: RangedValue<ClosedFloatingPointRange<Float>>,
        val range: ClosedFloatingPointRange<Float>,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = SLIDER_ROW_HEIGHT
    }

    data class ChoiceRow(
        val value: ChoiceListValue<*>,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = VALUE_ROW_HEIGHT
    }

    data class MultiChoiceRow(
        val value: MultiChoiceListValue<*>,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = VALUE_ROW_HEIGHT
    }

    data class MultiChoiceOptionRow(
        val value: MultiChoiceListValue<*>,
        val option: Tagged,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = OPTION_ROW_HEIGHT
    }

    data class ColorRow(
        val value: Value<Color4b>,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = COLOR_ROW_HEIGHT
    }

    data class BindRow(
        val value: Value<InputBind>,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = VALUE_ROW_HEIGHT
    }

    data class TextRow(
        val value: Value<String>,
        override val depth: Int,
    ) : ClickGuiRow {
        override val height: Float get() = VALUE_ROW_HEIGHT
    }

    companion object {
        const val MODULE_ROW_HEIGHT = 16f
        const val VALUE_ROW_HEIGHT = 14f
        const val OPTION_ROW_HEIGHT = 13f
        const val SLIDER_ROW_HEIGHT = 20f
        const val COLOR_ROW_HEIGHT = 22f
    }
}

internal fun buildPanelRows(
    modules: List<ClientModule>,
    expanded: Set<Any>,
    searchQuery: String,
): List<ClickGuiRow> {
    val query = searchQuery.trim()
    val rows = ArrayList<ClickGuiRow>(modules.size * 2)
    for (module in modules) {
        if (query.isNotEmpty() && !module.name.contains(query, ignoreCase = true)) {
            continue
        }
        rows += ClickGuiRow.ModuleRow(module)
        if (module in expanded) {
            appendGroupChildren(rows, module, depth = 1, skipToggleName = true, expanded = expanded)
        }
    }
    return rows
}

private fun appendGroupChildren(
    rows: MutableList<ClickGuiRow>,
    group: ValueGroup,
    depth: Int,
    skipToggleName: Boolean,
    expanded: Set<Any>,
) {
    for (value in group.inner) {
        if (value.notAnOption) {
            continue
        }
        if (skipToggleName && value.name == "Enabled") {
            continue
        }
        appendValue(rows, value, depth, expanded)
    }
}

@Suppress("UNCHECKED_CAST", "detekt:CyclomaticComplexMethod")
private fun appendValue(
    rows: MutableList<ClickGuiRow>,
    value: Value<*>,
    depth: Int,
    expanded: Set<Any>,
) {
    when (value) {
        is ModeValueGroup<*> -> {
            rows += ClickGuiRow.ModeRow(value, depth)
            if (value in expanded) {
                appendGroupChildren(rows, value.activeMode, depth + 1, skipToggleName = false, expanded = expanded)
            }
        }
        is ToggleableValueGroup -> {
            rows += ClickGuiRow.GroupRow(value, value, depth)
            if (value in expanded) {
                appendGroupChildren(rows, value, depth + 1, skipToggleName = true, expanded = expanded)
            }
        }
        is ValueGroup -> {
            rows += ClickGuiRow.GroupRow(value, null, depth)
            if (value in expanded) {
                appendGroupChildren(rows, value, depth + 1, skipToggleName = false, expanded = expanded)
            }
        }
        is ChoiceListValue<*> -> rows += ClickGuiRow.ChoiceRow(value, depth)
        is MultiChoiceListValue<*> -> {
            rows += ClickGuiRow.MultiChoiceRow(value, depth)
            if (value in expanded) {
                for (option in value.choices) {
                    rows += ClickGuiRow.MultiChoiceOptionRow(value, option, depth + 1)
                }
            }
        }
        is RangedValue<*> -> appendRangedValue(rows, value, depth)
        else -> appendScalarValue(rows, value, depth)
    }
}

@Suppress("UNCHECKED_CAST")
private fun appendRangedValue(rows: MutableList<ClickGuiRow>, value: RangedValue<*>, depth: Int) {
    val current = value.get()
    val range = value.range
    when {
        current is Int && range is IntRange ->
            rows += ClickGuiRow.IntSliderRow(value as RangedValue<Int>, range, depth)
        current is Float && range is ClosedFloatingPointRange<*> ->
            rows += ClickGuiRow.FloatSliderRow(
                value as RangedValue<Float>,
                range as ClosedFloatingPointRange<Float>,
                depth,
            )
        current is IntRange && range is IntRange ->
            rows += ClickGuiRow.IntRangeRow(value as RangedValue<IntRange>, range, depth)
        current is ClosedFloatingPointRange<*> && range is ClosedFloatingPointRange<*> ->
            rows += ClickGuiRow.FloatRangeRow(
                value as RangedValue<ClosedFloatingPointRange<Float>>,
                range as ClosedFloatingPointRange<Float>,
                depth,
            )
    }
}

@Suppress("UNCHECKED_CAST")
private fun appendScalarValue(rows: MutableList<ClickGuiRow>, value: Value<*>, depth: Int) {
    when (value.get()) {
        is Boolean -> rows += ClickGuiRow.BooleanRow(value as Value<Boolean>, depth)
        is Color4b -> rows += ClickGuiRow.ColorRow(value as Value<Color4b>, depth)
        is InputBind -> rows += ClickGuiRow.BindRow(value as Value<InputBind>, depth)
        is String -> rows += ClickGuiRow.TextRow(value as Value<String>, depth)
    }
}

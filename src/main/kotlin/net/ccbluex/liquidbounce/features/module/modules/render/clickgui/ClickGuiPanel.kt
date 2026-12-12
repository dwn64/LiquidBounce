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

import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategory
import net.ccbluex.liquidbounce.features.module.ModuleManager

internal class ClickGuiPanel(
    val category: ModuleCategory,
    var x: Float,
    var y: Float,
    var expanded: Boolean = true,
) {

    var scroll: Float = 0f

    val modules: List<ClientModule>
        get() = ModuleManager.filter { it.category == category }

    fun headerContains(mx: Float, my: Float, width: Float): Boolean =
        mx in x..(x + width) && my in y..(y + HEADER_HEIGHT)

    fun bodyHeight(rows: List<ClickGuiRow>, maxHeight: Float): Float {
        if (!expanded || rows.isEmpty()) {
            return 0f
        }
        return totalContentHeight(rows).coerceAtMost(maxHeight)
    }

    fun totalContentHeight(rows: List<ClickGuiRow>): Float {
        var total = 0f
        for (row in rows) {
            total += row.height
        }
        return total
    }

    fun clampScroll(rows: List<ClickGuiRow>, maxHeight: Float) {
        val overflow = (totalContentHeight(rows) - maxHeight).coerceAtLeast(0f)
        scroll = scroll.coerceIn(0f, overflow)
    }

    fun bodyContains(mx: Float, my: Float, width: Float, bodyH: Float): Boolean =
        expanded && bodyH > 0f && mx in x..(x + width) && my in (y + HEADER_HEIGHT)..(y + HEADER_HEIGHT + bodyH)

    companion object {
        const val HEADER_HEIGHT = 18f
    }

}

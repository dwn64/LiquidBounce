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

import net.ccbluex.liquidbounce.render.FontManager
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.utils.client.mc
import net.ccbluex.liquidbounce.utils.text.asPlainText
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component

internal object HudText {

    fun lineHeight(): Float = mc.font.lineHeight.toFloat()

    fun measure(text: String, scale: Float = 1f): Float = measure(text.asPlainText(), scale)

    fun measure(text: Component, scale: Float = 1f): Float {
        return if (FontManager.isLoaded) {
            val renderer = FontManager.FONT_RENDERER
            renderer.getStringWidth(text, scale = renderer.scaleToVanillaFont * scale)
        } else {
            mc.font.width(text) * scale
        }
    }

    fun draw(
        ctx: GuiGraphicsExtractor,
        text: String,
        x: Float,
        y: Float,
        color: Color4b = Color4b.WHITE,
        shadow: Boolean = true,
        scale: Float = 1f,
    ): Float = draw(
        ctx = ctx,
        text = text.asPlainText(),
        x = x,
        y = y,
        color = color,
        shadow = shadow,
        scale = scale,
    )

    @Suppress("detekt:LongParameterList")
    fun draw(
        ctx: GuiGraphicsExtractor,
        text: Component,
        x: Float,
        y: Float,
        color: Color4b = Color4b.WHITE,
        shadow: Boolean = true,
        scale: Float = 1f,
    ): Float {
        if (FontManager.isLoaded) {
            val renderer = FontManager.FONT_RENDERER
            return renderer.draw(
                ctx = ctx,
                text = text,
                x = x,
                y = y,
                color = color,
                shadow = shadow,
                scale = renderer.scaleToVanillaFont * scale,
            )
        }

        ctx.text(mc.font, text, x.toInt(), y.toInt(), color.argb, shadow)
        return mc.font.width(text).toFloat()
    }

    fun formatSpaced(name: String, spaced: Boolean): String {
        if (!spaced || name.length <= 1) {
            return name
        }
        return buildString(name.length + 4) {
            for (i in name.indices) {
                val c = name[i]
                if (i > 0 && c.isUpperCase()) {
                    val prev = name[i - 1]
                    val nextLower = i + 1 < name.length && name[i + 1].isLowerCase()
                    if (prev.isLowerCase() || (prev.isUpperCase() && nextLower)) {
                        append(' ')
                    }
                }
                append(c)
            }
        }
    }

}

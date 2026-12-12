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
import net.ccbluex.liquidbounce.event.events.NotificationEvent
import net.ccbluex.liquidbounce.event.events.OverlayRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleHud
import net.ccbluex.liquidbounce.render.drawQuadXYWH
import net.ccbluex.liquidbounce.render.drawRoundedRect
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.minecraft.util.Util
import java.util.concurrent.CopyOnWriteArrayList

object HudNotifications : ToggleableValueGroup(ModuleHud, "Notifications", true) {

    private val durationMs by int("Duration", 3000, 500..10000, "ms")
    private val maxCount by int("MaxCount", 5, 1..10)

    private data class Toast(
        val title: String,
        val message: String,
        val severity: NotificationEvent.Severity,
        val createdAtMs: Long,
    )

    private val toasts = CopyOnWriteArrayList<Toast>()

    private val bgColor = Color4b(14, 16, 22, 200)
    private val borderColor = Color4b(255, 255, 255, 28)
    private val bodyColor = Color4b(200, 206, 220, 255)

    @Suppress("unused")
    private val notificationHandler = handler<NotificationEvent> { event ->
        toasts.add(Toast(event.title, event.message, event.severity, Util.getMillis()))
        while (toasts.size > maxCount) {
            toasts.removeAt(0)
        }
    }

    @Suppress("unused")
    private val renderHandler = handler<OverlayRenderEvent> { event ->
        if (mc.gui.hud.isHidden || toasts.isEmpty()) {
            return@handler
        }

        val now = Util.getMillis()
        val life = durationMs.toLong()
        toasts.removeIf { now - it.createdAtMs >= life }
        if (toasts.isEmpty()) {
            return@handler
        }

        val ctx = event.context
        val screenW = mc.window.guiScaledWidth.toFloat()
        val screenH = mc.window.guiScaledHeight.toFloat()
        val lineH = HudText.lineHeight()
        val cardH = lineH * 2 + 12f
        val padX = 8f
        val barW = 3f
        var y = screenH - 12f - cardH

        for (i in toasts.indices.reversed()) {
            val toast = toasts[i]
            val elapsed = (now - toast.createdAtMs).coerceAtLeast(0L)
            val alpha = fadeAlpha(elapsed, life)
            val contentW = maxOf(HudText.measure(toast.title), HudText.measure(toast.message))
            val cardW = (contentW + padX * 2 + barW + 4f).coerceAtLeast(110f)
            val x = screenW - 8f - cardW
            val stripe = severityColor(toast.severity).fade(alpha)

            ctx.drawRoundedRect(
                x1 = x,
                y1 = y,
                x2 = x + cardW,
                y2 = y + cardH,
                radius = 3f,
                fillColor = bgColor.fade(alpha),
                outlineColor = borderColor.fade(alpha),
            )
            ctx.drawQuadXYWH(x, y + 2f, barW, cardH - 4f, fillColor = stripe)

            val textX = x + barW + padX
            HudText.draw(ctx, toast.title, textX, y + 4f, color = Color4b.WHITE.fade(alpha), shadow = true)
            HudText.draw(ctx, toast.message, textX, y + 6f + lineH, color = bodyColor.fade(alpha), shadow = true)
            y -= cardH + 5f
        }
    }

    private fun fadeAlpha(elapsed: Long, life: Long): Float {
        val fadeMs = 250f
        val enter = (elapsed / fadeMs).coerceIn(0f, 1f)
        val exit = ((life - elapsed) / fadeMs).coerceIn(0f, 1f)
        return minOf(enter, exit)
    }

    private fun severityColor(severity: NotificationEvent.Severity): Color4b = when (severity) {
        NotificationEvent.Severity.SUCCESS, NotificationEvent.Severity.ENABLED -> Color4b(68, 210, 120, 255)
        NotificationEvent.Severity.ERROR, NotificationEvent.Severity.DISABLED -> Color4b(235, 78, 78, 255)
        NotificationEvent.Severity.INFO -> ModuleHud.accentColor
    }

}

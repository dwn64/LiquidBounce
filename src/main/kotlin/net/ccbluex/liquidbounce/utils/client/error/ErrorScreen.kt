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
package net.ccbluex.liquidbounce.utils.client.error

import com.mojang.blaze3d.Blaze3D
import com.mojang.blaze3d.systems.RenderSystem
import net.ccbluex.liquidbounce.LiquidBounce
import net.ccbluex.liquidbounce.lang.translation
import net.ccbluex.liquidbounce.utils.client.browseUrl
import net.ccbluex.liquidbounce.utils.client.logger
import net.ccbluex.liquidbounce.utils.client.mc
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.network.chat.Component
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

class ErrorScreen private constructor(
    private val report: ErrorReport,
    private val quickFix: String?,
    private val needToReport: Boolean,
) : Screen(translation("liquidbounce.splash.error.title", LiquidBounce.CLIENT_NAME)) {

    private val drawn = CountDownLatch(1)
    private var messageLines = emptyList<String>()

    override fun init() {
        val intro = listOfNotNull(quickFix, report.summary).joinToString("\n")
        messageLines = intro.lines().take(MAX_LINES)

        val buttonWidth = 180
        val buttonHeight = 20
        val centerX = width / 2 - buttonWidth / 2
        var buttonY = height / 2 + 24

        if (needToReport) {
            addRenderableWidget(
                Button.builder(translation("liquidbounce.splash.error.report")) {
                    browseUrl(report.issueUrl())
                }.bounds(centerX, buttonY, buttonWidth, buttonHeight).build()
            )
            buttonY += 24
        }

        addRenderableWidget(
            Button.builder(translation("liquidbounce.splash.error.openFolder")) {
                Blaze3D.openPath(mc.gameDirectory.toPath().resolve("logs"))
            }.bounds(centerX, buttonY, buttonWidth, buttonHeight).build()
        )
        buttonY += 24

        addRenderableWidget(
            Button.builder(translation("liquidbounce.splash.error.quit")) {
                exitProcess(1)
            }.bounds(centerX, buttonY, buttonWidth, buttonHeight).build()
        )
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        drawn.countDown()

        var y = height / 4
        graphics.centeredText(font, title, width / 2, y, 0xFFFF5555.toInt())
        y += 20

        for (line in messageLines) {
            graphics.centeredText(font, Component.literal(line), width / 2, y, 0xFFDDDDDD.toInt())
            y += 12
        }

        graphics.centeredText(font, Component.literal(report.environment), width / 2, y + 6, 0xFF999999.toInt())
    }

    override fun isPauseScreen() = true

    private object Shown : Error("The error screen is shown", null, false, false)

    companion object {

        private const val MAX_LINES = 8
        private const val DRAW_TIMEOUT_SECONDS = 10L

        @Volatile
        private var current: ErrorScreen? = null

        @Volatile
        private var fallback: (() -> Nothing)? = null

        @Volatile
        private var loopRunning = false

        @JvmStatic
        val isShown get() = current != null

        @JvmStatic
        fun keeps(screen: Any?) = current.let { it != null && it !== screen }

        internal fun dismiss() {
            current = null
            fallback = null
        }

        internal fun takeOver(
            report: ErrorReport,
            quickFix: String?,
            needToReport: Boolean,
            fallback: () -> Nothing,
        ) {
            if (!loopRunning) {
                return
            }

            val screen = synchronized(this) {
                current ?: ErrorScreen(report, quickFix, needToReport).also {
                    this.fallback = fallback
                    current = it
                }
            }

            if (mc.isSameThread) {
                show(screen)
                throw Shown
            }

            mc.execute { show(screen) }
            if (!screen.drawn.await(DRAW_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                return
            }
            while (true) {
                Thread.sleep(Long.MAX_VALUE)
            }
        }

        private fun show(screen: ErrorScreen) {
            try {
                if (mc.gui.screen() !== screen) {
                    mc.gui.setOverlay(null)
                    mc.gui.setScreen(screen)
                    mc.schedule { leaveWorld(screen) }
                }
            } catch (e: Exception) {
                logger.error("Failed to show the error screen", e)
                fallback?.invoke()
            }
        }

        private fun leaveWorld(screen: ErrorScreen) {
            val level = mc.level ?: return
            try {
                level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE)
                mc.disconnect(screen, true)
            } catch (e: Exception) {
                logger.error("Failed to leave the world behind the error screen", e)
            }
        }

        @JvmStatic
        fun recover(throwable: Throwable) {
            if (generateSequence(throwable, Throwable::cause).any { it === Shown }) {
                releaseSurface()
                return
            }

            val fallback = fallback ?: throw throwable
            logger.error("The game crashed behind the error screen", throwable)
            fallback()
        }

        private fun releaseSurface() {
            val surface = mc.windowSurface()
            val target = mc.gameRenderer.mainRenderTarget().colorTextureView
            if (!surface.isAcquired || target == null) {
                return
            }

            val encoder = RenderSystem.getDevice().createCommandEncoder()
            surface.blitFromTexture(encoder, target)
            encoder.submit()
            surface.present()
        }

        @JvmStatic
        fun markLoopRunning() {
            loopRunning = true
        }

    }

}

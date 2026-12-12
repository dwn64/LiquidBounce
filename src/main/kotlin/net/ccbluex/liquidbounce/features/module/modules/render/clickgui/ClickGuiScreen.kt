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
import net.ccbluex.liquidbounce.config.ConfigSystem
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui
import net.ccbluex.liquidbounce.render.withPush
import net.ccbluex.liquidbounce.utils.input.InputBind
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component

class ClickGuiScreen : Screen(Component.literal("ClickGUI")) {

    private var draggingPanel: ClickGuiPanel? = null
    private var dragOffsetX: Float = 0f
    private var dragOffsetY: Float = 0f
    private val interaction = ClickGuiInteraction()

    val isTyping: Boolean
        get() = interaction.searchFocused || interaction.editingText != null || interaction.listeningBind != null

    override fun isPauseScreen(): Boolean = false

    override fun init() {
        ModuleClickGui.ensurePanelsInitialized()
    }

    override fun extractRenderState(context: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        val scale = ModuleClickGui.scale
        val smx = mouseX / scale
        val smy = mouseY / scale
        val scaledW = width / scale
        val panelW = ModuleClickGui.panelWidth.toFloat()
        val maxH = ModuleClickGui.maxPanelHeight.toFloat()
        val state = ClickGuiRenderState(
            mouseX = smx,
            mouseY = smy,
            expanded = ModuleClickGui.expandedEntries,
            listeningBind = interaction.listeningBind,
            editingText = interaction.editingText,
            editingBuffer = interaction.editingBuffer,
        )

        context.pose().withPush {
            scale(scale, scale)
            ClickGuiRenderer.drawSearchBar(context, scaledW, interaction.searchQuery, interaction.searchFocused)
            for (panel in ModuleClickGui.panels) {
                val rows = buildPanelRows(panel.modules, ModuleClickGui.expandedEntries, interaction.searchQuery)
                panel.clampScroll(rows, maxH)
                ClickGuiRenderer.drawPanel(context, panel, rows, panelW, maxH, state)
            }
        }
    }

    override fun mouseClicked(click: MouseButtonEvent, doubled: Boolean): Boolean {
        val scale = ModuleClickGui.scale
        val mx = (click.x / scale).toFloat()
        val my = (click.y / scale).toFloat()
        val button = click.button()

        interaction.listeningBind?.let { bindVal ->
            bindVal.set(InputBind(InputConstants.Type.MOUSE, button, bindVal.get().action))
            interaction.listeningBind = null
            return true
        }

        interaction.commitTextEdit()

        val barW = 190f
        val barX = (width / scale - barW) * 0.5f
        interaction.searchFocused = mx in barX..(barX + barW) && my in 8f..26f
        if (interaction.searchFocused || handlePanelsClick(mx, my, button)) {
            return true
        }

        return super.mouseClicked(click, doubled)
    }

    private fun handlePanelsClick(mx: Float, my: Float, button: Int): Boolean {
        val panelW = ModuleClickGui.panelWidth.toFloat()
        val maxH = ModuleClickGui.maxPanelHeight.toFloat()
        val panels = ModuleClickGui.panels

        for (i in panels.indices.reversed()) {
            val panel = panels[i]
            if (panel.headerContains(mx, my, panelW)) {
                panels.removeAt(i)
                panels.add(panel)
                if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                    draggingPanel = panel
                    dragOffsetX = mx - panel.x
                    dragOffsetY = my - panel.y
                } else if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    panel.expanded = !panel.expanded
                }
                return true
            }

            val rows = buildPanelRows(panel.modules, ModuleClickGui.expandedEntries, interaction.searchQuery)
            val bodyH = panel.bodyHeight(rows, maxH)
            if (panel.bodyContains(mx, my, panelW, bodyH)) {
                interaction.handleRowClick(panel, rows, mx, my, panelW, button)
                return true
            }
        }
        return false
    }

    override fun mouseDragged(click: MouseButtonEvent, offsetX: Double, offsetY: Double): Boolean {
        val scale = ModuleClickGui.scale
        val mx = (click.x / scale).toFloat()
        val my = (click.y / scale).toFloat()

        draggingPanel?.let { panel ->
            panel.x = mx - dragOffsetX
            panel.y = my - dragOffsetY
            return true
        }

        interaction.draggingRow?.let { target ->
            interaction.applyDrag(target, mx)
            return true
        }

        return super.mouseDragged(click, offsetX, offsetY)
    }

    override fun mouseReleased(click: MouseButtonEvent): Boolean {
        draggingPanel = null
        interaction.draggingRow = null
        return super.mouseReleased(click)
    }

    override fun mouseScrolled(
        mouseX: Double,
        mouseY: Double,
        horizontalAmount: Double,
        verticalAmount: Double,
    ): Boolean {
        val scale = ModuleClickGui.scale
        val mx = (mouseX / scale).toFloat()
        val my = (mouseY / scale).toFloat()
        val panelW = ModuleClickGui.panelWidth.toFloat()
        val maxH = ModuleClickGui.maxPanelHeight.toFloat()

        for (panel in ModuleClickGui.panels.asReversed()) {
            val rows = buildPanelRows(panel.modules, ModuleClickGui.expandedEntries, interaction.searchQuery)
            val bodyH = panel.bodyHeight(rows, maxH)
            if (panel.bodyContains(mx, my, panelW, bodyH)) {
                panel.scroll -= verticalAmount.toFloat() * 14f
                panel.clampScroll(rows, maxH)
                return true
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
    }

    override fun keyPressed(input: KeyEvent): Boolean {
        val bindVal = interaction.listeningBind
        return when {
            bindVal != null -> {
                val current = bindVal.get()
                val key = if (input.key == InputConstants.KEY_ESCAPE || input.key == InputConstants.KEY_BACKSPACE) {
                    InputConstants.UNKNOWN
                } else {
                    InputConstants.getKey(input)
                }
                bindVal.set(InputBind(key, current.action, emptySet()))
                interaction.listeningBind = null
                true
            }
            interaction.editingText != null -> {
                interaction.handleTextKey(input.key)
                true
            }
            interaction.searchFocused -> {
                interaction.handleSearchKey(input.key, ::onClose)
                true
            }
            input.key == InputConstants.KEY_ESCAPE || input.key == ModuleClickGui.bind.boundKey.value -> {
                onClose()
                true
            }
            else -> super.keyPressed(input)
        }
    }

    override fun charTyped(input: CharacterEvent): Boolean {
        val cp = input.codepoint()
        if (cp < 32) {
            return false
        }
        val text = String(Character.toChars(cp))
        return when {
            interaction.editingText != null -> {
                interaction.editingBuffer += text
                true
            }
            interaction.searchFocused -> {
                interaction.searchQuery += text
                true
            }
            else -> super.charTyped(input)
        }
    }

    override fun onClose() {
        interaction.commitTextEdit()
        ConfigSystem.store(ModuleManager.modulesConfig)
        super.onClose()
    }

}

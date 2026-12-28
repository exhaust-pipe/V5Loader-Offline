package com.chattriggers.ctjs.internal

import com.chattriggers.ctjs.api.Config
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractSliderButton
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.CycleButton
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.Component
import java.awt.Color
import kotlin.math.roundToInt
import kotlin.reflect.KMutableProperty0

internal class ConfigScreen : Screen(Component.literal("ChatTriggers Settings")) {
    private val tabs = listOf("General", "Console", "Colors")
    private val themes = listOf(
        "Default Dark", "Ashes Dark", "Atelierforest Dark", "Isotope Dark", "Codeschool Dark", "Gotham", "Hybrid",
        "3024 Light", "Chalk Light", "Blue", "Slate", "Red", "Green", "Aids",
    )
    private val colors = listOf(
        "Text" to Config::consoleTextColor, "Background" to Config::consoleBackgroundColor,
        "Error" to Config::consoleErrorColor, "Warning" to Config::consoleWarningColor,
    )
    private var tab = 0
    private var selected = 0
    private val left get() = width / 2 - 150
    private val top get() = (height - 220) / 2
    private fun row(index: Int) = top + 50 + index * 24

    override fun init() {
        tabs.forEachIndexed { index, name ->
            addRenderableWidget(Button.builder(Component.literal(name)) {
                tab = index
                rebuildWidgets()
            }.bounds(left + index * 101, top + 20, 98, 20).build()).active = index != tab
        }
        when (tab) {
            0 -> {
                toggle(0, "Show module help on import", Config::moduleImportHelp)
                toggle(1, "Show module changelog on update", Config::moduleChangelog)
                toggle(2, "Show updates in chat", Config::showUpdatesInChat)
            }
            1 -> {
                toggle(0, "Clear console on CT load", Config::clearConsoleOnLoad)
                toggle(1, "Open console on error", Config::openConsoleOnError)
                toggle(2, "Use Fira Code font for console", Config::consoleFiraCodeFont)
                slider(3, "Console font size", Config.consoleFontSize, 6..32) { Config.consoleFontSize = it }
                choice(4, "Console theme", themes, Config.consoleTheme) { Config.consoleTheme = it }
                toggle(5, "Use custom console theme", Config::customTheme)
            }
            2 -> {
                choice(0, "Console color", colors.map { it.first }, selected) {
                    selected = it
                    rebuildWidgets()
                }
                val property = colors[selected].second
                listOf("Red" to 16, "Green" to 8, "Blue" to 0, "Alpha" to 24).forEachIndexed { i, (label, shift) ->
                    slider(i + 1, label, property.get().rgb ushr shift and 255, 0..255) { value ->
                        val rgb = (property.get().rgb and (255 shl shift).inv()) or (value shl shift)
                        property.set(Color(rgb, true))
                    }
                }
            }
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE) { onClose() }.bounds(width / 2 - 80, top + 200, 160, 20).build())
    }

    private fun toggle(index: Int, label: String, property: KMutableProperty0<Boolean>) {
        addRenderableWidget(CycleButton.onOffBuilder(property.get()).create(left, row(index), 300, 20, Component.literal(label)) {
            _, value -> property.set(value)
        })
    }

    private fun choice(index: Int, label: String, options: List<String>, initial: Int, set: (Int) -> Unit) {
        addRenderableWidget(CycleButton.builder<Int>({ Component.literal(options[it]) }, initial.coerceIn(options.indices))
            .withValues(options.indices.toList()).create(left, row(index), 300, 20, Component.literal(label)) { _, value -> set(value) })
    }

    private fun slider(index: Int, label: String, initial: Int, range: IntRange, set: (Int) -> Unit) {
        val span = (range.last - range.first).toDouble()
        val message = Component.literal("$label: $initial")
        addRenderableWidget(object : AbstractSliderButton(left, row(index), 300, 20, message, (initial - range.first) / span) {
            fun number() = range.first + (value * span).roundToInt()
            override fun updateMessage() { this.message = Component.literal("$label: ${number()}") }
            override fun applyValue() { set(number()) }
        })
    }

    override fun extractRenderState(context: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTicks: Float) {
        super.extractRenderState(context, mouseX, mouseY, partialTicks)
        context.centeredText(font, title, width / 2, top + 3, -1)
        if (tab == 2) {
            val color = colors[selected].second.get()
            context.fill(left, row(5), left + 90, row(5) + 18, color.rgb)
            context.text(font, "#%08X".format(color.rgb), left + 96, row(5) + 5, -1)
        }
    }

    override fun removed() {
        Config.writeData()
        super.removed()
    }
}

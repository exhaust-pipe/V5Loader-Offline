package com.chattriggers.ctjs.api

import com.chattriggers.ctjs.CTJS
import com.chattriggers.ctjs.engine.Console
import com.chattriggers.ctjs.internal.ConfigScreen
import net.minecraft.client.gui.screens.Screen
import java.awt.Color
import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.reflect.KProperty

object Config {
    private val file = File(CTJS.configLocation, "ChatTriggers.toml")
    private val sections = linkedMapOf<String, MutableMap<String, Setting<*>>>()
    private var dirty = false

    @JvmStatic var moduleImportHelp by flag("general.show_module_help_on_import")
    @JvmStatic var moduleChangelog by flag("general.show_module_changelog_on_update")
    @JvmStatic var showUpdatesInChat by flag("general.show_updates_in_chat")
    private var welcomeShown by flag("general.welcome_shown", false)

    @JvmStatic
    var autoUpdateModules: Boolean
        get() = false
        set(value) {}

    @JvmStatic
    var sendStatistics: Boolean
        get() = false
        set(value) {}

    @JvmStatic var clearConsoleOnLoad by flag("console.clear_console_on_ct_load")
    @JvmStatic var openConsoleOnError by flag("console.open_console_on_error")
    @JvmStatic var consoleFiraCodeFont by flag("console.use_fira_code_font_for_console")
    @JvmStatic var consoleFontSize by number("console.console_font_size", 12, 6..32)
    @JvmStatic var customTheme by flag("console.use_custom_console_theme", false)
    @JvmStatic var consoleTheme by number("console.console_theme", 0, 0..13)
    @JvmStatic var consoleTextColor by color("console.console_text_color", Color(208, 208, 208))
    @JvmStatic var consoleBackgroundColor by color("console.console_background_color", Color(21, 21, 21))
    @JvmStatic var consoleErrorColor by color("console.console_error_color", Color(225, 65, 73))
    @JvmStatic var consoleWarningColor by color("console.console_warning_color", Color(248, 191, 84))

    private fun flag(path: String, initial: Boolean = true) = Setting(path, initial, String::toBooleanStrictOrNull)
    private fun number(path: String, initial: Int, range: IntRange) =
        Setting(path, initial) { it.toIntOrNull()?.coerceIn(range) }

    private fun color(path: String, initial: Color) = Setting(path, initial) { raw ->
        val components = raw.removeSurrounding("\"").removeSurrounding("'").split(',').map {
            it.trim().toIntOrNull()?.takeIf { value -> value in 0..255 } ?: return@Setting null
        }
        if (components.size != 4) null else Color(components[1], components[2], components[3], components[0])
    }

    private class Setting<T>(path: String, initial: T, private val parse: (String) -> T?) {
        private var value = initial
        private val section = path.substringBefore('.')

        init {
            sections.getOrPut(section) { linkedMapOf() }[path.substringAfter('.')] = this
        }

        operator fun getValue(owner: Config, property: KProperty<*>) = value

        operator fun setValue(owner: Config, property: KProperty<*>, newValue: T) {
            if (value == newValue) return
            value = newValue
            dirty = true
            if (section == "console") Console.onConsoleSettingsChanged(ConsoleSettings.make())
        }

        fun read(raw: String) {
            parse(raw)?.let { value = it }
        }

        fun encode() = when (val v = value) {
            is Color -> "\"${v.alpha},${v.red},${v.green},${v.blue}\""
            else -> v.toString()
        }
    }

    // ponytail: Only the scalar TOML fields written by ChatTriggers are interpreted. Use a TOML codec if nested settings are added.
    fun loadData() {
        if (!file.exists()) {
            dirty = true
            writeData()
            return
        }
        try {
            var section = ""
            file.forEachLine { line ->
                val field = line.substringBefore('#').trim()
                if (field.startsWith('[')) section = field.removeSurrounding("[", "]").trim()
                else if ('=' in field) sections[section]?.get(field.substringBefore('=').trim())?.read(field.substringAfter('=').trim())
            }
            dirty = false
        } catch (error: IOException) {
            println("[V5] Failed to read $file: ${error.message}")
        }
    }

    fun markDirty() { dirty = true }

    @Synchronized
    fun writeData() {
        if (!dirty) return
        try {
            val lines = if (file.exists()) file.readLines().toMutableList() else mutableListOf()
            for ((section, settings) in sections) {
                val remaining = settings.toMutableMap()
                var start = lines.indexOfFirst { it.substringBefore('#').trim() == "[$section]" }
                if (start < 0) {
                    if (lines.isNotEmpty()) lines.add("")
                    start = lines.size
                    lines.add("[$section]")
                }
                var i = start + 1
                while (i < lines.size && !lines[i].trimStart().startsWith('[')) {
                    val line = lines[i]
                    val key = line.substringBefore('=').trim()
                    val setting = remaining.remove(key)
                    if (setting != null) {
                        val comment = if ('#' in line) " #" + line.substringAfter('#') else ""
                        lines[i] = "\t$key = ${setting.encode()}$comment"
                    }
                    i++
                }
                lines.addAll(start + 1, remaining.map { (key, setting) -> "\t$key = ${setting.encode()}" })
            }
            val path = file.toPath()
            Files.createDirectories(path.parent)
            val temp = Files.createTempFile(path.parent, "ChatTriggers", ".tmp")
            try {
                Files.write(temp, lines)
                try {
                    Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING)
                }
                dirty = false
            } finally {
                Files.deleteIfExists(temp)
            }
        } catch (error: IOException) {
            println("[V5] Failed to save $file: ${error.message}")
        }
    }

    fun gui(): Screen = ConfigScreen()

    @JvmStatic
    fun wasWelcomeShown(): Boolean = welcomeShown

    @JvmStatic
    fun markWelcomeShown() {
        welcomeShown = true
        writeData()
    }

    data class ConsoleSettings(
        var clearConsoleOnLoad: Boolean,
        var openConsoleOnError: Boolean,
        var consoleFiraCodeFont: Boolean,
        var consoleFontSize: Int,
        var customTheme: Boolean,
        var consoleTheme: Int,
        var consoleTextColor: Color,
        var consoleBackgroundColor: Color,
        var consoleErrorColor: Color,
        var consoleWarningColor: Color,
    ) {
        companion object {
            fun make() = ConsoleSettings(
                clearConsoleOnLoad,
                openConsoleOnError,
                consoleFiraCodeFont,
                consoleFontSize,
                customTheme,
                consoleTheme,
                consoleTextColor,
                consoleBackgroundColor,
                consoleErrorColor,
                consoleWarningColor,
            )
        }
    }
}

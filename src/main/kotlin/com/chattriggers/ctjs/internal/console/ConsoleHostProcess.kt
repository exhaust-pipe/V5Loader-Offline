package com.chattriggers.ctjs.internal.console

import com.chattriggers.ctjs.api.Config
import com.chattriggers.ctjs.api.client.Client
import com.chattriggers.ctjs.api.message.ChatLib
import com.chattriggers.ctjs.engine.LogType
import com.chattriggers.ctjs.internal.utils.Platform
import org.mozilla.javascript.RhinoException
import org.slf4j.LoggerFactory
import java.awt.Color
import java.io.DataOutputStream
import java.nio.file.Path
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.thread
import kotlin.concurrent.withLock

object ConsoleHostProcess {
    private val logger = LoggerFactory.getLogger("V5-Offline-Scripts")
    private const val ERROR_INTERVAL_NS = 3_000_000_000L
    private const val MAX_CHARS = 512 * 1024

    private data class Line(val type: LogType, val text: String, val color: Int?, val count: Int = 1)

    // Keep a bounded tail even before the window opens. Only the writer touches the pipe.
    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private val history = ArrayDeque<Line>()
    private var chars = 0
    private var pending = 0
    private var repeatCount = 0
    private var lastError: Long? = null
    private var visibility = 0
    private var clearRequested = false
    private var settings: Config.ConsoleSettings? = null
    private var settingsChanged = false
    private var running = false
    private var failed = false
    private var closed = false
    private var child: ProcessHandle? = null

    fun clear() = lock.withLock {
        history.clear()
        chars = 0
        pending = 0
        repeatCount = 0
        lastError = null
        if (visibility == ConsoleWindow.SHOW) visibility = 0
        clearRequested = running
        changed.signal()
    }

    fun println(obj: Any, logType: LogType, end: String, customColor: Color?) {
        val text = obj.toString() + end
        val message = text.removeSuffix("\n")
        when (logType) {
            LogType.ERROR -> logger.error("{}", message)
            LogType.WARN -> logger.warn("{}", message)
            else -> logger.info("{}", message)
        }
        append(logType, text, customColor?.rgb)
    }

    fun printStackTrace(error: Throwable) {
        logger.error("Script error", error)
        val stack = error.stackTraceToString()
        val script = (error as? RhinoException)?.scriptStackTrace.orEmpty().trimEnd()
        append(LogType.ERROR, if (script.isEmpty()) stack else stack.replaceFirst("\n", "\n$script\n"))
    }

    private fun append(type: LogType, text: String, color: Int? = null) = lock.withLock {
        if (closed || Platform.isAndroid) return@withLock
        val limit = ConsoleWindow.MAX_BYTES / 4
        val line = if (text.length <= limit) text else text.take(limit - 40) + "\n[… see logs/latest.log …]\n"
        val previous = history.lastOrNull()
        val now = System.nanoTime()
        val burst = lastError?.let { now - it < ERROR_INTERVAL_NS } == true
        if (type == LogType.ERROR && burst && previous?.type == type && previous.text == line) {
            val count = previous.count + 1
            history[history.lastIndex] = previous.copy(count = count)
            if (pending == 0) repeatCount = count
        } else {
            history.addLast(Line(type, line, color))
            chars += line.length
            while (history.size > 512 || chars > MAX_CHARS) chars -= history.removeFirst().text.length
            pending = minOf(pending + 1, history.size)
        }
        if (type == LogType.ERROR) {
            lastError = now
            if (!burst && settings?.openConsoleOnError == true) requestWindow(ConsoleWindow.SHOW)
        }
        changed.signal()
    }

    fun show() {
        if (Platform.isAndroid) {
            ChatLib.chat("&7V5 Offline: script output is in logs/latest.log.")
            return
        }
        lock.withLock { requestWindow(ConsoleWindow.OPEN) }
    }

    private fun requestWindow(command: Int) {
        if (closed || Platform.isAndroid || (failed && command != ConsoleWindow.OPEN)) return
        visibility = maxOf(visibility, command)
        if (!running) {
            failed = false
            running = true
            settingsChanged = true
            pending = history.size
            repeatCount = 0
            thread(isDaemon = true, name = "V5 console writer") { runWindow(command == ConsoleWindow.OPEN) }
        }
        changed.signal()
    }

    fun close() {
        val handle = lock.withLock {
            closed = true
            changed.signal()
            child
        }
        handle?.destroy()
    }

    fun onConsoleSettingsChanged(settings: Config.ConsoleSettings) = lock.withLock {
        val initial = this.settings == null
        if (!initial && settings.openConsoleOnError != this.settings?.openConsoleOnError) {
            lastError = null
            if (visibility == ConsoleWindow.SHOW) visibility = 0
        }
        this.settings = settings
        settingsChanged = true
        // Mixin errors can arrive before Vigilance has loaded the user's preferences.
        if (initial && lastError != null && settings.openConsoleOnError) requestWindow(ConsoleWindow.SHOW)
        changed.signal()
    }

    private fun runWindow(manual: Boolean) {
        var process: Process? = null
        try {
            val window = ConsoleWindow::class.java
            val classpath = Path.of(window.protectionDomain.codeSource.location.toURI())
            val executable = if (System.getProperty("os.name").startsWith("Windows")) "javaw.exe" else "java"
            val java = Path.of(System.getProperty("java.home"), "bin", executable)
            process = ProcessBuilder(java.toString(), "-cp", classpath.toString(), window.name)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start()
            lock.withLock { child = process.toHandle() }
            process.onExit().thenRun { lock.withLock { changed.signal() } }
            DataOutputStream(process.outputStream.buffered()).use { out ->
                while (true) {
                    val batch = lock.withLock {
                        while (!closed && process.isAlive && pending == 0 && repeatCount == 0 &&
                            visibility == 0 && !clearRequested && !settingsChanged
                        ) changed.await()
                        if (closed) return
                        check(process.isAlive) { "Console exited with code ${process.exitValue()}" }
                        val batch = Batch(
                            settings.takeIf { settingsChanged }, clearRequested, repeatCount,
                            history.takeLast(pending), visibility,
                        )
                        settingsChanged = false
                        clearRequested = false
                        repeatCount = 0
                        pending = 0
                        visibility = 0
                        batch
                    }
                    batch.writeTo(out)
                }
            }
        } catch (e: Exception) {
            if (!lock.withLock { closed }) {
                logger.warn("Console unavailable. Script output remains in logs/latest.log. Retry with /ct console.", e)
                if (manual) Client.scheduleTask { ChatLib.chat("&7V5 Offline: console unavailable. See logs/latest.log.") }
            }
        } finally {
            process?.destroy()
            lock.withLock {
                child = null
                running = false
                failed = true
            }
        }
    }

    private class Batch(
        val settings: Config.ConsoleSettings?,
        val clear: Boolean,
        val repeats: Int,
        val lines: List<Line>,
        val visibility: Int,
    ) {
        fun writeTo(out: DataOutputStream) = with(out) {
            settings?.let { config ->
                writeByte(ConsoleWindow.SETTINGS)
                writeInt(config.consoleFontSize)
                writeBoolean(config.consoleFiraCodeFont)
                val theme = themes.getOrElse(config.consoleTheme) { themes.first() }
                writeInt(if (config.customTheme) config.consoleTextColor.rgb else Color(theme.first).rgb)
                writeInt(if (config.customTheme) config.consoleBackgroundColor.rgb else Color(theme.second).rgb)
                writeInt(config.consoleWarningColor.rgb)
                writeInt(config.consoleErrorColor.rgb)
            }
            if (clear) writeByte(ConsoleWindow.CLEAR)
            if (repeats > 1) {
                writeByte(ConsoleWindow.REPEAT)
                writeInt(repeats)
            }
            for (line in lines) {
                if (line.color != null && line.type == LogType.INFO) {
                    writeByte(ConsoleWindow.COLOR)
                    writeInt(line.color)
                } else writeByte(when (line.type) {
                    LogType.INFO -> ConsoleWindow.INFO
                    LogType.WARN -> ConsoleWindow.WARN
                    LogType.ERROR -> ConsoleWindow.ERROR
                })
                val bytes = line.text.toByteArray(Charsets.UTF_8)
                writeInt(bytes.size)
                write(bytes)
                if (line.count > 1) {
                    writeByte(ConsoleWindow.REPEAT)
                    writeInt(line.count)
                }
            }
            if (visibility != 0) writeByte(visibility)
            flush()
        }
    }

    private val themes = listOf(
        0xd0d0d0 to 0x293134, 0xc7c7d1 to 0x1c2023, 0xc7c7d1 to 0x1c2023, 0xd0d0d0 to 0x000000,
        0x7ea2b4 to 0x161b1d, 0x98d1ce to 0x0a0f14, 0xc5c8c6 to 0x1d1f21, 0x4a4543 to 0xf7f7f7,
        0x303030 to 0xf5f5f5, 0xdddfeb to 0x0f1220, 0xc1c7d0 to 0x212429, 0xe7d2d4 to 0x1a090b,
        0x2fe395 to 0x060a0a, 0xc014d6 to 0xfbfb1c,
    )
}

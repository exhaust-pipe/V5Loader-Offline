package com.chattriggers.ctjs.internal.engine

import com.chattriggers.ctjs.engine.Console
import com.chattriggers.ctjs.engine.LogType
import org.mozilla.javascript.ErrorReporter
import org.mozilla.javascript.EvaluatorException

object JSErrorReporter : ErrorReporter {
    private const val MESSAGE_PREFIX = "js: "

    override fun warning(message: String?, sourceName: String?, line: Int, lineSource: String?, lineOffset: Int) {
        reportErrorMessage(message, sourceName, line, lineSource, lineOffset, LogType.WARN)
    }

    override fun error(message: String?, sourceName: String?, line: Int, lineSource: String?, lineOffset: Int) {
        reportErrorMessage(message, sourceName, line, lineSource, lineOffset, LogType.ERROR)
        // Rhino may dereference a missing syntax node if parsing continues after an error.
        throw runtimeError(message, sourceName, line, lineSource, lineOffset)
    }

    private fun reportErrorMessage(
        inputMessage: String?,
        sourceName: String?,
        line: Int,
        lineSource: String?,
        lineOffset: Int,
        level: LogType,
    ) {
        val message = buildString {
            append(MESSAGE_PREFIX)
            if (level == LogType.WARN) append("warning: ")
            if (sourceName != null) append("\"$sourceName\", ")
            if (line > 0) append("line $line: ")
            append(inputMessage)
            if (lineSource != null) {
                append("\n$MESSAGE_PREFIX$lineSource\n$MESSAGE_PREFIX")
                append(".".repeat((lineOffset - 1).coerceIn(0, lineSource.length))).append('^')
            }
        }
        Console.println(message, level)
    }

    override fun runtimeError(
        message: String?,
        sourceName: String?,
        line: Int,
        lineSource: String?,
        lineOffset: Int
    ): EvaluatorException {
        return EvaluatorException(message, sourceName, line, lineSource, lineOffset)
    }
}

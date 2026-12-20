package com.chattriggers.ctjs.internal.launch

import com.chattriggers.ctjs.engine.LogType
import com.chattriggers.ctjs.engine.printToConsole
import com.chattriggers.ctjs.engine.printTraceToConsole
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint
import org.mozilla.javascript.RhinoException

class CTJSPreLaunch : PreLaunchEntrypoint {
    override fun onPreLaunch() {
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, exception ->
            if (exception is RhinoException || exception.stackTrace.any { it.className.startsWith("com.chattriggers.ctjs.") }) {
                "Uncaught exception in thread \"${thread.name}\"".printToConsole(LogType.ERROR)
                exception.printTraceToConsole()
            }
            prevHandler?.uncaughtException(thread, exception) ?: exception.printStackTrace()
        }

        try {
            DynamicMixinManager.applyMixins()
        } catch (e: Throwable) {
            IllegalStateException("Error generating dynamic mixins", e).printTraceToConsole()
        }
    }
}

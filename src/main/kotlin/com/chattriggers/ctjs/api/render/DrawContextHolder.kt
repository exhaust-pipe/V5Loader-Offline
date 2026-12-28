package com.chattriggers.ctjs.api.render

import net.minecraft.client.gui.GuiGraphicsExtractor

object DrawContextHolder {
    private val context = ThreadLocal<GuiGraphicsExtractor>()

    @JvmStatic
    var currentContext: GuiGraphicsExtractor?
        get() = context.get()
        set(value) {
            try {
                context.get()?.batches?.flush()
            } finally {
                context.set(value)
            }
        }

    inline fun <T> withContext(context: GuiGraphicsExtractor, block: () -> T): T {
        val previous = currentContext
        currentContext = context
        return try {
            block()
        } finally {
            currentContext = previous
        }
    }

    internal fun draw(context: GuiGraphicsExtractor, partialTicks: Float = Render2D.partialTicks, block: () -> Unit) {
        withContext(context) { Render2D.withMatrix(partialTicks = partialTicks, block = block) }
    }

    @JvmStatic
    fun extractCallbacks(context: GuiGraphicsExtractor, partialTicks: Float, before: Boolean) {
        withContext(context) {
            Render2D.partialTicks = partialTicks
            if (before) Render2D.runPreDrawables() else Render2D.runDrawables()
        }
    }
}

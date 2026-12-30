package com.chattriggers.ctjs.api.render

import com.chattriggers.ctjs.CTJS
import com.chattriggers.ctjs.api.client.screenCompat
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.util.ARGB
import org.joml.Matrix3x2f
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot

open class GuiRendererBackend {
    private data class RenderCallback(val action: Runnable) {
        @Volatile var active = true
    }

    private val callbacks = CopyOnWriteArrayList<RenderCallback>()
    private val preCallbacks = CopyOnWriteArrayList<RenderCallback>()
    private val deferredRenderWork = ConcurrentLinkedQueue<Runnable>()

    @JvmField
    val defaultFont = Font("Default", "/assets/v5/font.otf")

    @JvmField val ALIGN_CENTER = 2
    @JvmField val ALIGN_MIDDLE = 16

    data class GifData(val width: Int, val height: Int, val frameCount: Int, val delays: IntArray) {
        override fun equals(other: Any?) = other is GifData && width == other.width && height == other.height &&
            frameCount == other.frameCount && delays.contentEquals(other.delays)
        override fun hashCode() = 31 * (31 * (31 * width + height) + frameCount) + delays.contentHashCode()
    }

    fun registerV5Render(callback: Runnable) = callback.also { callbacks.addIfAbsent(RenderCallback(it)) }
    fun unregisterV5Render(callback: Runnable) = callbacks.unregister(callback)
    fun registerV5PreRender(callback: Runnable) = callback.also { preCallbacks.addIfAbsent(RenderCallback(it)) }
    fun unregisterV5PreRender(callback: Runnable) = preCallbacks.unregister(callback)
    fun clearCallbacks() { callbacks.unregister(); preCallbacks.unregister() }

    private fun CopyOnWriteArrayList<RenderCallback>.unregister(callback: Runnable? = null) {
        removeIf { entry ->
            if (callback != null && callback != entry.action) return@removeIf false
            // A running frame may still hold this entry even if the same action is registered again.
            entry.active = false
            true
        }
    }

    fun runPreDrawables() {
        drainRenderWork()
        GuiImages.beginFrame()
        blurred = false
        runFrame(preCallbacks)
    }

    private fun drainRenderWork() {
        while (true) (deferredRenderWork.poll() ?: break).run()
    }

    internal fun release(action: Runnable) {
        val minecraft = Minecraft.getInstance()
        if (!minecraft.isSameThread) return minecraft.execute { release(action) }
        deferredRenderWork.add(action)
        if (!isDrawing()) drainRenderWork()
    }

    fun runDrawables() {
        runFrame(callbacks)
        GuiFonts.upload()
    }

    fun isDrawing() = DrawContextHolder.currentContext != null

    private fun runFrame(list: List<RenderCallback>) {
        if (!CTJS.isLoaded || !isDrawing()) return
        for (callback in list) {
            if (!callback.active) continue
            try {
                Render2D.withMatrix { callback.action.run() }
            } catch (error: Exception) {
                error.printStackTrace()
            }
        }
    }

    private class State(val pose: Matrix3x2f, val alpha: Float, val clipDepth: Int)
    private val states = ArrayDeque<State>()
    private var alpha = 1f
    private var clipDepth = 0
    private var blurred = false

    internal var stateBase = 0
    internal val stateDepth get() = states.size

    fun blurBackground() {
        val context = DrawContextHolder.currentContext ?: return
        // Minecraft allows one blur boundary per frame. Only our own screen omits the default one.
        if (blurred || Minecraft.getInstance().screenCompat !is Gui) return
        context.nextStratum()
        context.blurBeforeThisStratum()
        blurred = true
    }

    fun save() {
        val context = DrawContextHolder.currentContext ?: return
        states.addLast(State(Matrix3x2f(context.pose()), alpha, clipDepth))
    }

    fun restore() {
        val context = DrawContextHolder.currentContext ?: return
        if (states.size <= stateBase) return
        val state = states.removeLast()
        context.pose().set(state.pose)
        alpha = state.alpha
        clearClips(state.clipDepth)
    }

    fun globalAlpha(value: Float) {
        if (DrawContextHolder.currentContext != null) alpha = value.coerceIn(0f, 1f)
    }

    fun scissor(x: Float, y: Float, width: Float, height: Float) {
        val context = DrawContextHolder.currentContext ?: return
        val left = floor(x).toInt()
        val top = floor(y).toInt()
        val rect = ScreenRectangle(left, top, (ceil(x + width).toInt() - left).coerceAtLeast(0),
            (ceil(y + height).toInt() - top).coerceAtLeast(0))
        context.scissorStack.push(rect.transformMaxBounds(context.pose()))
        clipDepth++
    }

    private fun clearClips(depth: Int) {
        val context = DrawContextHolder.currentContext ?: return
        while (clipDepth > depth) {
            context.disableScissor()
            clipDepth--
        }
    }

    fun resetScissor() = clearClips(states.lastOrNull()?.clipDepth ?: 0)

    fun pushScissor(x: Float, y: Float, width: Float, height: Float) {
        save()
        scissor(x, y, width, height)
    }

    fun popScissor() = restore()

    private fun tint(color: Int) = if (alpha == 1f) color else ARGB.multiplyAlpha(color, alpha)

    fun drawRect(x: Float, y: Float, width: Float, height: Float, color: Int) =
        drawRoundedRect(x, y, width, height, 0f, color)

    fun drawRoundedRect(x: Float, y: Float, width: Float, height: Float, radius: Float, color: Int) {
        DrawContextHolder.currentContext?.shape(x, y, width, height, tint(color), radius)
    }

    fun drawRoundedRectVaried(x: Float, y: Float, width: Float, height: Float, color: Int, tl: Float, tr: Float, br: Float, bl: Float) {
        DrawContextHolder.currentContext?.shape(x, y, width, height, tint(color), tl, tr, br, bl)
    }

    fun drawCircle(x: Float, y: Float, radius: Float, color: Int) =
        drawRoundedRect(x - radius, y - radius, radius * 2f, radius * 2f, radius, color)

    @JvmOverloads
    fun drawHollowRect(x: Float, y: Float, width: Float, height: Float, thickness: Float, color: Int, radius: Float = 0f) {
        if (thickness > 0) DrawContextHolder.currentContext?.shape(x, y, width, height, tint(color), radius, edge = thickness)
    }

    fun drawLine(x1: Float, y1: Float, x2: Float, y2: Float, thickness: Float, color: Int) {
        val context = DrawContextHolder.currentContext ?: return
        val dx = x2 - x1
        val dy = y2 - y1
        val pose = Matrix3x2f(context.pose()).translate(x1, y1).rotate(atan2(dy, dx))
        context.shape(0f, -thickness / 2f, hypot(dx, dy), thickness, tint(color), pose = pose)
    }

    fun drawDropShadow(x: Float, y: Float, width: Float, height: Float, radius: Float, blur: Float, spread: Float, color: Int) {
        DrawContextHolder.currentContext?.shape(x - spread, y - spread, width + spread * 2, height + spread * 2,
            tint(color), radius + spread, edge = -blur.coerceAtLeast(0f))
    }

    @JvmOverloads
    fun drawGradientRect(x: Float, y: Float, width: Float, height: Float, color1: Int, color2: Int, direction: Any, radius: Float = 0f) {
        DrawContextHolder.currentContext?.shape(x, y, width, height, tint(color1), radius, endColor = tint(color2), direction = direction)
    }

    @JvmOverloads
    fun drawHollowGradientRect(x: Float, y: Float, width: Float, height: Float, thickness: Float, color1: Int, color2: Int, direction: Any, radius: Float = 0f) {
        if (thickness > 0) DrawContextHolder.currentContext?.shape(x, y, width, height, tint(color1), radius,
            edge = thickness, endColor = tint(color2), direction = direction)
    }

    @JvmOverloads
    fun drawCheckerboard(x: Float, y: Float, width: Float, height: Float, radius: Float, size: Float = 4f) {
        if (size > 0) DrawContextHolder.currentContext?.shape(x, y, width, height, tint(-1), radius, edge = size, pipeline = GuiPipelines.checker)
    }

    fun drawHueBar(x: Float, y: Float, width: Float, height: Float, radius: Float) {
        DrawContextHolder.currentContext?.shape(x, y, width, height, tint(-1), radius, pipeline = GuiPipelines.hue)
    }

    fun getDefaultFont() = defaultFont

    @JvmOverloads
    fun text(text: String, x: Float, y: Float, size: Float, color: Int, font: Font? = defaultFont, align: Int) {
        val context = DrawContextHolder.currentContext ?: return
        if (font != null && size > 0 && text.isNotEmpty())
            GuiFonts.draw(context, font, text, x, y, size, tint(color), align)
    }

    @JvmOverloads
    fun textWidth(text: String, size: Float, font: Font? = defaultFont): Float =
        if (font == null || size <= 0f || text.isEmpty()) 0f else GuiFonts.width(font, text, size)

    fun loadImage(path: String) = path
    fun unloadImage(path: String) { deferredRenderWork.add { GuiImages.unloadImage(path) } }
    fun isImageLoaded(path: String) = GuiImages.isImageLoaded(path)

    protected fun image(texture: DynamicTexture, x: Float, y: Float, width: Float, height: Float, radius: Float, imageAlpha: Float) {
        val color = ARGB.multiplyAlpha(-1, alpha * imageAlpha.coerceIn(0f, 1f))
        DrawContextHolder.currentContext?.shape(x, y, width, height, color, radius, pipeline = GuiPipelines.image, texture = texture.guiTexture())
    }

    @JvmOverloads
    fun drawImageFromUrl(url: String, x: Float, y: Float, width: Float, height: Float, radius: Float = 0f, imageAlpha: Float = 1f) = Unit

    fun loadGif(path: String): GifData? = GuiImages.loadGif(path)
    fun unloadGif(path: String) { deferredRenderWork.add { GuiImages.unloadGif(path) } }

    @JvmOverloads
    fun drawGif(path: String, x: Float, y: Float, width: Float, height: Float, frameIndex: Int, radius: Float = 0f, imageAlpha: Float = 1f) {
        if (DrawContextHolder.currentContext == null) return
        image(GuiImages.frame(path, frameIndex) ?: return, x, y, width, height, radius, imageAlpha)
    }

    fun clearImageCache() { deferredRenderWork.add { GuiImages.clear() } }
    fun getCacheStats() = GuiImages.stats()

    fun destroy() {
        release {
            GuiImages.clear()
            GuiFonts.clear()
        }
    }
}

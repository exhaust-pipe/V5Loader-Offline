package com.chattriggers.ctjs.api.render

import com.chattriggers.ctjs.api.render.GuiRendererBackend.GifData
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.renderer.texture.DynamicTexture
import org.lwjgl.stb.STBImage
import org.lwjgl.system.MemoryStack
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO

internal object GuiImages {
    private val images = ConcurrentHashMap<String, DynamicTexture>()
    private val gifs = HashMap<String, Gif>()
    private var frameId = 0L

    fun beginFrame() { frameId++ }

    // Older scripts refer to the SVG source of a bundled PNG icon.
    private fun imageKey(path: String) = path.trim().let {
        if (it.endsWith(".svg", ignoreCase = true)) it.dropLast(4) + ".png" else it
    }

    fun image(path: String): DynamicTexture? {
        val key = imageKey(path)
        if (key.isEmpty() || "://" in key) return null
        images[key]?.let { return it }
        return try {
            val file = File(key)
            val stream = if (file.isFile) file.inputStream() else javaClass.getResourceAsStream(key) ?: return null
            val pixels = stream.use {
                if (key.endsWith(".png", true)) NativeImage.read(it)
                else ImageIO.read(it)?.toNativeImage() ?: return null
            }
            DynamicTexture({ "V5 image $key" }, pixels).also { images[key] = it }
        } catch (_: java.io.IOException) {
            null
        }
    }

    fun unloadImage(path: String) { images.remove(imageKey(path))?.close() }
    fun isImageLoaded(path: String) = images.containsKey(imageKey(path))

    private class Gif(val data: GifData, private val pixels: ByteBuffer) {
        var references = 1
        private val frameSize = pixels.remaining() / data.frameCount
        private val textures = mutableListOf<Frame>()

        private inner class Frame {
            val texture = DynamicTexture("V5 GIF", data.width, data.height, false)
            var lastDraw = -1L
            var index = -1
        }

        fun frame(index: Int): DynamicTexture {
            val i = Math.floorMod(index, data.frameCount)
            // A submitted quad keeps its texture until Minecraft renders the whole GUI.
            val slot = textures.find { it.index == i } ?: textures.find { it.lastDraw != frameId }
                ?: Frame().also(textures::add)
            if (slot.index != i) {
                checkNotNull(slot.texture.pixels).pixelBytes.put(0, pixels, i * frameSize, frameSize)
                slot.texture.upload()
                slot.index = i
            }
            slot.lastDraw = frameId
            return slot.texture
        }

        fun close() {
            textures.forEach { it.texture.close() }
            STBImage.stbi_image_free(pixels)
        }
    }

    @Synchronized
    fun loadGif(path: String): GifData? {
        gifs[path]?.let {
            it.references++
            return it.data
        }
        val file = File(path)
        if (!file.isFile) return null
        return try {
            val gif = decodeGif(file.readBytes()) ?: return null
            gifs[path] = gif
            gif.data
        } catch (error: Exception) {
            println("[V5] Failed to load GIF $path: ${error.message}")
            null
        }
    }

    private fun decodeGif(bytes: ByteArray): Gif? = MemoryStack.stackPush().use { stack ->
        val source = ByteBuffer.allocateDirect(bytes.size).put(bytes).flip()
        val delayPtr = stack.callocPointer(1)
        val w = IntArray(1)
        val h = IntArray(1)
        val count = IntArray(1)
        var buffer: ByteBuffer? = null
        try {
            buffer = STBImage.stbi_load_gif_from_memory(source, delayPtr, w, h, count, IntArray(1), 4) ?: return null
            if (count[0] <= 0 || buffer.remaining().toLong() != 4L * w[0] * h[0] * count[0]) return null
            val delays = if (delayPtr[0] == 0L) null else delayPtr.getIntBuffer(0, count[0])
            val info = GifData(w[0], h[0], count[0], IntArray(count[0]) { delays?.get(it)?.coerceAtLeast(10) ?: 100 })
            val gif = Gif(info, buffer)
            buffer = null
            gif
        } finally {
            if (buffer != null) STBImage.stbi_image_free(buffer)
            if (delayPtr[0] != 0L) STBImage.nstbi_image_free(delayPtr[0])
        }
    }

    @Synchronized
    fun frame(path: String, index: Int) = gifs[path]?.frame(index)

    @Synchronized
    fun unloadGif(path: String) {
        val gif = gifs[path] ?: return
        if (--gif.references <= 0) gifs.remove(path)?.close()
    }

    @Synchronized
    fun clear() {
        images.values.forEach { it.close() }
        images.clear()
        gifs.values.forEach { it.close() }
        gifs.clear()
    }

    @Synchronized
    fun stats() = "Images: ${images.size}, GIFs: ${gifs.size}"
}

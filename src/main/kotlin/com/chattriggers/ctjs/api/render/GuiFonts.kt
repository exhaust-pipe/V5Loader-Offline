package com.chattriggers.ctjs.api.render

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.texture.DynamicTexture
import org.lwjgl.stb.STBTTFontinfo
import org.lwjgl.stb.STBTruetype.*
import java.lang.ref.Reference
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.hypot
import kotlin.math.roundToInt

internal object GuiFonts {
    private const val PAGE_SIZE = 512
    private const val MAX_LAYOUTS = 256
    private const val MAX_CACHED_LENGTH = 128
    private val faces = ConcurrentHashMap<Font, Face>()
    private val pages = mutableListOf<Page>()

    // Script initialization measures text off the render thread. Only draw() touches the GPU.
    private class Face(font: Font) {
        private val data = font.buffer()
        val info = STBTTFontinfo.create()
        val ascent: Int
        val descent: Int
        private val metrics = ConcurrentHashMap<Int, Metric>()
        private val glyphs = HashMap<Int, Glyph?>()
        private val layouts = Collections.synchronizedMap(object : LinkedHashMap<String, Layout>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Layout>) = size > MAX_LAYOUTS
        })

        init {
            require(stbtt_InitFont(info, data)) { "Invalid font: ${font.name}" }
            val top = IntArray(1)
            val bottom = IntArray(1)
            stbtt_GetFontVMetrics(info, top, bottom, null)
            ascent = top[0]
            descent = bottom[0]
        }

        fun scale(size: Float) = size / (ascent - descent)

        fun width(text: String, size: Float): Float {
            val width = layouts[text]?.width ?: measure(text) { _, _ -> }
            return width * scale(size)
        }

        // Keep offsets in font units so measuring and drawing at different scales agree.
        fun layout(text: String, pixels: Int): Layout {
            val cacheable = text.length <= MAX_CACHED_LENGTH
            if (cacheable) layouts[text]?.let { if (it.pixels == pixels) return it }

            val glyphs = arrayOfNulls<Glyph>(text.length)
            val offsets = IntArray(text.length)
            var count = 0
            val width = measure(text) { index, offset ->
                val glyph = glyph(index, pixels)
                if (glyph != null) {
                    glyphs[count] = glyph
                    offsets[count++] = offset
                }
            }
            val layout = Layout(pixels, glyphs, offsets, count, width)
            if (cacheable) layouts[text] = layout
            return layout
        }

        private inline fun measure(text: String, visit: (Int, Int) -> Unit): Int {
            var cursor = 0
            var previous = 0
            var offset = 0
            while (offset < text.length) {
                val cp = text.codePointAt(offset)
                offset += Character.charCount(cp)
                val metric = metrics.computeIfAbsent(cp) {
                    val index = stbtt_FindGlyphIndex(info, it)
                    val advance = IntArray(1)
                    stbtt_GetGlyphHMetrics(info, index, advance, null)
                    Metric(index, advance[0])
                }
                if (previous != 0) cursor += stbtt_GetGlyphKernAdvance(info, previous, metric.index)
                visit(metric.index, cursor)
                cursor += metric.advance
                previous = metric.index
            }
            // STB stores a native pointer into data, even when reload clears the face cache.
            Reference.reachabilityFence(data)
            return cursor
        }

        private fun glyph(index: Int, pixels: Int): Glyph? {
            val key = (pixels shl 16) or index
            if (glyphs.containsKey(key)) return glyphs[key]
            val w = IntArray(1)
            val h = IntArray(1)
            val dx = IntArray(1)
            val dy = IntArray(1)
            val scale = scale(pixels.toFloat())
            val bitmap = stbtt_GetGlyphBitmap(info, scale, scale, index, w, h, dx, dy)
            val glyph = if (bitmap == null) null else try {
                val width = w[0]
                val height = h[0]
                require(width + 2 <= PAGE_SIZE && height + 2 <= PAGE_SIZE) { "Oversized glyph" }
                val page = pages.lastOrNull()?.takeIf { it.fits(width, height) } ?: Page().also(pages::add)
                val image = checkNotNull(page.texture.pixels)
                for (y in 0 until height) for (x in 0 until width) {
                    image.setPixel(page.x + x, page.y + y, (bitmap[y * width + x].toInt() shl 24) or 0xffffff)
                }
                val result = Glyph(page, page.x, page.y, dx[0], dy[0], width, height)
                page.x += width + 2
                page.row = maxOf(page.row, height)
                page.dirty = true
                result
            } finally {
                stbtt_FreeBitmap(bitmap)
            }
            glyphs[key] = glyph
            return glyph
        }
    }

    private class Layout(val pixels: Int, val glyphs: Array<Glyph?>, val offsets: IntArray, val count: Int, val width: Int)
    private class Metric(val index: Int, val advance: Int)
    private class Glyph(val page: Page, u: Int, v: Int, val dx: Int, val dy: Int, val width: Int, val height: Int) {
        val u0 = u.toFloat() / PAGE_SIZE
        val v0 = v.toFloat() / PAGE_SIZE
        val u1 = (u + width).toFloat() / PAGE_SIZE
        val v1 = (v + height).toFloat() / PAGE_SIZE
    }

    private class Page {
        val texture = DynamicTexture("V5 font", PAGE_SIZE, PAGE_SIZE, true).apply {
            checkNotNull(pixels).fillRect(0, 0, PAGE_SIZE, PAGE_SIZE, 0xffffff)
        }
        val setup = texture.guiTexture()
        var x = 1
        var y = 1
        var row = 0
        var dirty = false

        fun fits(width: Int, height: Int): Boolean {
            if (x + width >= PAGE_SIZE) {
                y += row + 2
                x = 1
                row = 0
            }
            return y + height < PAGE_SIZE
        }
    }

    fun width(font: Font, text: String, size: Float): Float =
        faces.computeIfAbsent(font, ::Face).width(text, size)

    fun draw(context: GuiGraphicsExtractor, font: Font, text: String, x: Float, y: Float, size: Float, color: Int, align: Int) {
        if (color ushr 24 == 0) return
        val face = faces.computeIfAbsent(font, ::Face)
        val pose = context.snapshotPose()
        val height = size * hypot(pose.m10(), pose.m11()) * Minecraft.getInstance().window.guiScale
        val pixels = (height * 0.6f).roundToInt().coerceIn(4, 48) * 2
        val unit = size / pixels
        val scale = face.scale(size)
        val layout = face.layout(text, pixels)
        val glyphs = layout.glyphs
        val width = layout.width * scale
        val left = when {
            align and 2 != 0 -> x - width / 2f
            align and 4 != 0 -> x - width
            else -> x
        }
        val baseline = y + scale * when {
            align and 8 != 0 -> face.ascent.toFloat()
            align and 16 != 0 -> (face.ascent + face.descent) / 2f
            align and 32 != 0 -> face.descent.toFloat()
            else -> 0f
        }

        // Submit one element per contiguous atlas run instead of a GUI layer per glyph.
        var first = 0
        while (first < layout.count) {
            val page = glyphs[first]!!.page
            var end = first + 1
            while (end < layout.count && glyphs[end]!!.page === page) end++
            val range = first until end
            context.submit(pose, left - unit, baseline - face.ascent * scale - unit, width + 2 * unit,
                size + 2 * unit, RenderPipelines.GUI_TEXTURED, page.setup) { vertices ->
                for (i in range) {
                    val g = glyphs[i]!!
                    val x0 = left + layout.offsets[i] * scale + g.dx * unit
                    val y0 = baseline + g.dy * unit
                    val x1 = x0 + g.width * unit
                    val y1 = y0 + g.height * unit
                    vertices.addVertexWith2DPose(pose, x0, y0).setUv(g.u0, g.v0).setColor(color)
                    vertices.addVertexWith2DPose(pose, x0, y1).setUv(g.u0, g.v1).setColor(color)
                    vertices.addVertexWith2DPose(pose, x1, y1).setUv(g.u1, g.v1).setColor(color)
                    vertices.addVertexWith2DPose(pose, x1, y0).setUv(g.u1, g.v0).setColor(color)
                }
            }
            first = end
        }
    }

    fun upload() {
        for (page in pages) if (page.dirty) {
            page.texture.upload()
            page.dirty = false
        }
    }

    fun clear() {
        faces.clear()
        pages.forEach { it.texture.close() }
        pages.clear()
    }
}

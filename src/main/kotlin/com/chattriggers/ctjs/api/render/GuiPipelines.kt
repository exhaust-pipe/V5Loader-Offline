package com.chattriggers.ctjs.api.render

import com.chattriggers.ctjs.MCVertexFormat
import com.chattriggers.ctjs.internal.utils.Initializer
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexConsumer
//? if >=26.3 {
/*import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.pipeline.RenderPipeline
import com.mojang.renderpearl.api.textures.FilterMode
*///?} else {
import com.mojang.blaze3d.GpuFormat
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.textures.FilterMode
//?}
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.state.gui.GuiElementRenderState
import net.minecraft.client.renderer.state.gui.GuiRenderState
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.resources.Identifier
import net.minecraft.util.ARGB
import org.joml.Matrix3x2f
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

internal object GuiPipelines : Initializer {
    // All parameters travel with the quad so the vanilla GUI renderer can batch independent shapes.
    private val format = MCVertexFormat.builder(0)
        .addAttribute(DefaultVertexFormat.POSITION_SEMANTIC_NAME, GpuFormat.RGB32_FLOAT)
        .addAttribute(DefaultVertexFormat.COLOR_SEMANTIC_NAME, GpuFormat.RGBA8_UNORM)
        .addAttribute(DefaultVertexFormat.UV0_SEMANTIC_NAME, GpuFormat.RG32_FLOAT)
        .addAttribute(DefaultVertexFormat.UV1_SEMANTIC_NAME, GpuFormat.RG16_SINT)
        .addAttribute(DefaultVertexFormat.UV2_SEMANTIC_NAME, GpuFormat.RG16_SINT)
        .addAttribute(DefaultVertexFormat.LINE_WIDTH_SEMANTIC_NAME, GpuFormat.R32_FLOAT)
        .build()
    private val shader = Identifier.fromNamespaceAndPath("v5", "core/shape")
    val shape = pipeline("shape")
    val image = pipeline("image", "V5_IMAGE")
    val checker = pipeline("checker", "V5_CHECKER")
    val hue = pipeline("hue", "V5_HUE")

    private fun pipeline(name: String, define: String? = null): RenderPipeline {
        val snippet = if (define == "V5_IMAGE") RenderPipelines.GUI_TEXTURED_SNIPPET else RenderPipelines.GUI_SNIPPET
        val builder = RenderPipeline.builder(snippet)
            .withLocation(Identifier.fromNamespaceAndPath("v5", "pipeline/$name"))
            .withVertexShader(shader)
            .withFragmentShader(shader)
            .withVertexBinding(0, format)
            .withCull(false)
        if (define != null) builder.withShaderDefine(define)
        return builder.build()
    }

    override fun init() {
        listOf(shape, image, checker, hue).forEach { RenderPipelines.register(it) }
    }
}

internal fun DynamicTexture.guiTexture(): TextureSetup =
    TextureSetup.singleTexture(textureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))

internal class GuiBatches(private val state: GuiRenderState) {
    interface Owner {
        fun v5Batches(): GuiBatches
    }

    private var pending: Batch? = null

    fun submit(pipeline: RenderPipeline, texture: TextureSetup, clip: ScreenRectangle?, bounds: ScreenRectangle, build: (VertexConsumer) -> Unit) {
        val batch = pending
        if (batch != null && batch.pipeline() === pipeline && batch.textureSetup() == texture && batch.scissorArea() == clip) {
            batch.append(bounds, build)
        } else {
            flush()
            pending = Batch(pipeline, texture, clip, bounds, build)
        }
    }

    fun flush() {
        val batch = pending ?: return
        pending = null
        state.addGuiElement(batch)
    }

    // Vanilla chooses a layer from the final bounds. Never extend a batch after submission.
    private class Batch(
        private val pipeline: RenderPipeline, private val texture: TextureSetup, private val clip: ScreenRectangle?,
        private var area: ScreenRectangle, private val first: (VertexConsumer) -> Unit,
    ) : GuiElementRenderState {
        private var rest: ArrayList<(VertexConsumer) -> Unit>? = null

        fun append(bounds: ScreenRectangle, build: (VertexConsumer) -> Unit) {
            if (!area.encompasses(bounds)) {
                val left = minOf(area.left(), bounds.left())
                val top = minOf(area.top(), bounds.top())
                area = ScreenRectangle(left, top, maxOf(area.right(), bounds.right()) - left, maxOf(area.bottom(), bounds.bottom()) - top)
            }
            val commands = rest ?: ArrayList<(VertexConsumer) -> Unit>(4).also { rest = it }
            commands.add(build)
        }

        override fun pipeline() = pipeline
        override fun textureSetup() = texture
        override fun scissorArea() = clip
        override fun bounds() = area
        override fun buildVertices(consumer: VertexConsumer) {
            first(consumer)
            rest?.forEach { it(consumer) }
        }
    }
}

internal val GuiGraphicsExtractor.batches get() = (guiRenderState as GuiBatches.Owner).v5Batches()

private val identityPose = Matrix3x2f()

// Deferred vertices need a stable pose. Only share the identity, and treat snapshots as read-only.
internal fun GuiGraphicsExtractor.snapshotPose(): Matrix3x2f {
    val current = pose()
    return if (current.equals(identityPose, 0f)) identityPose else Matrix3x2f(current)
}

internal fun GuiGraphicsExtractor.submit(
    pose: Matrix3x2f, x: Float, y: Float, width: Float, height: Float,
    pipeline: RenderPipeline, texture: TextureSetup, build: (VertexConsumer) -> Unit,
) {
    val left = floor(x).toInt()
    val top = floor(y).toInt()
    val rect = ScreenRectangle(left, top, ceil(x + width).toInt() - left, ceil(y + height).toInt() - top)
    val area = if (pose === identityPose) rect else rect.transformMaxBounds(pose)
    val clip = scissorStack.peek()
    val bounds = if (clip == null || clip.encompasses(area)) area else area.intersection(clip) ?: return
    if (bounds.width <= 0 || bounds.height <= 0) return
    batches.submit(pipeline, texture, clip, bounds, build)
}

internal fun GuiGraphicsExtractor.shape(
    x: Float, y: Float, width: Float, height: Float, color: Int,
    tl: Float = 0f, tr: Float = tl, br: Float = tl, bl: Float = tl,
    edge: Float = 0f, endColor: Int = color, direction: Any? = null,
    pipeline: RenderPipeline = GuiPipelines.shape, texture: TextureSetup = TextureSetup.noTexture(),
    pose: Matrix3x2f = snapshotPose(),
) {
    if (width <= 0f || height <= 0f || (color or endColor) ushr 24 == 0) return
    val limit = min(width, height) * 0.5f
    fun radius(r: Float) = (r.coerceIn(0f, min(limit, 2047f)) * 16f).roundToInt()
    val r0 = radius(tl)
    val r1 = radius(tr)
    val r2 = radius(br)
    val r3 = radius(bl)
    val padding = 1f + if (pipeline == GuiPipelines.shape) abs(edge) * 0.5f else 0f
    val halfW = width * 0.5f + padding
    val halfH = height * 0.5f + padding
    val cx = x + width * 0.5f
    val cy = y + height * 0.5f

    val gradient = if (color == endColor) null else direction.toString()
    submit(pose, x - padding, y - padding, halfW * 2f, halfH * 2f, pipeline, texture) { vertices ->
        fun vertex(dx: Float, dy: Float, tint: Int) {
            vertices.addVertexWith2DPose(pose, cx + dx, cy + dy)
                .setColor(tint).setUv(dx, dy).setUv1(r0, r1).setUv2(r2, r3).setLineWidth(edge)
        }
        fun quad(topLeft: Int, topRight: Int, bottomRight: Int, bottomLeft: Int) {
            vertex(-halfW, -halfH, topLeft)
            vertex(-halfW, halfH, bottomLeft)
            vertex(halfW, halfH, bottomRight)
            vertex(halfW, -halfH, topRight)
        }

        when (gradient) {
            "TopToBottom" -> quad(color, color, endColor, endColor)
            "TopLeftToBottomRight", "BottomLeftToTopRight" -> {
                val t = width * width / (width * width + height * height)
                val alongX = ARGB.linearLerp(t, color, endColor)
                val alongY = ARGB.linearLerp(1f - t, color, endColor)
                if (gradient == "BottomLeftToTopRight") quad(alongY, endColor, alongX, color)
                else quad(color, alongX, endColor, alongY)
            }
            else -> quad(color, endColor, endColor, color)
        }
    }
}

package com.chattriggers.ctjs.api.render

import com.chattriggers.ctjs.CTJS
import com.chattriggers.ctjs.api.client.Client
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.state.gui.BlitRenderState
import net.minecraft.client.renderer.texture.DynamicTexture
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

class Image(var image: BufferedImage?) {
    private var texture: DynamicTexture? = null
    private val textureWidth = image?.width ?: 0
    private val textureHeight = image?.height ?: 0
    private val aspectRatio = if (textureHeight != 0) textureHeight.toFloat() / textureWidth else 0f

    init {
        CTJS.images.add(this)
        Client.scheduleTask {
            val source = image ?: return@scheduleTask
            texture = DynamicTexture({ "CT image" }, source.toNativeImage())
        }
    }

    fun getTextureWidth(): Int = textureWidth
    fun getTextureHeight(): Int = textureHeight
    fun getTexture(): DynamicTexture? = texture

    internal fun blit(context: GuiGraphicsExtractor, x: Int, y: Int, width: Int, height: Int) {
        val source = texture ?: return
        // A vanilla toast can draw an image outside a script scope, with no pending-batch flush.
        if (context !== DrawContextHolder.currentContext) {
            context.blit(source.textureView, source.sampler, x, y, x + width, y + height, 0f, 1f, 0f, 1f)
            return
        }
        val setup = TextureSetup.singleTexture(source.textureView, source.sampler)
        val clip = context.scissorStack.peek()
        val blit = BlitRenderState(RenderPipelines.GUI_TEXTURED, setup, context.snapshotPose(),
            x, y, x + width, y + height, 0f, 1f, 0f, 1f, -1, clip)
        context.batches.submit(blit.pipeline(), setup, clip, blit.bounds() ?: return) { blit.buildVertices(it) }
    }

    fun destroy() {
        val owned = texture
        texture = null
        image = null
        CTJS.images.remove(this)
        if (owned != null) Render2D.release(owned::close)
    }

    @JvmOverloads
    fun draw(x: Float, y: Float, width: Float? = null, height: Float? = null) = apply {
        val (drawWidth, drawHeight) = when {
            width == null && height == null -> textureWidth.toFloat() to textureHeight.toFloat()
            width == null -> requireNotNull(height) / aspectRatio to height
            height == null -> width to width * aspectRatio
            else -> width to height
        }
        if (texture != null) Render2D.drawImage(this, x, y, drawWidth, drawHeight)
    }

    companion object {
        @JvmStatic fun fromFile(file: File) = Image(ImageIO.read(file))
        @JvmStatic fun fromFile(file: String) = Image(ImageIO.read(File(file)))
        @JvmStatic fun fromAsset(name: String) = Image(ImageIO.read(File(CTJS.assetsDir, name)))

        @JvmStatic
        @JvmOverloads
        fun fromUrl(url: String, cachedImageName: String? = null): Image {
            throw UnsupportedOperationException("Remote images are disabled in V5 Offline; use a local image file")
        }
    }
}

internal fun BufferedImage.toNativeImage(): NativeImage {
    val result = NativeImage(width, height, false)
    for (y in 0 until height) for (x in 0 until width) result.setPixel(x, y, getRGB(x, y))
    return result
}

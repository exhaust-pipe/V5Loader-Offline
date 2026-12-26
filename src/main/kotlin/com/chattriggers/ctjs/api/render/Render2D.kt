package com.chattriggers.ctjs.api.render

import com.chattriggers.ctjs.api.client.Client
import com.chattriggers.ctjs.api.client.Player
import com.chattriggers.ctjs.api.entity.PlayerMP
import com.chattriggers.ctjs.api.message.ChatLib
import com.chattriggers.ctjs.api.vec.Vec3f
import com.chattriggers.ctjs.engine.LogType
import com.chattriggers.ctjs.engine.printToConsole
import com.chattriggers.ctjs.internal.utils.getOrDefault
import com.chattriggers.ctjs.internal.utils.toRadians
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.player.AbstractClientPlayer
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.player.PlayerModelType
import net.minecraft.world.entity.player.PlayerSkin
import net.minecraft.world.item.ItemStack
import org.joml.Quaternionf
import org.joml.Vector3f
import org.mozilla.javascript.NativeObject
import kotlin.collections.ArrayDeque
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.roundToInt
import kotlin.math.sin

object Render2D : GuiRendererBackend() {
    private val NEWLINE_REGEX = """\n|\r\n?""".toRegex()

    private var matrixStack = PoseStack()
    private val matrixStackStack = ArrayDeque<PoseStack>()

    private var matrixBase = 0

    @JvmField
    val screen = ScreenWrapper()

    @JvmStatic
    var partialTicks = 0f
        internal set

    @JvmField
    val BLACK = getColor(0, 0, 0, 255)

    @JvmField
    val DARK_BLUE = getColor(0, 0, 190, 255)

    @JvmField
    val DARK_GREEN = getColor(0, 190, 0, 255)

    @JvmField
    val DARK_AQUA = getColor(0, 190, 190, 255)

    @JvmField
    val DARK_RED = getColor(190, 0, 0, 255)

    @JvmField
    val DARK_PURPLE = getColor(190, 0, 190, 255)

    @JvmField
    val GOLD = getColor(217, 163, 52, 255)

    @JvmField
    val GRAY = getColor(190, 190, 190, 255)

    @JvmField
    val DARK_GRAY = getColor(63, 63, 63, 255)

    @JvmField
    val BLUE = getColor(63, 63, 254, 255)

    @JvmField
    val GREEN = getColor(63, 254, 63, 255)

    @JvmField
    val AQUA = getColor(63, 254, 254, 255)

    @JvmField
    val RED = getColor(254, 63, 63, 255)

    @JvmField
    val LIGHT_PURPLE = getColor(254, 63, 254, 255)

    @JvmField
    val YELLOW = getColor(254, 254, 63, 255)

    @JvmField
    val WHITE = getColor(255, 255, 255, 255)

    @JvmStatic
    fun color(color: Int): Long {
        return when (color) {
            0 -> BLACK
            1 -> DARK_BLUE
            2 -> DARK_GREEN
            3 -> DARK_AQUA
            4 -> DARK_RED
            5 -> DARK_PURPLE
            6 -> GOLD
            7 -> GRAY
            8 -> DARK_GRAY
            9 -> BLUE
            10 -> GREEN
            11 -> AQUA
            12 -> RED
            13 -> LIGHT_PURPLE
            14 -> YELLOW
            else -> WHITE
        }
    }

    @JvmStatic
    fun getFontRenderer() = Client.getMinecraft().font

    @JvmStatic
    fun getRenderManager() = Client.getMinecraft().levelRenderer

    @JvmStatic
    fun getStringWidth(text: String) = getFontRenderer().width(ChatLib.addColor(text))

    @JvmStatic
    @JvmOverloads
    fun getColor(red: Int, green: Int, blue: Int, alpha: Int = 255): Long {
        return ((alpha.coerceIn(0, 255) shl 24) or
                (red.coerceIn(0, 255) shl 16) or
                (green.coerceIn(0, 255) shl 8) or
                blue.coerceIn(0, 255)).toLong()
    }

    @JvmStatic
    @JvmOverloads
    fun getRainbow(step: Float, speed: Float = 1f): Long {
        val red = ((sin(step / speed) + 0.75) * 170).toInt()
        val green = ((sin(step / speed + 2 * PI / 3) + 0.75) * 170).toInt()
        val blue = ((sin(step / speed + 4 * PI / 3) + 0.75) * 170).toInt()
        return getColor(red, green, blue)
    }

    @JvmStatic
    @JvmOverloads
    fun getRainbowColors(step: Float, speed: Float = 1f): IntArray {
        val red = ((sin(step / speed) + 0.75) * 170).toInt()
        val green = ((sin(step / speed + 2 * PI / 3) + 0.75) * 170).toInt()
        val blue = ((sin(step / speed + 4 * PI / 3) + 0.75) * 170).toInt()
        return intArrayOf(red, green, blue)
    }

    @JvmStatic
    fun deleteTexture(texture: Image) = apply {
        texture.destroy()
    }

    @JvmStatic
    @JvmOverloads
    fun pushMatrix(stack: PoseStack = matrixStack) = apply {
        matrixStackStack.addLast(matrixStack)
        matrixStack = stack
        stack.pushPose()
        save()
    }

    @JvmStatic
    fun popMatrix() = apply {
        if (matrixStackStack.size <= matrixBase) {
            "Warning: Render function has too many calls to Render2D.popMatrix()".printToConsole(LogType.WARN)
            return@apply
        }
        matrixStack.popPose()
        matrixStack = matrixStackStack.removeLast()
        restore()
    }

    @JvmStatic
    @JvmOverloads
    fun translate(x: Float, y: Float, z: Float = 0.0F) = apply {
        DrawContextHolder.currentContext?.pose()?.translate(x, y) ?: matrixStack.translate(x, y, z)
    }

    @JvmStatic
    @JvmOverloads
    fun scale(scaleX: Float, scaleY: Float = scaleX, scaleZ: Float = 1f) = apply {
        DrawContextHolder.currentContext?.pose()?.scale(scaleX, scaleY) ?: matrixStack.scale(scaleX, scaleY, scaleZ)
    }

    @JvmStatic
    @JvmOverloads
    fun rotate(angle: Float, x: Float = 0f, y: Float = 0f, z: Float = 1f) = apply {
        val pose = DrawContextHolder.currentContext?.pose()
        if (pose != null && x == 0f && y == 0f) pose.rotate((angle * z).toRadians())
        else multiply(Quaternionf().rotationAxis(angle.toRadians(), x, y, z))
    }

    @JvmStatic
    fun multiply(quaternion: Quaternionf) = apply {
        /*? if >=26.3 {*//*matrixStack.rotate(quaternion)*//*?} else {*/ matrixStack.mulPose(quaternion) /*?}*/
    }

    @JvmStatic
    fun fixAlpha(color: Long): Long {
        val alpha = color ushr 24 and 255
        return if (alpha < 10)
            (color and 0xFF_FF_FF) or 0xA_FF_FF_FF
        else color
    }

    /**
     * Gets a fixed render position from x, y, and z inputs adjusted with partial ticks
     * @param x the X coordinate
     * @param y the Y coordinate
     * @param z the Z coordinate
     * @return the Vec3f position to render at
     */
    @JvmStatic
    fun getRenderPos(x: Float, y: Float, z: Float): Vec3f {
        return Vec3f(
            x - Player.getRenderX().toFloat(),
            y - Player.getRenderY().toFloat(),
            z - Player.getRenderZ().toFloat()
        )
    }

    @JvmStatic
    @JvmOverloads
    fun drawString(
        text: String,
        x: Float,
        y: Float,
        color: Long = WHITE,
        shadow: Boolean = false,
    ) {
        val fr = getFontRenderer()
        var newY = y
        DrawContextHolder.currentContext?.let { context ->
            splitText(text).lines.forEach {
                context.text(fr, it, x.roundToInt(), newY.roundToInt(), color.toInt(), shadow)
                newY += fr.lineHeight
            }
            return
        }
    }

    @JvmStatic
    @JvmOverloads
    fun drawStringWithShadow(text: String, x: Float, y: Float, color: Long = WHITE) =
        drawString(text, x, y, color, shadow = true)

    internal data class TextLines(val lines: List<String>, val width: Float, val height: Float)

    internal fun splitText(text: String): TextLines {
        val lines = ChatLib.addColor(text).split(NEWLINE_REGEX)
        return TextLines(
            lines,
            lines.maxOf { getFontRenderer().width(it) }.toFloat(),
            (getFontRenderer().lineHeight * lines.size + (lines.size - 1)).toFloat(),
        )
    }

    // Rhino looks up instance methods before static methods. Keep both overloads in the same group.
    @JvmStatic
    @JvmOverloads
    fun drawImage(path: String, x: Float, y: Float, width: Float, height: Float, radius: Float = 0f, imageAlpha: Float = 1f) {
        if (DrawContextHolder.currentContext == null) return
        image(GuiImages.image(path) ?: return, x, y, width, height, radius, imageAlpha)
    }

    @JvmStatic
    fun drawImage(image: Image, x: Float, y: Float, width: Float, height: Float) {
        val context = DrawContextHolder.currentContext ?: return
        image.blit(context, x.roundToInt(), y.roundToInt(), width.roundToInt(), height.roundToInt())
    }

    /**
     * Draws a player entity to the screen, similar to the one displayed in the inventory screen.
     *
     * Takes a parameter with the following options:
     * - player: The player entity to draw. Can be a [PlayerMP] or [AbstractClientPlayerEntity].
     *           Defaults to Player.toMC()
     * - x: The x position on the screen to render the player
     * - y: The y position on the screen to render the player
     * - size: The size of the rendered player
     * - rotate: Whether the player should look at the mouse cursor, similar to the inventory screen
     * - pitch: The pitch the rendered player will face, if rotate is false
     * - yaw: The yaw the rendered player will face, if rotate is false
     * - showNametag: Whether the nametag of the player should be rendered
     * - showArmor: Whether the armor of the player should be rendered
     * - showCape: Whether the cape of the player should be rendered
     * - showHeldItem: Whether the held item of the player should be rendered
     * - showArrows: Whether any arrows stuck in the player's model should be rendered
     * - showElytra: Whether the player's Elytra should be rendered
     * - showParrot: Whether a perched parrot should be rendered
     * - showBeeStinger: Whether any stuck bee stingers should be rendered
     *
     * @param obj An options bag
     */
    @JvmStatic
    fun drawPlayer(obj: NativeObject) {
        val context = DrawContextHolder.currentContext ?: return
        val entity = obj["player"].let {
            it as? AbstractClientPlayer
                ?: ((it as? PlayerMP)?.toMC() as? AbstractClientPlayer)
                ?: Player.toMC()
                ?: return
        }

        val x = obj.getOrDefault<Number>("x", 0).toInt()
        val y = obj.getOrDefault<Number>("y", 0).toInt()
        val size = obj.getOrDefault<Number>("size", 20).toFloat()
        if (size <= 0f || !size.isFinite()) return
        val rotate = obj.getOrDefault<Boolean>("rotate", false)
        val pitch = obj.getOrDefault<Number>("pitch", 0f).toFloat()
        val yaw = obj.getOrDefault<Number>("yaw", 0f).toFloat()
        val dispatcher = Client.getMinecraft().entityRenderDispatcher
        val state = dispatcher.getRenderer(entity).createRenderState(entity, 1f) as? AvatarRenderState ?: return
        state.shadowPieces.clear()
        state.outlineColor = 0
        state.boundingBoxHeight /= state.scale
        state.boundingBoxWidth /= state.scale
        state.scale = 1f
        val (turn, tilt) = if (rotate) {
            val mouseX = x - Client.getMouseX()
            val mouseY = y - Client.getMouseY() - entity.eyeHeight * size
            atan(mouseX / 40f).toFloat() * 20f to atan(mouseY / 40f).toFloat() * 20f
        } else yaw to pitch
        state.bodyRot = 180f + turn
        state.yRot = if (rotate) turn else 0f
        state.xRot = -tilt
        if (!obj.getOrDefault<Boolean>("showNametag", false)) {
            state.nameTag = null
            state.scoreText = null
        }
        if (!obj.getOrDefault<Boolean>("showArmor", false)) {
            state.headEquipment = ItemStack.EMPTY
            state.legsEquipment = ItemStack.EMPTY
            state.feetEquipment = ItemStack.EMPTY
            state.headItem.clear()
        }
        val wings = state.chestEquipment.has(DataComponents.GLIDER)
        if (!obj.getOrDefault<Boolean>(if (wings) "showElytra" else "showArmor", false)) state.chestEquipment = ItemStack.EMPTY
        if (!obj.getOrDefault<Boolean>("showHeldItem", false)) {
            state.rightHandItemState.clear()
            state.leftHandItemState.clear()
            state.heldOnHead.clear()
        }
        if (!obj.getOrDefault<Boolean>("showCape", false)) state.showCape = false
        if (!obj.getOrDefault<Boolean>("showArrows", false)) state.arrowCount = 0
        if (!obj.getOrDefault<Boolean>("showBeeStinger", false)) state.stingerCount = 0
        if (!obj.getOrDefault<Boolean>("showParrot", false)) {
            state.parrotOnLeftShoulder = null
            state.parrotOnRightShoulder = null
        }
        if (obj.has("slim", obj)) {
            val skin = state.skin
            val model = if (obj.getOrDefault<Boolean>("slim", false)) PlayerModelType.SLIM else PlayerModelType.WIDE
            state.skin = PlayerSkin(skin.body(), skin.cape(), skin.elytra(), model, skin.secure())
        }
        val camera = Quaternionf().rotateX(tilt.toRadians())
        val rotation = Quaternionf().rotateZ(PI.toFloat()).mul(camera)
        val extent = kotlin.math.ceil(size * 1.5f).toInt()
        val centerY = y - size.roundToInt()
        context.entity(state, size, Vector3f(0f, 1f, 0f), rotation, camera,
            x - extent, centerY - extent, x + extent, centerY + extent)
    }

    internal fun withMatrix(stack: PoseStack? = null, partialTicks: Float = Render2D.partialTicks, block: () -> Unit) {
        Render2D.partialTicks = partialTicks
        val previousBase = matrixBase
        val previousStateBase = stateBase
        val savedStates = stateDepth
        pushMatrix(stack ?: matrixStack)
        matrixBase = matrixStackStack.size
        stateBase = stateDepth
        try {
            block()
        } finally {
            if (matrixStackStack.size > matrixBase) {
                "Warning: Render function missing a call to Render2D.popMatrix()".printToConsole(LogType.WARN)
                while (matrixStackStack.size > matrixBase) popMatrix()
            }
            stateBase = previousStateBase
            matrixBase = previousBase
            popMatrix()
            while (stateDepth > savedStates) restore()
        }
    }

    class ScreenWrapper {
        fun getWidth(): Int = Client.getMinecraft().window.guiScaledWidth

        fun getHeight(): Int = Client.getMinecraft().window.guiScaledHeight

        fun getScale(): Double = Client.getMinecraft().window.guiScale.toDouble()
    }
}

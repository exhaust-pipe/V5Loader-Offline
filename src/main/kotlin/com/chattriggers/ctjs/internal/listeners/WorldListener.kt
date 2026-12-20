package com.chattriggers.ctjs.internal.listeners

import com.chattriggers.ctjs.MCBlockPos
import com.chattriggers.ctjs.api.render.Render2D
import com.chattriggers.ctjs.internal.engine.CTEvents
import com.chattriggers.ctjs.api.triggers.CancellableEvent
import com.chattriggers.ctjs.api.triggers.TriggerType
import com.chattriggers.ctjs.internal.engine.JSLoader
import com.mojang.blaze3d.ProjectionType
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.core.BlockPos
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Matrix4fc
import org.joml.Vector3f

object WorldListener {
    var matrixStack: PoseStack? = null
    var renderTracerStart: Vec3? = null
        private set
    private var deltaTicks: Float = 1f

    fun setRenderCamera(camera: CameraRenderState, worldProjection: Matrix4fc) {
        val offset = Vector3f()
        val depth = camera.projectionMatrix.transformProject(0f, 0f, -0.1f, offset).z
        // Gizmo lines use VIEW_SHRINK from rendertype_lines.vsh and the perspective layer offset.
        val lineViewProjection = Matrix4f(worldProjection).scale(1f - 1f / 256f).mul(camera.viewRotationMatrix)
        ProjectionType.PERSPECTIVE.applyLayeringTransform(lineViewProjection, 1f)
        lineViewProjection.invert().transformProject(0f, 0f, depth, offset)
        renderTracerStart = if (offset.isFinite) camera.pos.add(Vec3(offset)) else null
    }

    fun triggerBlockOutline(bp: MCBlockPos): Boolean {
        if (!JSLoader.hasTriggers(TriggerType.BLOCK_HIGHLIGHT)) return false

        val event = CancellableEvent()
        TriggerType.BLOCK_HIGHLIGHT.triggerAll(
            /*? if >=26.3 {*//*BlockPos(bp.x, bp.y, bp.z)*//*?} else {*/ BlockPos(bp) /*?}*/,
            event,
        )
        return event.isCanceled()
    }

    fun triggerRenderStart(ticks: Float) {
        deltaTicks = ticks
        if (matrixStack == null || !JSLoader.hasTriggers(TriggerType.PRE_RENDER_WORLD)) return
        Render2D.withMatrix(matrixStack, ticks) {
            TriggerType.PRE_RENDER_WORLD.triggerAll(ticks)
        }
    }

    fun triggerRenderLast() {
        val stack = matrixStack ?: return
        if (JSLoader.hasTriggers(TriggerType.POST_RENDER_WORLD)) Render2D.withMatrix(stack, deltaTicks) {
            TriggerType.POST_RENDER_WORLD.triggerAll(deltaTicks)
        }
        CTEvents.POST_RENDER_WORLD.invoker().render(stack, deltaTicks)
    }
}

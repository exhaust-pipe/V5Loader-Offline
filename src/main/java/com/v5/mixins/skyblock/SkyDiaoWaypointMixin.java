package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "pers.XiaoShadiao.skydiao.eventbuslistener.WaypointListener", remap = false)
abstract class SkyDiaoWaypointMixin {
    // The same render callback expires temporary waypoints and advances ordered routes.
    @ModifyExpressionValue(
        method = "onLastRender(Lnet/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderContext;)V",
        at = @At(value = "FIELD", target = "Lpers/XiaoShadiao/skydiao/eventbuslistener/WaypointListener$Waypoint;enabled:Z")
    )
    private boolean v5$showWaypoint(boolean enabled) {
        return enabled && !Client.shouldPauseModOverlays("skydiao");
    }
}

package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Pseudo
@Mixin(targets = {
    "pers.XiaoShadiao.skydiao.eventbuslistener.SlayerBossESPListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.WolfSlayerSolverListener"
}, remap = false)
abstract class SkyDiaoSlayerScansMixin {
    // Both callbacks also expire tracked entities, even when there are no new targets.
    @ModifyExpressionValue(
        method = {
            "onLastRender(Lnet/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderContext;)V",
            "onTick(Lnet/minecraft/client/Minecraft;)V"
        },
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;")
    )
    private Iterable<?> v5$slayerTargets(Iterable<?> entities) {
        return Client.shouldPauseModOverlays("skydiao") ? List.of() : entities;
    }
}

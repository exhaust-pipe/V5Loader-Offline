package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Pseudo
@Mixin(targets = "com.fix3dll.skyblockaddons.features.healingcircle.HealingCircleManager", remap = false)
abstract class SkyblockAddonsHealingCircleMixin {
    @Shadow @Final private static Set<?> healingCircles;

    @Inject(method = {
        "addHealingCircleParticle(Lcom/fix3dll/skyblockaddons/features/healingcircle/HealingCircleParticle;)V",
        "renderHealingCircleOverlays(Lnet/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderContext;)V"
    }, at = @At("HEAD"), cancellable = true)
    private static void v5$pauseHealingCircles(CallbackInfo ci) {
        if (!Client.shouldPauseModOverlays("skyblockaddons")) return;
        // Circles normally expire in the render callback, so discard stale particle samples on pause.
        if (!healingCircles.isEmpty()) healingCircles.clear();
        ci.cancel();
    }
}

package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.fix3dll.skyblockaddons.features.fishing.FishParticleManager", remap = false)
abstract class SkyblockAddonsFishingMixin {
    // Let SBA clear the previous trail when the hook disappears or is cast again.
    @Inject(
        method = "onFishWakeSpawn(Lnet/minecraft/world/entity/projectile/FishingHook;Lnet/minecraft/client/particle/WakeParticle;)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/particle/WakeParticle;x:D", ordinal = 0),
        cancellable = true
    )
    private static void v5$pauseTrailAnalysis(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyblockaddons")) ci.cancel();
    }
}

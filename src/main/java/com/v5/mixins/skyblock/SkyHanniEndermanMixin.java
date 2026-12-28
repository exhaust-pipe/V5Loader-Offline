package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "at.hannibal2.skyhanni.features.slayer.enderman.EndermanSlayerFeatures", remap = false)
abstract class SkyHanniEndermanMixin {
    // Keep carrier cleanup. With beacon highlighting off, the first draw is drawSittingBeacon.
    @Inject(
        method = "onRenderWorld(Lat/hannibal2/skyhanni/events/minecraft/SkyHanniRenderWorldEvent;)V",
        at = {
            @At(value = "INVOKE", target = "Ljava/util/List;removeIf(Ljava/util/function/Predicate;)Z", shift = At.Shift.AFTER),
            @At(value = "INVOKE", target = "Lat/hannibal2/skyhanni/features/slayer/enderman/EndermanSlayerFeatures;drawSittingBeacon(Lat/hannibal2/skyhanni/events/minecraft/SkyHanniRenderWorldEvent;)V")
        },
        cancellable = true
    )
    private void v5$pauseEndermanMarkers(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyhanni")) ci.cancel();
    }
}

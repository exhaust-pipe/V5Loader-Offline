package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "de.hysky.skyblocker.skyblock.dwarven.PickobulusHelper",
    "de.hysky.skyblocker.skyblock.dwarven.CommissionLabels",
    "de.hysky.skyblocker.skyblock.crimson.kuudra.KuudraWaypoints"
}, remap = false)
abstract class SkyblockerVisualScansMixin {
    // Pickobulus also feeds a manually opened Tab widget. Each scan rebuilds its preview from live data.
    @Inject(method = {"update()V", "tick()V"}, at = @At("HEAD"), cancellable = true)
    private static void v5$pauseVisualScans(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyblocker") && !Client.isInTab()) ci.cancel();
    }

    @Inject(method = "extractRendering(Lde/hysky/skyblocker/utils/render/primitive/PrimitiveCollector;)V", at = @At("HEAD"), cancellable = true)
    private static void v5$pausePreviews(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyblocker")) ci.cancel();
    }
}

package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.owdding.skyocean.features.misc.RatHitboxes", remap = false)
abstract class SkyOceanRatScanMixin {
    // The tick must still clear references to entities from the previous scan.
    @ModifyExpressionValue(
        method = "tick()V",
        at = @At(value = "INVOKE", target = "Lme/owdding/skyocean/config/features/misc/MiscConfig;getRatHitbox()Z")
    )
    private boolean v5$pauseRatScan(boolean enabled) {
        return enabled && !Client.shouldPauseModOverlays("skyocean");
    }
}

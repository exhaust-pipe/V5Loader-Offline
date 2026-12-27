package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "at.hannibal2.skyhanni.features.mining.DarkMonolithFeatures", remap = false)
abstract class SkyHanniMonolithMixin {
    // Only the title alert still needs the block scan. Loot tracking runs independently in onChat.
    @ModifyExpressionValue(
        method = "anyEnabled()Z",
        at = {
            @At(value = "INVOKE", target = "Lat/hannibal2/skyhanni/config/features/mining/dwarves/DarkMonolithConfig$BeaconConfig;getEnabled()Z"),
            @At(value = "INVOKE", target = "Lat/hannibal2/skyhanni/config/features/mining/dwarves/DarkMonolithConfig;getTracker()Z"),
            @At(value = "INVOKE", target = "Lat/hannibal2/skyhanni/config/features/mining/dwarves/DarkMonolithConfig$HighlightConfig;getEnabled()Z")
        }
    )
    private boolean v5$pauseMonolithScan(boolean enabled) {
        return enabled && !Client.shouldPauseModOverlays("skyhanni");
    }
}

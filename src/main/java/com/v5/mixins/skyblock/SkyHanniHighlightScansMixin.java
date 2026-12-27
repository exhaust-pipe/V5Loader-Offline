package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {
    "at.hannibal2.skyhanni.features.mining.PrecisionMiningHighlight",
    "at.hannibal2.skyhanni.features.nether.SulphurSkitterBox",
    "at.hannibal2.skyhanni.features.slayer.spider.SpiderEggSacHighlighter"
}, remap = false)
abstract class SkyHanniHighlightScansMixin {
    // The disabled path also clears spider egg highlights. Precision mining still expires old particles.
    @ModifyReturnValue(method = "isEnabled()Z", at = @At("RETURN"))
    private boolean v5$pauseHighlightScan(boolean enabled) {
        return enabled && !Client.shouldPauseModOverlays("skyhanni");
    }
}

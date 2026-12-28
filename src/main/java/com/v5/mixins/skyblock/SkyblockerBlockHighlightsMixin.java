package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "de.hysky.skyblocker.skyblock.foraging.AbstractBlockHighlighter", remap = false)
abstract class SkyblockerBlockHighlightsMixin {
    // Keep chunk and block events live so highlights reappear without reloading chunks.
    @Inject(method = "extractRendering(Lde/hysky/skyblocker/utils/render/primitive/PrimitiveCollector;)V", at = @At("HEAD"), cancellable = true)
    private void v5$pauseBlockHighlights(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyblocker")) ci.cancel();
    }
}

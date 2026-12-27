package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "me.owdding.skyocean.features.garden.cropfever.CoinRainOverlay",
    "me.owdding.skyocean.features.inventory.sackhud.SackHudOverlay"
}, remap = false)
abstract class SkyOceanHudMixin {
    @Inject(method = "extract(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V", at = @At("HEAD"), cancellable = true)
    private void v5$pauseHud(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyocean") && Client.getMinecraft().gui.screen() == null) ci.cancel();
    }
}

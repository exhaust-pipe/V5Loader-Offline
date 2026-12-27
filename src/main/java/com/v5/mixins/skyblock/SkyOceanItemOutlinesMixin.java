package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "me.owdding.skyocean.features.item.RarityOutlines", remap = false)
abstract class SkyOceanItemOutlinesMixin {
    // Missing rarity data selects SkyOcean's normal item pipeline without touching the item.
    @Inject(
        method = "attachData(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;)V",
        at = @At("HEAD"), cancellable = true
    )
    private static void v5$pauseItemOutlines(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyocean") && Client.getMinecraft().gui.screen() == null) ci.cancel();
    }
}

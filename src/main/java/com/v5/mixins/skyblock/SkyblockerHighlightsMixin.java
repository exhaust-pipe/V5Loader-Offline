package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
    "de.hysky.skyblocker.skyblock.entity.MobGlow",
    "de.hysky.skyblocker.skyblock.entity.MobBoundingBoxes"
}, remap = false)
abstract class SkyblockerHighlightsMixin {
    @Inject(method = {
        "hasOrComputeMobGlow(Lnet/minecraft/world/entity/Entity;)Z",
        "shouldDrawMobBoundingBox(Lnet/minecraft/world/entity/Entity;)Z"
    }, at = @At("HEAD"), cancellable = true)
    private static void v5$pauseHighlights(CallbackInfoReturnable<Boolean> cir) {
        if (Client.shouldPauseModOverlays("skyblocker")) cir.setReturnValue(false);
    }
}

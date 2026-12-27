package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "at.hannibal2.skyhanni.mixins.hooks.RenderLivingEntityHelper", remap = false)
abstract class SkyHanniGlowMixin {
    // Only skip SkyHanni's color lookup. Spawn and despawn handlers keep the glow map current.
    @ModifyExpressionValue(
        method = "getEntityGlowColor(Lnet/minecraft/world/entity/Entity;)Ljava/lang/Integer;",
        at = @At(value = "INVOKE", target = "Lat/hannibal2/skyhanni/data/GlobalRender;getRenderDisabled()Z")
    )
    private boolean v5$pauseGlow(boolean disabled) {
        return disabled || Client.shouldPauseModOverlays("skyhanni");
    }
}

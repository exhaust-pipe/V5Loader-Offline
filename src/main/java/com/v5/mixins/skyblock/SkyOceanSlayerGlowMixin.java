package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.owdding.skyocean.helpers.EntityHelper", remap = false)
abstract class SkyOceanSlayerGlowMixin {
    // RenderChest treats zero as no glow. Keep SkyOcean's colors current for bosses still alive on resume.
    @ModifyReturnValue(
        method = "_init_$lambda$0(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)I",
        at = @At("RETURN")
    )
    private static int v5$pauseSlayerGlow(int color) {
        return color != 0 && Client.shouldPauseModOverlays("skyocean") ? 0 : color;
    }
}

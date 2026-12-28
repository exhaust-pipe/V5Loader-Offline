package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.fix3dll.skyblockaddons.features.EndstoneProtectorManager", remap = false)
abstract class SkyblockAddonsProtectorMixin {
    // The disabled path clears the HUD flag before queuing a skull search or walking all entities.
    @ModifyExpressionValue(
        method = "checkGolemStatus()V",
        at = @At(value = "INVOKE", target = "Lcom/fix3dll/skyblockaddons/core/feature/Feature;isDisabled()Z")
    )
    private static boolean v5$pauseProtectorScan(boolean disabled) {
        return disabled || Client.shouldPauseModOverlays("skyblockaddons");
    }
}

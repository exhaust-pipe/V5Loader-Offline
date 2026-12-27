package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "at.hannibal2.skyhanni.events.RenderEntityOutlineEvent", remap = false)
abstract class SkyHanniOutlineMixin {
    // Let SkyHanni install a fresh event each frame so no previous frame's entities are retained.
    @Inject(method = "queueEntitiesToOutline(Lkotlin/jvm/functions/Function1;)V", at = @At("HEAD"), cancellable = true)
    private void v5$pauseOutlineScan(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyhanni")) ci.cancel();
    }
}

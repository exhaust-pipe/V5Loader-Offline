package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "pers.XiaoShadiao.skydiao.eventbuslistener.foraging.TorrhusCanyonHelperListener", remap = false)
abstract class SkyDiaoCanyonMixin {
    // The outer loops immediately retry, so both workers must still sleep between scans.
    @Inject(
        method = {"scanHoney0()V", "scanTiki0()V"},
        at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V", shift = At.Shift.AFTER),
        cancellable = true
    )
    private void v5$pauseBlockScan(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skydiao")) ci.cancel();
    }
}

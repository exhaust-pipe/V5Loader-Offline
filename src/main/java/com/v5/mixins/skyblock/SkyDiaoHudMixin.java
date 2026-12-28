package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "pers.XiaoShadiao.skydiao.hud.CrystalHollowMapHUD",
    "pers.XiaoShadiao.skydiao.hud.DungeonMapHUD",
    "pers.XiaoShadiao.skydiao.hud.DungeonHUD",
    "pers.XiaoShadiao.skydiao.hud.MiningTabHUD",
    "pers.XiaoShadiao.skydiao.hud.PickaxeAbilityHUD",
    "pers.XiaoShadiao.skydiao.hud.DeployableHUD",
    "pers.XiaoShadiao.skydiao.hud.QuiverHUD"
}, remap = false)
abstract class SkyDiaoHudMixin {
    @Inject(
        method = "render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;Z)V",
        at = @At("HEAD"), cancellable = true
    )
    private void v5$pauseHud(GuiGraphicsExtractor graphics, DeltaTracker delta, boolean force, CallbackInfo ci) {
        if (!force && Client.shouldPauseModOverlays("skydiao")) ci.cancel();
    }
}

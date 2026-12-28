package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "pers.XiaoShadiao.skydiao.eventbuslistener.BlazeSlayerFirePillarRender",
    "pers.XiaoShadiao.skydiao.eventbuslistener.BlockOverlayListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.CustomSettingEntityESPListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.EndIslandDragonESPListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.EtherwarpPreviewerListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.GalateaShulkerESPListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.GardenPestESPListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.HubRatESPListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.SlayerTogetherListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.WolfSlayerSolverListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.diana.MythologicalMobESPListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.dungeon.DungeonSecretWaypointListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.dungeon.F7InactiveTerminalRenderListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.fishing.FishingBigMobRenderListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.fishing.FishingHotSpotListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.foraging.FloorDroppingRenderListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.foraging.TorrhusCanyonHelperListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.foraging.iPhoneBrowserHelperListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.macro.slayer.vs.AutoBloodfiendListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.mining.CrystalHollowHelperListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.mining.CrystalHollowMetalDetectorListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.mining.MineshaftHelperListener",
    "pers.XiaoShadiao.skydiao.eventbuslistener.mining.MiningCommissionEntityESPListener"
}, remap = false)
abstract class SkyDiaoMarkersMixin {
    @Inject(method = {
        "onLastRender(Lnet/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderContext;)V",
        "onRenderWorld(Lnet/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderContext;)V",
        "renderEntity(Lnet/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderContext;)V",
        "refreshActiveCommissions(Lnet/minecraft/client/Minecraft;)V"
    }, at = @At("HEAD"), cancellable = true)
    private void v5$pauseMarkers(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skydiao")) ci.cancel();
    }
}

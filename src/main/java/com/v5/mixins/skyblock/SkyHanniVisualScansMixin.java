package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "at.hannibal2.skyhanni.features.cosmetics.ArrowTrail",
    "at.hannibal2.skyhanni.features.event.jerry.frozentreasure.FrozenTreasureHighlighter",
    "at.hannibal2.skyhanni.features.fishing.SeaCreatureLootshareSphere",
    "at.hannibal2.skyhanni.features.fishing.ShowFishingItemName",
    "at.hannibal2.skyhanni.features.garden.visitor.HighlightVisitorsOutsideOfGarden",
    "at.hannibal2.skyhanni.features.mining.HighlightMiningCommissionMobs",
    "at.hannibal2.skyhanni.features.nether.AtomHitBox",
    "at.hannibal2.skyhanni.features.slayer.SlayerItemsOnGround",
    "at.hannibal2.skyhanni.features.summonings.SummoningSoulsName"
}, remap = false)
abstract class SkyHanniVisualScansMixin {
    // Keep the scans and their renderers together. AtomHitBox prunes its data during rendering.
    @Inject(method = {
        "onTick()V",
        "onSecondPassed()V",
        "onSecondPassed(Lat/hannibal2/skyhanni/events/SecondPassedEvent;)V",
        "onRenderWorld(Lat/hannibal2/skyhanni/events/minecraft/SkyHanniRenderWorldEvent;)V"
    }, at = @At("HEAD"), cancellable = true)
    private void v5$pauseVisualScans(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyhanni")) ci.cancel();
    }
}

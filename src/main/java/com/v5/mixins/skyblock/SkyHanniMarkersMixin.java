package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "at.hannibal2.skyhanni.data.mob.LineToMobHandler",
    "at.hannibal2.skyhanni.features.combat.FlareDisplay",
    "at.hannibal2.skyhanni.features.combat.cocoon.CocoonOverlay",
    "at.hannibal2.skyhanni.features.combat.mobs.AreaMiniBossFeatures",
    "at.hannibal2.skyhanni.features.combat.mobs.MobHighlight",
    "at.hannibal2.skyhanni.features.cosmetics.CosmeticFollowingLine",
    "at.hannibal2.skyhanni.features.garden.farming.GardenStartLocation",
    "at.hannibal2.skyhanni.features.garden.farming.lane.FarmingLaneFeatures",
    "at.hannibal2.skyhanni.features.garden.greenhouse.PhantomleafSolver",
    "at.hannibal2.skyhanni.features.garden.pests.PestFinder",
    "at.hannibal2.skyhanni.features.garden.pests.SprayFeatures",
    "at.hannibal2.skyhanni.features.garden.plot.GardenPlotBorders",
    "at.hannibal2.skyhanni.features.mining.DarkMonolithFeatures",
    "at.hannibal2.skyhanni.features.mining.PrecisionMiningHighlight",
    "at.hannibal2.skyhanni.features.mining.TunnelsMaps",
    "at.hannibal2.skyhanni.features.mining.crystalhollows.CrystalHollowsWalls",
    "at.hannibal2.skyhanni.features.mining.crystalhollows.CrystalHollowsNamesInCore",
    "at.hannibal2.skyhanni.features.mining.crystalhollows.MetalDetectorSolver",
    "at.hannibal2.skyhanni.features.mining.crystalhollows.NucleusBarriersBox",
    "at.hannibal2.skyhanni.features.mining.glacitemineshaft.MineshaftWaypointManager",
    "at.hannibal2.skyhanni.features.mining.powdertracker.PowderChestTimer",
    "at.hannibal2.skyhanni.features.slayer.SlayerMiniBossFeatures",
    "at.hannibal2.skyhanni.features.slayer.VampireSlayerFeatures",
    "at.hannibal2.skyhanni.features.slayer.WolfSlayerFeatures",
    "at.hannibal2.skyhanni.features.slayer.enderman.LineToVoidgloomSeraph",
    "at.hannibal2.skyhanni.features.slayer.spider.LineToSpiderSlayer",
    "at.hannibal2.skyhanni.utils.blockhighlight.SkyHanniBlockHighlighter$Companion"
}, remap = false)
abstract class SkyHanniMarkersMixin {
    @Inject(method = "onRenderWorld(Lat/hannibal2/skyhanni/events/minecraft/SkyHanniRenderWorldEvent;)V", at = @At("HEAD"), cancellable = true)
    private void v5$pauseMarkers(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyhanni")) ci.cancel();
    }
}

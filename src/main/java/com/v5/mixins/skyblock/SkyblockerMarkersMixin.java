package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "de.hysky.skyblocker.skyblock.waypoint.Waypoints",
    "de.hysky.skyblocker.skyblock.waypoint.FairySouls",
    "de.hysky.skyblocker.skyblock.waypoint.Relics",
    "de.hysky.skyblocker.skyblock.teleport.TeleportOverlay",
    "de.hysky.skyblocker.skyblock.GyroOverlay",
    "de.hysky.skyblocker.skyblock.foraging.SweepOverlay",
    "de.hysky.skyblocker.skyblock.foraging.galatea.TerracottaPuzzle",
    "de.hysky.skyblocker.skyblock.foraging.torrhus.DesertTemplePuzzle",
    "de.hysky.skyblocker.skyblock.dwarven.CrystalsLocationsManager",
    "de.hysky.skyblocker.skyblock.dwarven.NucleusWaypoints",
    "de.hysky.skyblocker.skyblock.dwarven.MetalDetector",
    "de.hysky.skyblocker.skyblock.dwarven.CorpseFinder",
    "de.hysky.skyblocker.skyblock.end.TheEnd",
    "de.hysky.skyblocker.skyblock.slayers.boss.voidgloom.BeaconHighlighter",
    "de.hysky.skyblocker.skyblock.rift.EffigyWaypoints",
    "de.hysky.skyblocker.skyblock.rift.EnigmaSouls",
    "de.hysky.skyblocker.skyblock.rift.MirrorverseWaypoints"
}, remap = false)
abstract class SkyblockerMarkersMixin {
    // Other extraction callbacks, including MobBoundingBoxes, have to drain their queues each frame.
    @Inject(method = "extractRendering(Lde/hysky/skyblocker/utils/render/primitive/PrimitiveCollector;)V", at = @At("HEAD"), cancellable = true)
    private static void v5$pauseMarkers(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyblocker")) ci.cancel();
    }
}

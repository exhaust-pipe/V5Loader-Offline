package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "me.owdding.skyocean.features.fishing.HotspotFeatures",
    "me.owdding.skyocean.features.fishing.WormholeFeatures",
    "me.owdding.skyocean.features.fishing.BobberTime",
    "me.owdding.skyocean.features.mining.hollows.AreaWalls",
    "me.owdding.skyocean.features.mining.mineshaft.CorpseWaypoint",
    "me.owdding.skyocean.features.mining.PuzzlerSolver",
    "me.owdding.skyocean.features.misc.RatHitboxes"
}, remap = false)
abstract class SkyOceanMarkersMixin {
    @Inject(method = {
        "onRenderWorldEvent(Ltech/thatgravyboat/skyblockapi/api/events/render/RenderWorldEvent$CollectSubmits;)V",
        "onRender(Ltech/thatgravyboat/skyblockapi/api/events/render/RenderWorldEvent$CollectSubmits;)V",
        "onRenderWorld(Ltech/thatgravyboat/skyblockapi/api/events/render/RenderWorldEvent$CollectSubmits;)V",
        "entityRenderEvent(Ltech/thatgravyboat/skyblockapi/api/events/render/RenderWorldEvent$CollectSubmits;)V"
    }, at = @At("HEAD"), cancellable = true)
    private void v5$pauseMarkers(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyocean")) ci.cancel();
    }
}

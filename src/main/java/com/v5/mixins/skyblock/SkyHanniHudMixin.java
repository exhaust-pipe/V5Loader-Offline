package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
    "at.hannibal2.skyhanni.features.gui.TabWidgetDisplay$Companion",
    "at.hannibal2.skyhanni.features.garden.farming.CropMoneyDisplay",
    "at.hannibal2.skyhanni.features.garden.farming.CropSpeedMeter",
    "at.hannibal2.skyhanni.features.garden.pests.PestSpawnTimer",
    "at.hannibal2.skyhanni.features.garden.pests.MantidKillDisplay",
    "at.hannibal2.skyhanni.features.mining.HotxFeatures",
    "at.hannibal2.skyhanni.features.mining.eventtracker.MiningEventDisplay",
    "at.hannibal2.skyhanni.features.mining.powdertracker.PowderChestTimer",
    "at.hannibal2.skyhanni.features.combat.DeployableDisplay",
    "at.hannibal2.skyhanni.features.combat.FerocityDisplay",
    "at.hannibal2.skyhanni.features.combat.ArmorStackDisplay",
    "at.hannibal2.skyhanni.features.inventory.ItemPickupLog",
    "at.hannibal2.skyhanni.features.foraging.TreeProgressDisplay",
    "at.hannibal2.skyhanni.features.fishing.BarnFishingTimer",
    "at.hannibal2.skyhanni.features.fishing.FishingBaitDisplay",
    "at.hannibal2.skyhanni.features.misc.TimeFeatures"
}, remap = false)
abstract class SkyHanniHudMixin {
    // The global HUD event also drains notifications and handles Tab input.
    @Inject(method = {
        "onGuiRenderOverlay()V",
        "onGuiRenderOverlay(Lat/hannibal2/skyhanni/events/GuiRenderEvent$GuiOverlayRenderEvent;)V"
    }, at = @At("HEAD"), cancellable = true)
    private void v5$pauseHud(CallbackInfo ci) {
        if (Client.shouldPauseModOverlays("skyhanni") && Client.getMinecraft().gui.screen() == null) ci.cancel();
    }
}

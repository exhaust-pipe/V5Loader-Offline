package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.fix3dll.skyblockaddons.listeners.RenderListener", remap = false)
abstract class SkyblockAddonsHudMixin {
    @Inject(
        method = "drawFeature(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lcom/fix3dll/skyblockaddons/core/feature/Feature;FLcom/fix3dll/skyblockaddons/gui/buttons/feature/ButtonLocation;)V",
        at = @At("HEAD"), cancellable = true
    )
    private void v5$pauseHud(GuiGraphicsExtractor graphics, @Coerce Object feature, float scale, @Coerce Object editButton, CallbackInfo ci) {
        if (editButton != null || !Client.shouldPauseModOverlays("skyblockaddons") || !(feature instanceof Enum<?> entry)) return;
        switch (entry.name()) {
            case "DEPLOYABLE_STATUS_DISPLAY", "PET_DISPLAY", "ITEM_PICKUP_LOG", "SLAYER_ARMOR_PROGRESS", "DRAGON_STATS_TRACKER" -> ci.cancel();
            default -> {
                if (entry.name().endsWith("_SLAYER_TRACKER")) ci.cancel();
            }
        }
    }
}

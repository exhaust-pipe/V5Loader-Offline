package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "de.hysky.skyblocker.skyblock.tabhud.screenbuilder.WidgetManager", remap = false)
abstract class SkyblockerHudMixin {
    // Keep location and layer changes in sync even when the always-visible HUD is hidden.
    @Inject(
        method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZ)V",
        at = @At(value = "INVOKE", target = "Lde/hysky/skyblocker/skyblock/tabhud/screenbuilder/LayerBuilder;extractRenderStates(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZ)V"),
        cancellable = true
    )
    private static void v5$pauseWidgets(GuiGraphicsExtractor graphics, int width, int height, boolean hud, CallbackInfo ci) {
        if (hud && Client.shouldPauseModOverlays("skyblocker")) ci.cancel();
    }
}

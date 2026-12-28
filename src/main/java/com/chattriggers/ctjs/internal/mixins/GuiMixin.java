package com.chattriggers.ctjs.internal.mixins;

import com.chattriggers.ctjs.api.render.DrawContextHolder;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "NEW", target = "net/minecraft/client/gui/GuiGraphicsExtractor"))
    private GuiGraphicsExtractor beforeGui(GuiGraphicsExtractor context, DeltaTracker ticks, boolean hud, boolean screen) {
        DrawContextHolder.extractCallbacks(context, ticks.getGameTimeDeltaTicks(), true);
        return context;
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void afterGui(DeltaTracker ticks, boolean hud, boolean screen, CallbackInfo ci, @Local GuiGraphicsExtractor context) {
        DrawContextHolder.extractCallbacks(context, ticks.getGameTimeDeltaTicks(), false);
    }
}

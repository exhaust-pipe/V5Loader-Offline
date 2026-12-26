package com.chattriggers.ctjs.internal.mixins;

import com.chattriggers.ctjs.api.render.GuiBatches;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderState.class)
public abstract class GuiRenderStateMixin implements GuiBatches.Owner {
    @Unique
    private GuiBatches v5$batches;

    @Override
    public GuiBatches v5Batches() {
        if (v5$batches == null) v5$batches = new GuiBatches((GuiRenderState) (Object) this);
        return v5$batches;
    }

    // A script can interleave vanilla elements with V5 draws on the same extractor.
    @Inject(method = {
        "addGuiElement", "addItem", "addText", "addPicturesInPictureState",
        "addBlitToCurrentLayer", "addGlyphToCurrentLayer", "nextStratum", "blurBeforeThisStratum", "up"
    }, at = @At("HEAD"))
    private void v5$beforeVanillaDraw(CallbackInfo ci) {
        if (v5$batches != null) v5$batches.flush();
    }
}

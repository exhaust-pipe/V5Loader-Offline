package com.chattriggers.ctjs.internal.mixins;

import com.chattriggers.ctjs.api.client.Client;
import com.chattriggers.ctjs.internal.BoundKeyUpdater;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public class OptionsMixin implements BoundKeyUpdater {
    @Unique
    private Options.FieldAccess visitor;

    // Options.save() can run during a macro, so keep its backing values untouched.
    @ModifyReturnValue(method = "getEffectiveRenderDistance", at = @At("RETURN"))
    private int v5$limitMacroChunks(int original) {
        return Client.isMacroEnabled() && Client.getRenderLimiter() == Client.RenderLimiter.LIMIT_CHUNKS
            ? Math.min(original, 2) : original;
    }

    @ModifyReturnValue(method = "getFinalSoundSourceVolume", at = @At("RETURN"))
    private float v5$muteMacroAudio(float original) {
        return Client.isMacroEnabled() && Client.getMuteGame() ? 0.0F : original;
    }

    @ModifyReturnValue(method = "getCameraType", at = @At("RETURN"))
    private CameraType v5$forceMacroPerspective(CameraType original) {
        return Client.isMacroEnabled() && Client.isForcePerspective() ? CameraType.THIRD_PERSON_BACK : original;
    }

    @Inject(method = "processOptions", at = @At("HEAD"))
    private void captureVisitor(Options.FieldAccess visitor, CallbackInfo ci) {
        this.visitor = visitor;
    }

    @Override
    public void ctjs_updateBoundKey(KeyMapping keyBinding) {
        String string = keyBinding.saveString();
        String string2 = visitor.process("key_" + keyBinding.saveString(), string);
        if (!string.equals(string2)) {
            keyBinding.setKey(InputConstants.getKey(string2));
        }
    }
}

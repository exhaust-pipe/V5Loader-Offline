package com.chattriggers.ctjs.internal.mixins;

import com.chattriggers.ctjs.CTJS;
import com.chattriggers.ctjs.api.client.Client;
import com.chattriggers.ctjs.internal.BoundKeyUpdater;
import com.chattriggers.ctjs.internal.utils.InputCompat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.nbt.CompoundTag;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.LinkedHashMap;
import java.util.Map;

@Mixin(Options.class)
public class OptionsMixin implements BoundKeyUpdater {
    @Shadow @Final private static Logger LOGGER;
    @Shadow @Final public KeyMapping[] keyMappings;
    @Shadow public boolean startedCleanly;

    @Unique
    private final Map<String, String> ctjs$pendingKeys = new LinkedHashMap<>();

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

    @ModifyExpressionValue(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;dataFix(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag ctjs$readKeys(CompoundTag data) {
        ctjs$pendingKeys.clear();
        for (String name : data.keySet()) {
            if (name.startsWith("key_")) data.getString(name).ifPresent(value -> ctjs$pendingKeys.put(name, value));
        }
        return data;
    }

    // Screens can save options before script keys are registered, both at startup and during reload.
    @ModifyArg(method = "save", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;processOptions(Lnet/minecraft/client/Options$FieldAccess;)V"))
    private Options.FieldAccess ctjs$preservePendingKeys(Options.FieldAccess writer) {
        if ((!startedCleanly || !CTJS.isLoaded()) && !ctjs$pendingKeys.isEmpty()) {
            for (KeyMapping key : keyMappings) ctjs$pendingKeys.remove("key_" + key.getName());
            ctjs$pendingKeys.forEach(writer::process);
        }
        return writer;
    }

    @Override
    public void ctjs_updateBoundKey(KeyMapping keyBinding) {
        String saved = ctjs$pendingKeys.remove("key_" + keyBinding.getName());
        if (saved == null || saved.equals(keyBinding.saveString())) return;
        try {
            InputConstants.Key key = InputConstants.getKey(saved);
            // V5 passes the current code from keybinds.json. Only restore the native key type if it still matches.
            if (keyBinding.getCategory().id().getPath().startsWith("v5_") &&
                InputCompat.fromNativeKeyCode(key.getValue()) != InputCompat.fromNativeKeyCode(keyBinding.getDefaultKey().getValue())) return;
            keyBinding.setKey(key);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            LOGGER.warn("Ignoring invalid key {} for {}", saved, keyBinding.getName());
        }
    }
}

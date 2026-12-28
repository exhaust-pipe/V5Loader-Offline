package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.fix3dll.skyblockaddons.features.outline.EntityOutlineRenderer", remap = false)
abstract class SkyblockAddonsOutlinesMixin {
    // Let SBA clear its own outline caches on the first disabled tick.
    @ModifyReturnValue(method = "isRenderEntityOutlinesConditionsMet()Z", at = @At("RETURN"))
    private static boolean v5$pauseOutlines(boolean enabled) {
        return enabled && !Client.shouldPauseModOverlays("skyblockaddons");
    }
}

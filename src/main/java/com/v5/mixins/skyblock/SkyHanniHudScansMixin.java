package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "at.hannibal2.skyhanni.features.gui.LegionBobbinOverlay", remap = false)
abstract class SkyHanniHudScansMixin {
    // The overlay counts nearby players and fishing hooks every tick for its own display.
    @ModifyReturnValue(method = "isEnabled()Z", at = @At("RETURN"))
    private boolean v5$pauseHudScans(boolean enabled) {
        return enabled && (!Client.shouldPauseModOverlays("skyhanni") || Client.getMinecraft().gui.screen() != null);
    }
}

package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.EnumMap;
import java.util.Set;

@Pseudo
@Mixin(targets = "pers.XiaoShadiao.skydiao.eventbuslistener.mining.CrystalHollowHelperListener$StructureScanManager", remap = false)
abstract class SkyDiaoCrystalScansMixin {
    @Shadow @Final private EnumMap<?, ?> groups;

    @ModifyVariable(
        method = "update(Ljava/util/Set;Ljava/util/function/Function;)V",
        at = @At("HEAD"), argsOnly = true, index = 1
    )
    private Set<?> v5$pauseCrystalScans(Set<?> enabled) {
        if (Client.shouldPauseModOverlays("skydiao")) {
            // SkyDiao builds a fresh EnumSet each tick. Let it cancel workers while keeping completed
            // groups registered so that resuming won't announce the same discoveries again.
            enabled.removeIf(type -> !(groups.get(type) instanceof SkyDiaoScanGroupAccessor group && group.v5$isCompleted()));
        }
        return enabled;
    }
}

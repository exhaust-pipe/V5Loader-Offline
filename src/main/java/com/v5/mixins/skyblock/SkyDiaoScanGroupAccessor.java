package com.v5.mixins.skyblock;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "pers.XiaoShadiao.skydiao.eventbuslistener.mining.CrystalHollowHelperListener$StructureScanManager$ScanGroup", remap = false)
public interface SkyDiaoScanGroupAccessor {
    @Accessor("completed")
    boolean v5$isCompleted();
}

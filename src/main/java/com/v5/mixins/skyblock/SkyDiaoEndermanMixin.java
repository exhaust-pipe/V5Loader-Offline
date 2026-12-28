package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BeaconBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Iterator;

@Pseudo
@Mixin(targets = "pers.XiaoShadiao.skydiao.eventbuslistener.EndermanSlayerBeaconRender", remap = false)
abstract class SkyDiaoEndermanMixin {
    @Inject(
        method = "onLastRender(Lnet/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderContext;)V",
        at = @At(value = "INVOKE_ASSIGN", target = "Ljava/util/Set;iterator()Ljava/util/Iterator;"),
        cancellable = true
    )
    private void v5$pauseEndermanEsp(CallbackInfo ci, @Local Iterator<BlockPos> beacons) {
        if (!Client.shouldPauseModOverlays("skydiao")) return;
        // Packet updates keep adding beacons. Expire removed blocks without drawing or scanning for eyes.
        var level = Minecraft.getInstance().level;
        while (beacons.hasNext()) {
            if (!(level.getBlockState(beacons.next()).getBlock() instanceof BeaconBlock)) beacons.remove();
        }
        ci.cancel();
    }
}

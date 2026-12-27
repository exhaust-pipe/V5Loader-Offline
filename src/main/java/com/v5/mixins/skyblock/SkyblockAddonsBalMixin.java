package com.v5.mixins.skyblock;

import com.chattriggers.ctjs.api.client.Client;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Pseudo
@Mixin(targets = "com.fix3dll.skyblockaddons.listeners.PlayerListener", remap = false)
abstract class SkyblockAddonsBalMixin {
    @Unique private long v5$lastBalScan = Long.MIN_VALUE;

    // SBA checks the whole level for Bal on every living entity's tick. One pass keeps the alert working.
    @WrapOperation(
        method = "onEntityTick(Lnet/minecraft/world/entity/LivingEntity;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;")
    )
    private Iterable<Entity> v5$limitBalScans(ClientLevel level, Operation<Iterable<Entity>> original) {
        if (Client.shouldPauseModOverlays("skyblockaddons")) {
            long tick = level.getGameTime();
            if (v5$lastBalScan == tick) return List.of();
            v5$lastBalScan = tick;
        }
        return original.call(level);
    }
}

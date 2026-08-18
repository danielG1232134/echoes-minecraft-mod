package dev.echoes.mixin;

import dev.echoes.ChronoBeaconManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ChronoServerLevelMixin {
    @Inject(method="tickNonPassenger", at=@At("HEAD"), cancellable=true)
    private void echoes$slowEntity(Entity entity, CallbackInfo ci) {
        if (ChronoBeaconManager.shouldSkipEntityTick(entity)) ci.cancel();
    }

    @Inject(method="tickNonPassenger", at=@At("TAIL"))
    private void echoes$accelerateEntity(Entity entity, CallbackInfo ci) {
        int multiplier = ChronoBeaconManager.getEntityTimeMultiplier(entity);
        for (int i = 1; i < multiplier && !entity.isRemoved(); i++) {
            entity.tick();
        }
    }

    @Inject(method="tickBlock", at=@At("HEAD"), cancellable=true)
    private void echoes$slowBlock(BlockPos pos, Block block, CallbackInfo ci) {
        if (ChronoBeaconManager.shouldSkipBlockTick((ServerLevel)(Object)this, pos)) ci.cancel();
    }

    @Inject(method="tickFluid", at=@At("HEAD"), cancellable=true)
    private void echoes$slowFluid(BlockPos pos, Fluid fluid, CallbackInfo ci) {
        if (ChronoBeaconManager.shouldSkipBlockTick((ServerLevel)(Object)this, pos)) ci.cancel();
    }
}

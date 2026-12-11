package com.mobspawncontroller.mixin.source;

import com.mobspawncontroller.natural.SpawnInterception;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.level.block.DriedGhastBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(DriedGhastBlock.class)
public abstract class DriedGhastBlockMixin {

    @Redirect(method = "spawnGhastling", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/server/level/ServerLevel;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean mobspawncontroller$deferBlockRemoval(ServerLevel level, BlockPos pos, boolean moving) {
        return false;
    }

    @Inject(method = "spawnGhastling", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
            locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
    private void mobspawncontroller$checkHatch(ServerLevel level, BlockPos pos, BlockState state, CallbackInfo callback,
                                               HappyGhast ghastling) {
        if (SpawnInterception.checkTaggedSpawn(ghastling, level, EntitySpawnReason.BREEDING)) {
            level.removeBlock(pos, false);
        } else {
            level.scheduleTick(pos, state.getBlock(), DriedGhastBlock.HYDRATION_TICK_DELAY);
            callback.cancel();
        }
    }
}

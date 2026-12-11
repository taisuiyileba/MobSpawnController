package com.mobspawncontroller.mixin.source;

import com.mobspawncontroller.natural.SpawnInterception;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.pattern.BlockPattern.BlockPatternMatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(CarvedPumpkinBlock.class)
public abstract class CarvedPumpkinBlockMixin {

    @Inject(method = "trySpawnGolem", slice = @Slice(from = @At(value = "FIELD", target =
            "Lnet/minecraft/world/entity/EntityType;COPPER_GOLEM:Lnet/minecraft/world/entity/EntityType;")),
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CarvedPumpkinBlock;spawnGolemInWorld("
                    + "Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/world/level/block/state/pattern/BlockPattern$BlockPatternMatch;"
                    + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/BlockPos;)V"),
            locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
    private void mobspawncontroller$checkCopperGolem(Level level, BlockPos topPos, CallbackInfo callback,
                                                     BlockPatternMatch snowMatch, BlockPatternMatch ironMatch,
                                                     BlockPatternMatch copperMatch, CopperGolem golem) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        BlockPos spawnPos = copperMatch.getBlock(0, 0, 0).getPos();
        golem.setPos(spawnPos.getX() + 0.5, spawnPos.getY() + 0.05, spawnPos.getZ() + 0.5);
        if (!SpawnInterception.checkTaggedSpawn(golem, serverLevel, EntitySpawnReason.TRIGGERED)) {
            callback.cancel();
        }
    }
}

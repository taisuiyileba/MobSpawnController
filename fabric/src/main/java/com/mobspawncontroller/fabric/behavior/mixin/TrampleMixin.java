package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(FarmBlock.class)
abstract class TrampleMixin {
    @com.llamalad7.mixinextras.injector.WrapWithCondition(method="fallOn", at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/FarmBlock;turnToDirt(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private boolean msc$keepFarmland(Entity e, BlockState state,Level level,BlockPos pos) {
        return !BehaviorStore.blocks(e,BehaviorRule.FARMLAND);
    }
}

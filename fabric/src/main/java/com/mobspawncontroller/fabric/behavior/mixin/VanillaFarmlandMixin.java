package com.mobspawncontroller.fabric.behavior.mixin;

import com.mobspawncontroller.behavior.BehaviorRule;
import com.mobspawncontroller.behavior.BehaviorStore;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FarmBlock.class)
abstract class VanillaFarmlandMixin {
    // Do not cancel fallOn: landing still needs to apply normal fall damage.
    @Redirect(method = "fallOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/FarmBlock;turnToDirt(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void mobspawncontroller$trample(Entity actor, BlockState state, Level level, BlockPos pos) {
        if (!BehaviorStore.blocks(actor, BehaviorRule.FARMLAND)) FarmBlock.turnToDirt(actor, state, level, pos);
    }
}
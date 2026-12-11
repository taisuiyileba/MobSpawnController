package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.gamerules.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(targets={"net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal","net.minecraft.world.entity.monster.EnderMan$EndermanLeaveBlockGoal"})
abstract class EndermanBlockGoalsMixin {
 @Shadow(remap=false) @Final private EnderMan enderman;
 @Inject(method="canUse",at=@At("HEAD"),cancellable=true)
 private void mobspawncontroller$before(CallbackInfoReturnable<Boolean> cir) {if(BehaviorStore.blocks(enderman,BehaviorRule.ENDERMAN_BLOCKS))cir.setReturnValue(false);}
}

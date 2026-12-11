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
@Mixin(LivingEntity.class)
abstract class DeathRewardsMixin {
 @WrapOperation(method="dropAllDeathLoot",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V"))
 private void mobspawncontroller$table(LivingEntity self,ServerLevel level,DamageSource source,boolean byPlayer,Operation<Void> op){if(!BehaviorStore.blocks(self,BehaviorRule.ITEM_DROPS))op.call(self,level,source,byPlayer);}
 @WrapOperation(method="dropAllDeathLoot",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;dropCustomDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V"))
 private void mobspawncontroller$loot(LivingEntity self,ServerLevel level,DamageSource source,boolean byPlayer,Operation<Void> op) {
  if(!BehaviorStore.blocks(self,BehaviorRule.ITEM_DROPS))op.call(self,level,source,byPlayer);
 }
 @WrapOperation(method="dropAllDeathLoot",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;dropEquipment(Lnet/minecraft/server/level/ServerLevel;)V"))
 private void mobspawncontroller$equipment(LivingEntity self,ServerLevel level,Operation<Void> op){if(!BehaviorStore.blocks(self,BehaviorRule.ITEM_DROPS))op.call(self,level);}
 @Inject(method="dropExperience",at=@At("HEAD"),cancellable=true)
 private void mobspawncontroller$xp(ServerLevel level,Entity killer,CallbackInfo ci){if(BehaviorStore.blocks((Entity)(Object)this,BehaviorRule.XP_DROPS))ci.cancel();}
}

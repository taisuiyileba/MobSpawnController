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
@Mixin(net.minecraft.world.entity.boss.enderdragon.EnderDragon.class)
abstract class DragonDamageMixin {
 @WrapOperation(method="checkWalls",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
 private Object mobspawncontroller$rule(GameRules rules, GameRule<?> key, Operation<Object> original) {
  if (key == GameRules.MOB_GRIEFING && BehaviorStore.blocks((Entity)(Object)this,BehaviorRule.TERRAIN_DAMAGE)) return false;
  return original.call(rules,key);
 }
 @WrapOperation(method="tickDeath",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"),require=2)
 private void mobspawncontroller$dragonExperience(ServerLevel level, net.minecraft.world.phys.Vec3 pos, int value, Operation<Void> op) {
  if (!BehaviorStore.blocks((Entity)(Object)this,BehaviorRule.XP_DROPS)) op.call(level,pos,value);
 }
}

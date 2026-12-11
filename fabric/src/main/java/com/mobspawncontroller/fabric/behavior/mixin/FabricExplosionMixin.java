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
@Mixin(ServerExplosion.class)
abstract class FabricExplosionMixin {
 @WrapOperation(method="explode",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/ServerExplosion;calculateExplodedPositions()Ljava/util/List;"))
 private java.util.List<BlockPos> mobspawncontroller$blocks(ServerExplosion explosion, Operation<java.util.List<BlockPos>> original) {
  return BehaviorStore.blocks(explosion.getIndirectSourceEntity(),BehaviorRule.TERRAIN_DAMAGE)?new java.util.ArrayList<>():original.call(explosion);
 }
}

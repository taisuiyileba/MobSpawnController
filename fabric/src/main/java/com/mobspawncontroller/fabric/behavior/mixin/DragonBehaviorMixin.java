package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import net.minecraft.world.level.GameRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
@Mixin(EnderDragon.class)
abstract class DragonBehaviorMixin {
    @Redirect(method="checkWalls",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean msc$wallRule(GameRules rules,GameRules.Key<GameRules.BooleanValue> key) {
        return !BehaviorStore.blocks((Entity)(Object)this,BehaviorRule.TERRAIN_DAMAGE) && rules.getBoolean(key);
    }
    @WrapWithCondition(method="tickDeath",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"),require=2)
    private boolean msc$deathExperience(ServerLevel level,Vec3 pos,int amount) {
        return !BehaviorStore.blocks((Entity)(Object)this,BehaviorRule.XP_DROPS);
    }
}

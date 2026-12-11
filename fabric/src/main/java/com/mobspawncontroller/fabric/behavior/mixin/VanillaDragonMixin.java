package com.mobspawncontroller.fabric.behavior.mixin;

import com.mobspawncontroller.behavior.BehaviorRule;
import com.mobspawncontroller.behavior.BehaviorStore;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnderDragon.class)
abstract class VanillaDragonMixin {
    @Redirect(method = "checkWalls", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean mobspawncontroller$dragonWalls(GameRules rules, GameRules.Key<GameRules.BooleanValue> key) {
        return rules.getBoolean(key) && (key != GameRules.RULE_MOBGRIEFING || !BehaviorStore.blocks((EnderDragon)(Object)this, BehaviorRule.TERRAIN_DAMAGE));
    }

    // The dragon distributes XP over multiple ticks rather than using LivingEntity.dropExperience().
    @Redirect(method = "tickDeath", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean mobspawncontroller$dragonXp(GameRules rules, GameRules.Key<GameRules.BooleanValue> key) {
        return rules.getBoolean(key) && (key != GameRules.RULE_DOMOBLOOT || !BehaviorStore.blocks((EnderDragon)(Object)this, BehaviorRule.XP_DROPS));
    }
}
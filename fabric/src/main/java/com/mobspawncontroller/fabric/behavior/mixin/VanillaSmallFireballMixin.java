package com.mobspawncontroller.fabric.behavior.mixin;

import com.mobspawncontroller.behavior.BehaviorRule;
import com.mobspawncontroller.behavior.BehaviorStore;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SmallFireball.class)
abstract class VanillaSmallFireballMixin {
    @Redirect(method = "onHitBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean mobspawncontroller$smallFireball(GameRules rules, GameRules.Key<GameRules.BooleanValue> key) {
        return rules.getBoolean(key) && (key != GameRules.RULE_MOBGRIEFING || !BehaviorStore.blocks(((SmallFireball)(Object)this).getOwner(), BehaviorRule.TERRAIN_DAMAGE));
    }
}
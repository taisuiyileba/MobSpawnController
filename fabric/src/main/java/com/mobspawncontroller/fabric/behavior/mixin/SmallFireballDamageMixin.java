package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
@Mixin(net.minecraft.world.entity.projectile.SmallFireball.class)
abstract class SmallFireballDamageMixin {
    @Redirect(method="onHitBlock",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean mobspawncontroller$terrain(GameRules rules, GameRules.Key<GameRules.BooleanValue> key) {
        return !BehaviorStore.blocks(((net.minecraft.world.entity.projectile.SmallFireball)(Object)this).getOwner(),BehaviorRule.TERRAIN_DAMAGE) && rules.getBoolean(key);
    }
}

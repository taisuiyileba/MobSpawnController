package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
@Mixin(SnowGolem.class)
abstract class SnowTrailMixin {
    @Redirect(method="aiStep",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean mobspawncontroller$snow(GameRules rules, GameRules.Key<GameRules.BooleanValue> key) {
        return !BehaviorStore.blocks((Entity)(Object)this,BehaviorRule.SNOW_GOLEM_TRAIL) && rules.getBoolean(key);
    }
}

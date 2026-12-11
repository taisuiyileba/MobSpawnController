package com.mobspawncontroller.fabric.behavior.mixin;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(NearestAttackableTargetGoal.class) public interface BehaviorTargetAccess {
    @Accessor("targetType") Class<?> mobspawncontroller$targetType();
}

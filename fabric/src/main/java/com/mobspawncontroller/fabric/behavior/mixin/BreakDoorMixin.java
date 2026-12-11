package com.mobspawncontroller.fabric.behavior.mixin;

import com.mobspawncontroller.behavior.BehaviorRule;
import com.mobspawncontroller.behavior.BehaviorStore;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BreakDoorGoal.class)
abstract class BreakDoorMixin extends DoorInteractGoal {
    protected BreakDoorMixin(Mob mob) { super(mob); }

    @Inject(method={"canUse","canContinueToUse"}, at=@At("HEAD"), cancellable=true)
    private void mobspawncontroller$doorGoal(CallbackInfoReturnable<Boolean> result) {
        if (BehaviorStore.blocks(mob, BehaviorRule.TERRAIN_DAMAGE)) result.setReturnValue(false);
    }

    @Inject(method="tick", at=@At("HEAD"), cancellable=true)
    private void mobspawncontroller$protectDoor(CallbackInfo action) {
        if (BehaviorStore.blocks(mob, BehaviorRule.TERRAIN_DAMAGE)) action.cancel();
    }
}

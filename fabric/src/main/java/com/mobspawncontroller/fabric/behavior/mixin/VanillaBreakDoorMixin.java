package com.mobspawncontroller.fabric.behavior.mixin;

import com.mobspawncontroller.behavior.BehaviorRule;
import com.mobspawncontroller.behavior.BehaviorStore;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BreakDoorGoal.class)
abstract class VanillaBreakDoorMixin extends DoorInteractGoal {
    protected VanillaBreakDoorMixin(Mob actor) { super(actor); }

    @Inject(method = {"canUse", "canContinueToUse"}, at = @At("HEAD"), cancellable = true)
    private void mobspawncontroller$breakDoor(CallbackInfoReturnable<Boolean> cir) {
        if (BehaviorStore.blocks(mob, BehaviorRule.TERRAIN_DAMAGE)) cir.setReturnValue(false);
    }
}
package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
@Mixin(BreakDoorGoal.class)
abstract class DoorBreakingMixin extends DoorInteractGoal {
    protected DoorBreakingMixin(Mob mob) {super(mob);}
    @Inject(method={"canUse","canContinueToUse"},at=@At("HEAD"),cancellable=true)
    private void msc$doorGoal(CallbackInfoReturnable<Boolean> result) {
        if (BehaviorStore.blocks(mob,BehaviorRule.TERRAIN_DAMAGE)) result.setReturnValue(false);
    }
    @Inject(method="tick",at=@At("HEAD"),cancellable=true)
    private void msc$doorTick(CallbackInfo info) {
        if (BehaviorStore.blocks(mob,BehaviorRule.TERRAIN_DAMAGE)) info.cancel();
    }
}

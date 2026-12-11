package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.monster.EnderMan;
@Mixin(targets="net.minecraft.world.entity.monster.EnderMan$EndermanLookForPlayerGoal")
abstract class EndermanPlayerGoalMixin {
    @Shadow @Final private EnderMan enderman;
    @Inject(method="canUse",at=@At("HEAD"),cancellable=true)
    private void mobspawncontroller$stare(CallbackInfoReturnable<Boolean> ci) {
        if(BehaviorStore.blocks(enderman,BehaviorRule.ATTACK_PLAYERS))ci.setReturnValue(false);
    }
}

package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
@Mixin(NearestAttackableTargetGoal.class)
abstract class NearestPlayerGoalMixin extends TargetGoal {
    @Shadow @Final protected Class<?> targetType;
    protected NearestPlayerGoalMixin(Mob mob,boolean mustSee) {super(mob,mustSee);}
    @Inject(method="canUse",at=@At("HEAD"),cancellable=true)
    private void mobspawncontroller$newPlayerTarget(CallbackInfoReturnable<Boolean> ci) {
        if(Player.class.isAssignableFrom(targetType) && BehaviorStore.blocks(mob,BehaviorRule.ATTACK_PLAYERS))ci.setReturnValue(false);
    }
}

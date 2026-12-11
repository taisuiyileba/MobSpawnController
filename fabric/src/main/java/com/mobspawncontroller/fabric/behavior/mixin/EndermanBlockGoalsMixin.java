package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.level.Level;

@Mixin(targets="net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal")
abstract class EndermanBlockGoalsMixin {
    @Shadow @Final private net.minecraft.world.entity.monster.EnderMan enderman;
    @Inject(method="canUse",at=@At("HEAD"),cancellable=true)
    private void msc$carry(CallbackInfoReturnable<Boolean> result) {
        if (BehaviorStore.blocks(enderman,BehaviorRule.ENDERMAN_BLOCKS)) result.setReturnValue(false);
    }
}

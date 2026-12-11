package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(Mob.class)
abstract class MobActionsMixin {
    // Gate only the automatic item scan. Do not alter the persisted CanPickUpLoot flag or equipment.
    @Redirect(method="aiStep",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Mob;canPickUpLoot()Z"))
    private boolean mobspawncontroller$pickup(Mob mob) {
        return mob.canPickUpLoot() && !BehaviorStore.blocks(mob,BehaviorRule.ITEM_PICKUP);
    }
    @Inject(method="isSunBurnTick",at=@At("HEAD"),cancellable=true)
    private void mobspawncontroller$sun(CallbackInfoReturnable<Boolean> ci) {
        if(BehaviorStore.blocks((Mob)(Object)this,BehaviorRule.SUN_BURN))ci.setReturnValue(false);
    }
}

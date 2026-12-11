package com.mobspawncontroller.neoforge.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.animal.chicken.Chicken;
@Mixin(Chicken.class)
abstract class ChickenEggMixin {
    // Only the egg timer's eligibility check, never a change to the actual jockey field.
    @Redirect(method="aiStep",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/animal/chicken/Chicken;isChickenJockey()Z"))
    private boolean mobspawncontroller$pauseLaying(Chicken hen) {
        return hen.isChickenJockey() || BehaviorStore.blocks(hen,BehaviorRule.CHICKEN_EGGS);
    }
}

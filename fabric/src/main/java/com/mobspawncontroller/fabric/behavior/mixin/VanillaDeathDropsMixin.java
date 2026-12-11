package com.mobspawncontroller.fabric.behavior.mixin;

import com.mobspawncontroller.behavior.BehaviorRule;
import com.mobspawncontroller.behavior.BehaviorStore;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class VanillaDeathDropsMixin {
    @Shadow protected abstract void dropExperience();

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void mobspawncontroller$deathItems(DamageSource source, CallbackInfo ci) {
        if (BehaviorStore.blocks((LivingEntity)(Object)this, BehaviorRule.ITEM_DROPS)) {
            // Vanilla calls XP after its item loot, special drops and equipment.
            dropExperience();
            ci.cancel();
        }
    }

    @Inject(method = "dropExperience", at = @At("HEAD"), cancellable = true)
    private void mobspawncontroller$deathXp(CallbackInfo ci) {
        if (BehaviorStore.blocks((LivingEntity)(Object)this, BehaviorRule.XP_DROPS)) ci.cancel();
    }
}
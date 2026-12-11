package com.mobspawncontroller.fabric.behavior.mixin;

import com.mobspawncontroller.behavior.BehaviorRule;
import com.mobspawncontroller.behavior.BehaviorStore;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
abstract class VanillaExplosionMixin {
    // entity damage and knockback already ran in explode(); clear only the terrain/fire list.
    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void mobspawncontroller$protectTerrain(boolean particles, CallbackInfo ci) {
        Explosion blast = (Explosion)(Object)this;
        if (BehaviorStore.blocks(blast.getIndirectSourceEntity(), BehaviorRule.TERRAIN_DAMAGE)) blast.clearToBlow();
    }
}
package com.mobspawncontroller.fabric.scale.mixin;

import com.mobspawncontroller.fabric.scale.FabricMobScale;
import com.mobspawncontroller.fabric.scale.ScaleRefresh;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import com.mobspawncontroller.fabric.scale.ScaledDimensions;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class ScaleLivingMixin implements ScaleRefresh {
    @Shadow protected abstract float getStandingEyeHeight(Pose pose, EntityDimensions dimensions);
    @Inject(method="getDimensions", at=@At("RETURN"), cancellable=true)
    private void mobspawncontroller$scaleDefault(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        LivingEntity self=(LivingEntity)(Object)this;
        if (!ScaledDimensions.customVanillaDimensions(self)) {
            var before=cir.getReturnValue();
            var after=ScaledDimensions.apply(self,pose,before);
            if (before!=after) cir.setReturnValue(after);
        }
    }
    @Inject(method="getEyeHeight(Lnet/minecraft/world/entity/Pose;Lnet/minecraft/world/entity/EntityDimensions;)F", at=@At("HEAD"), cancellable=true)
    private void mobspawncontroller$eyeFromBase(Pose pose, EntityDimensions dimensions, CallbackInfoReturnable<Float> cir) {
        if (pose!=Pose.SLEEPING && dimensions instanceof ScaledDimensions scaled) {
            // Sniffer#getStandingEyeHeight ignores its dimensions parameter and queries itself again.
            float raw = (Object)this instanceof net.minecraft.world.entity.animal.sniffer.Sniffer
                    ? scaled.original.height * 0.6F : getStandingEyeHeight(pose,scaled.original);
            cir.setReturnValue(raw*scaled.factor);
        }
    }
    @Unique private float mobspawncontroller$lastScale = 1.0F;
    @Override public void mobspawncontroller$refreshScale() {
        LivingEntity self = (LivingEntity)(Object)this;
        float scale = FabricMobScale.of(self);
        if (scale != mobspawncontroller$lastScale) {
            mobspawncontroller$lastScale = scale;
            self.refreshDimensions();
        }
    }
    @Inject(method = "tick", at = @At("HEAD"))
    private void mobspawncontroller$tickScale(CallbackInfo ci) { mobspawncontroller$refreshScale(); }
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void mobspawncontroller$loadScale(CompoundTag tag, CallbackInfo ci) { mobspawncontroller$refreshScale(); }
}

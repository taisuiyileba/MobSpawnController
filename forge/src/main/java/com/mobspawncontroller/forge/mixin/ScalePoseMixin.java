package com.mobspawncontroller.forge.mixin;

import com.mobspawncontroller.forge.scale.ForgeMobScale;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class ScalePoseMixin {
    // These queries bypass Forge's cached-size event in 1.20.1.
    @Redirect(method = "getBoundingBoxForPose", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getDimensions(Lnet/minecraft/world/entity/Pose;)Lnet/minecraft/world/entity/EntityDimensions;"))
    private EntityDimensions mobspawncontroller$poseDimensions(Entity entity, Pose pose) {
        EntityDimensions dims = entity.getDimensions(pose);
        return com.mobspawncontroller.forge.scale.ScaledDimensions.apply(entity,pose,dims);
    }
    @Inject(method = "getEyeHeight(Lnet/minecraft/world/entity/Pose;)F", at = @At("RETURN"), cancellable = true)
    private void mobspawncontroller$poseEye(Pose pose, CallbackInfoReturnable<Float> cir) {
        Entity self = (Entity)(Object)this;
        if (pose != Pose.SLEEPING && self instanceof LivingEntity) {
            float s = ForgeMobScale.of(self);
            if (s != 1) {
                var dims = self.getDimensions(pose);
                if (!dims.fixed && !(dims instanceof com.mobspawncontroller.forge.scale.ScaledDimensions))
                    cir.setReturnValue(cir.getReturnValueF() * s);
            }
        }
    }
}

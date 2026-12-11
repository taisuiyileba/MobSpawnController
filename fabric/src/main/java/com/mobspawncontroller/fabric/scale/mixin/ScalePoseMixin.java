package com.mobspawncontroller.fabric.scale.mixin;

import com.mobspawncontroller.fabric.scale.FabricMobScale;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class ScalePoseMixin {
    // Catch custom entity overrides bypassing the standard dimensions getters.
    @Redirect(method = {"getBoundingBoxForPose", "refreshDimensions"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getDimensions(Lnet/minecraft/world/entity/Pose;)Lnet/minecraft/world/entity/EntityDimensions;"))
    private EntityDimensions mobspawncontroller$poseDimensions(Entity entity, Pose pose) {
        EntityDimensions dims = entity.getDimensions(pose);
        return com.mobspawncontroller.fabric.scale.ScaledDimensions.apply(entity,pose,dims);
    }
    @Inject(method = "getEyeHeight(Lnet/minecraft/world/entity/Pose;)F", at = @At("RETURN"), cancellable = true)
    private void mobspawncontroller$poseEye(Pose pose, CallbackInfoReturnable<Float> cir) {
        Entity self = (Entity)(Object)this;
        if (pose != Pose.SLEEPING && self instanceof LivingEntity) {
            float s = FabricMobScale.of(self);
            if (s != 1) {
                var dims = self.getDimensions(pose);
                if (!dims.fixed && !(dims instanceof com.mobspawncontroller.fabric.scale.ScaledDimensions))
                    cir.setReturnValue(cir.getReturnValueF() * s);
            }
        }
    }
}

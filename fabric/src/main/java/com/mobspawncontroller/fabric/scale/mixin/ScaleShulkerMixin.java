package com.mobspawncontroller.fabric.scale.mixin;

import com.mobspawncontroller.fabric.scale.FabricMobScale;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Shulker.class)
abstract class ScaleShulkerMixin {
    @Unique
    private static AABB mobspawncontroller$scaleAroundBottomCenter(AABB box, float scale,
                                                                  double x, double y, double z) {
        if (scale == 1.0F) return box;
        return new AABB(
                x + (box.minX - x) * scale, y + (box.minY - y) * scale, z + (box.minZ - z) * scale,
                x + (box.maxX - x) * scale, y + (box.maxY - y) * scale, z + (box.maxZ - z) * scale);
    }

    @Inject(method = "makeBoundingBox", at = @At("RETURN"), cancellable = true)
    private void mobspawncontroller$lidBox(CallbackInfoReturnable<AABB> cir) {
        Shulker self = (Shulker)(Object)this;
        float scale = FabricMobScale.of(self);
        if (scale != 1.0F) {
            cir.setReturnValue(mobspawncontroller$scaleAroundBottomCenter(
                    cir.getReturnValue(), scale, self.getX(), self.getY(), self.getZ()));
        }
    }

    // The 1.20.1 progress boxes are relative to the block corner. Their callers still add the world offset.
    @Redirect(method = "canStayAt", at = @At(value="INVOKE", target="Lnet/minecraft/world/entity/monster/Shulker;getProgressAabb(Lnet/minecraft/core/Direction;F)Lnet/minecraft/world/phys/AABB;"))
    private AABB mobspawncontroller$attachmentBox(Direction direction, float peek) {
        AABB box = Shulker.getProgressAabb(direction, peek);
        return mobspawncontroller$scaleAroundBottomCenter(box, FabricMobScale.of((Shulker)(Object)this), 0.5, 0.0, 0.5);
    }

    @Redirect(method = "onPeekAmountChange", at = @At(value="INVOKE", target="Lnet/minecraft/world/entity/monster/Shulker;getProgressDeltaAabb(Lnet/minecraft/core/Direction;FF)Lnet/minecraft/world/phys/AABB;"))
    private AABB mobspawncontroller$pushingBox(Direction direction, float previous, float current) {
        AABB box = Shulker.getProgressDeltaAabb(direction, previous, current);
        return mobspawncontroller$scaleAroundBottomCenter(box, FabricMobScale.of((Shulker)(Object)this), 0.5, 0.0, 0.5);
    }

    @ModifyArg(method = "onPeekAmountChange", at = @At(value="INVOKE", target="Lnet/minecraft/world/entity/Entity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"), index=1)
    private Vec3 mobspawncontroller$pushDistance(Vec3 distance) {
        float s = FabricMobScale.of((Shulker)(Object)this);
        return s == 1 ? distance : distance.scale(s);
    }
}

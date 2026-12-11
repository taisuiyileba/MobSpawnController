package com.mobspawncontroller.fabric.behavior.mixin;
import com.mobspawncontroller.behavior.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(Entity.class)
abstract class MountMixin {
    @Inject(method="startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at=@At("HEAD"),cancellable=true)
    private void msc$mount(Entity vehicle,boolean force,CallbackInfoReturnable<Boolean> result) {
        if ((vehicle instanceof net.minecraft.world.entity.vehicle.Boat || vehicle instanceof net.minecraft.world.entity.vehicle.AbstractMinecart)
            && BehaviorStore.blocks((Entity)(Object)this,BehaviorRule.MOUNTING)) result.setReturnValue(false);
    }
}

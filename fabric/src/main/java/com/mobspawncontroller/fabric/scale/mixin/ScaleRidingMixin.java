package com.mobspawncontroller.fabric.scale.mixin;

import com.mobspawncontroller.fabric.scale.FabricMobScale;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Entity.class)
abstract class ScaleRidingMixin {
    // The old engine builds rider positions from offsets instead of attachment records.
    // Most default seat heights already use the scaled, cached dimensions: don't multiply those again.
    @ModifyArg(method="positionRider(Lnet/minecraft/world/entity/Entity;)V", at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V"), index=1)
    private Entity.MoveFunction mobspawncontroller$seat(Entity passenger, Entity.MoveFunction original) {
        Entity mount = (Entity)(Object)this;
        if (FabricMobScale.of(mount)==1 && FabricMobScale.of(passenger)==1) return original;
        return (rider,x,y,z) -> {
            float vehicleScale = FabricMobScale.of(mount);
            float riderScale = FabricMobScale.of(rider);
            if (vehicleScale == 1 && riderScale == 1) { original.accept(rider,x,y,z); return; }
            double riderOffset = rider.getMyRidingOffset();
            if (vehicleScale != 1) {
                if (mount instanceof AbstractHorse || mount instanceof Chicken || mount instanceof Camel) {
                    x = mount.getX() + (x-mount.getX())*vehicleScale;
                    z = mount.getZ() + (z-mount.getZ())*vehicleScale;
                }
                double extra = 0;
                if (mount instanceof Camel camel) {
                    var pose=camel.isCamelSitting() ? net.minecraft.world.entity.Pose.SITTING : net.minecraft.world.entity.Pose.STANDING;
                    extra = y - mount.getY() - riderOffset - camel.getDimensions(pose).height;
                } else if (mount instanceof Ravager || mount instanceof Sniffer)
                    extra = y - mount.getY() - riderOffset;
                else if (mount instanceof Hoglin || mount instanceof Zoglin || mount instanceof Strider)
                    extra = y - mount.getY() - riderOffset - mount.getBbHeight();
                else if (mount instanceof AbstractHorse) {
                    extra = y - mount.getY() - riderOffset - mount.getPassengersRidingOffset();
                    if (mount instanceof AbstractChestedHorse && !(mount instanceof net.minecraft.world.entity.animal.horse.Llama)) extra -= 0.25;
                    if (mount instanceof SkeletonHorse) extra -= 0.1875;
                }
                y += extra * (vehicleScale-1.0F);
            }
            if (riderScale != 1) {
                if (rider instanceof Shulker && (mount instanceof Boat || mount instanceof AbstractMinecart)) riderOffset = 0.1875;
                y += riderOffset*(riderScale-1.0F);
            }
            original.accept(rider,x,y,z);
        };
    }
}

package com.mobspawncontroller.fabric.scale.mixin;

import com.mobspawncontroller.fabric.scale.ScaledDimensions;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Player.class, Camel.class, Goat.class, Sniffer.class, Pufferfish.class, PolarBear.class,
        ArmorStand.class, Phantom.class, Slime.class, Warden.class})
abstract class ScaleVanillaDimensionsMixin {
    @Inject(method="getDimensions", at=@At("RETURN"), cancellable=true)
    private void mobspawncontroller$scaleVariant(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        var before=cir.getReturnValue();
        var after=ScaledDimensions.apply((Entity)(Object)this,pose,before);
        if (after!=before) cir.setReturnValue(after);
    }
}

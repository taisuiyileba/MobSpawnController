package com.mobspawncontroller.fabric.scale.mixin;

import com.mobspawncontroller.fabric.scale.FabricMobScale;
import java.util.Map;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AttributeSupplier.Builder.class)
abstract class ScaleSupplierMixin {
    @Shadow @Final private Map<Attribute, AttributeInstance> builder;

    // Also covers living entities whose mods construct a supplier without the vanilla baseline.
    @Inject(method = "build", at = @At("HEAD"))
    private void mobspawncontroller$defaultScale(CallbackInfoReturnable<AttributeSupplier> cir) {
        if (!builder.containsKey(FabricMobScale.SCALE))
            ((AttributeSupplier.Builder)(Object)this).add(FabricMobScale.SCALE);
    }
}

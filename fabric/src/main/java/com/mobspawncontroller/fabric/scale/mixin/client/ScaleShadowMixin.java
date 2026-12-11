package com.mobspawncontroller.fabric.scale.mixin.client;

import com.mobspawncontroller.fabric.scale.FabricMobScale;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityRenderDispatcher.class)
abstract class ScaleShadowMixin {
    @ModifyVariable(method = "renderShadow", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private static float mobspawncontroller$scaleRadius(float original, PoseStack pose, MultiBufferSource buffers, Entity entity, float opacity, float partialTick, LevelReader level, float radius) {
        return Math.min(32.0F, original * FabricMobScale.of(entity));
    }
}

package com.mobspawncontroller.mixin.source;

import com.mobspawncontroller.natural.SpawnInterception;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Mob.class)
public abstract class MobConversionMixin {

    @Redirect(method = "convertTo", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/world/entity/EntitySpawnReason;)Lnet/minecraft/world/entity/Entity;"))
    private Entity mobspawncontroller$tagConversion(EntityType<?> type, Level level, EntitySpawnReason reason) {
        Entity converted = type.create(level, reason);
        // NeoForge can defer joining until after its mob split event.
        return converted == null ? null : SpawnInterception.tagSpawnSource(converted, reason);
    }
}

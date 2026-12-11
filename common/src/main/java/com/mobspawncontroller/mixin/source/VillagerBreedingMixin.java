package com.mobspawncontroller.mixin.source;

import com.mobspawncontroller.natural.SpawnInterception;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.behavior.VillagerMakeLove;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(VillagerMakeLove.class)
public abstract class VillagerBreedingMixin {

    @Redirect(method = "breed", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/npc/villager/Villager;getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;"
                    + "Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/npc/villager/Villager;"))
    private Villager mobspawncontroller$checkOffspring(Villager parent, ServerLevel level, AgeableMob partner) {
        Villager child = parent.getBreedOffspring(level, partner);
        if (child == null) return null;

        child.setPos(parent.getX(), parent.getY(), parent.getZ());
        // A null offspring uses the vanilla failure path, including releasing the reserved bed.
        return SpawnInterception.checkTaggedSpawn(child, level, EntitySpawnReason.BREEDING) ? child : null;
    }
}

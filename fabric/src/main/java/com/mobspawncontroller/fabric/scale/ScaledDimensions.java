package com.mobspawncontroller.fabric.scale;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.Pufferfish;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;

/** Marks the final scale so nested dimension queries never multiply the attribute twice. */
public final class ScaledDimensions extends EntityDimensions {
    public final EntityDimensions original;
    public final float factor;
    private ScaledDimensions(EntityDimensions original, float factor) {
        super(original.width * factor, original.height * factor, false);
        this.original = original;
        this.factor = factor;
    }
    public static EntityDimensions apply(Entity self, Pose pose, EntityDimensions source) {
        if (source == null || source.fixed || source instanceof ScaledDimensions || pose == Pose.SLEEPING) return source;
        float s = FabricMobScale.of(self);
        return s == 1.0F ? source : new ScaledDimensions(source, s);
    }
    @Override public EntityDimensions scale(float x, float y) {
        return x == 1 && y == 1 ? this : new ScaledDimensions(original.scale(x,y), factor);
    }
    // Vanilla 1.20.1 subclasses overriding getDimensions: transform their result, not their input.
    public static boolean customVanillaDimensions(Entity entity) {
        return entity instanceof Player || entity instanceof Camel || entity instanceof Goat ||
                entity instanceof Sniffer || entity instanceof Pufferfish || entity instanceof PolarBear ||
                entity instanceof ArmorStand || entity instanceof Phantom || entity instanceof Slime ||
                entity instanceof Warden;
    }
}

package com.mobspawncontroller.natural;

import net.minecraft.world.entity.EntitySpawnReason;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Spawn reasons exposed by rules and their stable names in commands and saved configurations. */
public final class SpawnReasons {

    public static final List<EntitySpawnReason> CONFIGURABLE = Arrays.stream(EntitySpawnReason.values())
            .filter(reason -> reason != EntitySpawnReason.LOAD && reason != EntitySpawnReason.DIMENSION_TRAVEL)
            .toList();

    private SpawnReasons() {
    }

    public static String name(EntitySpawnReason reason) {
        return reason == EntitySpawnReason.SPAWN_ITEM_USE ? "spawn_egg" : reason.name().toLowerCase(Locale.ROOT);
    }

    public static EntitySpawnReason parse(String name) {
        for (EntitySpawnReason reason : CONFIGURABLE) {
            if (name(reason).equalsIgnoreCase(name) || reason.name().equalsIgnoreCase(name)) return reason;
        }
        return null;
    }
}

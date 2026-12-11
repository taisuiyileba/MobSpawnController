package com.mobspawncontroller.loadout;

import com.mobspawncontroller.natural.SpawnReasons;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.List;

/** Spawn source names used by loadout filters: vanilla spawn types plus this mod's extra spawner. */
public final class LoadoutSources {

    public static final String EXTRA_SPAWN = "extra_spawn";
    public static final String UNKNOWN = "unknown";

    private LoadoutSources() {
    }

    public static String of(EntitySpawnReason spawnType) {
        return spawnType == null ? UNKNOWN : SpawnReasons.name(spawnType);
    }

    public static List<String> all() {
        List<String> sources = new ArrayList<>();
        for (EntitySpawnReason type : SpawnReasons.CONFIGURABLE) {
            sources.add(of(type));
        }
        sources.add(UNKNOWN);
        sources.add(EXTRA_SPAWN);
        return sources;
    }
}

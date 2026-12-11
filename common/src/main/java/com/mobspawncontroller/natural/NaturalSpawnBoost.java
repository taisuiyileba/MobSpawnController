package com.mobspawncontroller.natural;

import com.mobspawncontroller.command.MobSpawnManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Applies configured natural-spawn multipliers to vanilla selection weights and mob caps. */
public final class NaturalSpawnBoost {

    private static final ThreadLocal<ServerLevel> ACTIVE_LEVEL = new ThreadLocal<>();
    private static final Map<Identifier, EnumMap<MobCategory, Double>> CAP_MULTIPLIERS =
            new ConcurrentHashMap<>();

    private NaturalSpawnBoost() {
    }

    public static ServerLevel useLevel(ServerLevel level) {
        ServerLevel previous = ACTIVE_LEVEL.get();
        ACTIVE_LEVEL.set(level);
        return previous;
    }

    public static void restoreLevel(ServerLevel previous) {
        if (previous == null) {
            ACTIVE_LEVEL.remove();
        } else {
            ACTIVE_LEVEL.set(previous);
        }
    }

    /** Clears derived category caps after natural settings change or reload. */
    public static void invalidate() {
        CAP_MULTIPLIERS.clear();
    }

    public static WeightedList<MobSpawnSettings.SpawnerData> scaleSpawnWeights(
            ServerLevel level, WeightedList<MobSpawnSettings.SpawnerData> original) {
        List<Weighted<MobSpawnSettings.SpawnerData>> entries = original.unwrap();
        List<Weighted<MobSpawnSettings.SpawnerData>> scaled = new ArrayList<>(entries.size());
        int remainingWeight = Integer.MAX_VALUE - entries.stream().mapToInt(Weighted::weight).sum();
        boolean changed = false;
        for (Weighted<MobSpawnSettings.SpawnerData> entry : entries) {
            double multiplier = multiplierFor(entry.value().type(), level);
            int weight = entry.weight();
            long requestedIncrease = (long) Math.ceil(weight * multiplier) - weight;
            int increase = (int) Math.min(remainingWeight, requestedIncrease);
            if (increase > 0) {
                scaled.add(new Weighted<>(entry.value(), weight + increase));
                remainingWeight -= increase;
                changed = true;
            } else {
                scaled.add(entry);
            }
        }
        return changed ? WeightedList.of(scaled) : original;
    }

    /** Scales both vanilla's global category cap and its per-player local category cap. */
    public static int scaleCategoryCap(MobCategory category, int vanillaCap) {
        ServerLevel level = ACTIVE_LEVEL.get();
        if (level == null || vanillaCap <= 0) return vanillaCap;
        double multiplier = capMultipliers(level).getOrDefault(category, 1.0);
        long scaled = (long) Math.ceil(vanillaCap * multiplier);
        return (int) Math.min(Integer.MAX_VALUE, Math.max(vanillaCap, scaled));
    }

    private static double multiplierFor(EntityType<?> type, ServerLevel level) {
        Identifier mobId = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        NaturalSpawnSettings settings = MobSpawnManager.getAllNaturalSpawnSettings().get(mobId);
        return settings != null && appliesInLevel(settings, level) ? settings.spawnMultiplier() : 1.0;
    }

    private static EnumMap<MobCategory, Double> capMultipliers(ServerLevel level) {
        return CAP_MULTIPLIERS.computeIfAbsent(level.dimension().identifier(), ignored -> {
            EnumMap<MobCategory, Double> multipliers = new EnumMap<>(MobCategory.class);
            for (Map.Entry<Identifier, NaturalSpawnSettings> entry
                    : MobSpawnManager.getAllNaturalSpawnSettings().entrySet()) {
                NaturalSpawnSettings settings = entry.getValue();
                if (settings.spawnMultiplier() <= 1.0 || !appliesInLevel(settings, level)) continue;
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(entry.getKey()).orElse(null);
                if (type == null || type.getCategory() == MobCategory.MISC) continue;
                multipliers.merge(type.getCategory(), settings.spawnMultiplier(), Math::max);
            }
            return multipliers;
        });
    }

    private static boolean appliesInLevel(NaturalSpawnSettings settings, ServerLevel level) {
        if (!settings.appliesTo(EntitySpawnReason.NATURAL)) return false;
        Identifier dimension = level.dimension().identifier();
        return (settings.dimensions().isEmpty() || settings.dimensions().contains(dimension))
                && !settings.excludedDimensions().contains(dimension);
    }
}

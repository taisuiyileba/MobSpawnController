package com.mobspawncontroller.loadout;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.command.MobSpawnManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Chooses a preset when the spawn is accepted. Applies it after spawn initialization before joining,
 * or before the next tick if it was queued after joining.
 */
public final class LoadoutApplier {

    private static final List<String> LEGACY_ARMOR_SLOTS = List.of("feet", "legs", "chest", "head");
    private static final List<String> LEGACY_HAND_SLOTS = List.of("mainhand", "offhand");

    private LoadoutApplier() {
    }

    public static void prepare(Mob mob, EntitySpawnReason spawnType, boolean extraSpawn) {
        PendingLoadoutHolder holder = (PendingLoadoutHolder) mob;
        holder.mobspawncontroller$setPendingLoadout(null);
        Identifier mobId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        MobLoadout loadout = MobSpawnManager.getLoadoutOrNull(mobId);
        if (loadout == null || loadout.presets().isEmpty()) return;

        String source = extraSpawn ? LoadoutSources.EXTRA_SPAWN : LoadoutSources.of(spawnType);
        long day = mob.level().getOverworldClockTime() / 24000L;
        List<LoadoutPreset> candidates = new ArrayList<>();
        int totalWeight = 0;
        for (LoadoutPreset preset : loadout.presets()) {
            if (preset.matches(source, day)) {
                candidates.add(preset);
                totalWeight += preset.weight();
            }
        }
        if (totalWeight <= 0) return;

        // The entity's own random keeps world-generation threads off the shared level random.
        RandomSource random = mob.getRandom();
        if (random.nextDouble() >= loadout.chance()) return;
        int roll = random.nextInt(totalWeight);
        for (LoadoutPreset preset : candidates) {
            roll -= preset.weight();
            if (roll < 0) {
                holder.mobspawncontroller$setPendingLoadout(preset);
                return;
            }
        }
    }

    public static void applyPending(Entity entity) {
        if (!(entity instanceof Mob mob)) return;
        PendingLoadoutHolder holder = (PendingLoadoutHolder) mob;
        LoadoutPreset preset = holder.mobspawncontroller$getPendingLoadout();
        if (preset == null) return;
        holder.mobspawncontroller$setPendingLoadout(null);
        try {
            apply(mob, preset);
        } catch (RuntimeException exception) {
            MobSpawnController.LOGGER.warn("Failed to apply loadout '{}' to {}", preset.name(),
                    BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()), exception);
        }
    }

    /** NBT is merged first so explicit slot rules win over ArmorItems/HandItems in the NBT. */
    private static void apply(Mob mob, LoadoutPreset preset) {
        CompoundTag nbt = LoadoutParsing.cachedNbt(preset.nbt());
        if (nbt != null && !nbt.isEmpty()) {
            boolean wasFullHealth = mob.getHealth() >= mob.getMaxHealth();
            UUID uuid = mob.getUUID();
            var registries = mob.registryAccess();
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            mob.saveWithoutId(output);
            CompoundTag merged = output.buildResult();
            mergeLegacySlots(merged, nbt, "ArmorItems", "equipment", LEGACY_ARMOR_SLOTS);
            mergeLegacySlots(merged, nbt, "HandItems", "equipment", LEGACY_HAND_SLOTS);
            mergeLegacySlots(merged, nbt, "ArmorDropChances", "drop_chances", LEGACY_ARMOR_SLOTS);
            mergeLegacySlots(merged, nbt, "HandDropChances", "drop_chances", LEGACY_HAND_SLOTS);
            mergeLegacyMountEquipment(mob, merged, nbt);
            merged.merge(nbt);
            CompoundTag equipment = merged.getCompoundOrEmpty("equipment");
            for (String slot : equipment.keySet()) {
                equipment.getCompound(slot).ifPresent(LoadoutParsing::migrateItemComponents);
            }
            mob.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, merged));
            mob.setUUID(uuid);
            if (wasFullHealth && !nbt.contains("Health")) mob.setHealth(mob.getMaxHealth());
        }

        for (EquipmentSlot slot : LoadoutPreset.SLOT_ORDER) {
            LoadoutSlotRule rule = preset.slot(slot);
            switch (rule.mode()) {
                case CLEAR -> mob.setItemSlot(slot, ItemStack.EMPTY);
                case SET -> {
                    ItemStack template = LoadoutParsing.cachedItem(rule.item(), mob.level().registryAccess());
                    if (!template.isEmpty()) {
                        ItemStack stack = template.copy();
                        stack.setCount(Math.min(rule.count(), stack.getMaxStackSize()));
                        mob.setItemSlot(slot, stack);
                    }
                }
                case KEEP -> {
                }
            }
            switch (rule.dropMode()) {
                case NEVER -> mob.setDropChance(slot, 0.0F);
                case CUSTOM -> mob.setDropChance(slot, rule.dropChance());
                case ALWAYS -> mob.setDropChance(slot, 2.0F);
                case DEFAULT -> {
                }
            }
        }
    }

    private static void mergeLegacyMountEquipment(Mob mob, CompoundTag saved, CompoundTag preset) {
        mergeLegacyEquipmentSlot(saved, preset, "body", preset.getCompound("body_armor_item").orElse(null));
        if (preset.get("body_armor_drop_chance") instanceof NumericTag chance) {
            mergeLegacyDropChance(saved, preset, "body", chance.floatValue());
        }

        CompoundTag saddle = null;
        if (mob instanceof AbstractHorse) {
            saddle = preset.getCompound("SaddleItem").orElse(null);
        } else if (mob.getType() == EntityType.PIG || mob.getType() == EntityType.STRIDER) {
            Boolean saddled = preset.getBoolean("Saddle").orElse(null);
            if (saddled != null) {
                saddle = new CompoundTag();
                if (saddled) {
                    saddle.putString("id", "minecraft:saddle");
                    saddle.putInt("count", 1);
                }
            }
        }
        if (mergeLegacyEquipmentSlot(saved, preset, "saddle", saddle)) {
            mergeLegacyDropChance(saved, preset, "saddle", 2.0F);
        }
    }

    private static boolean mergeLegacyEquipmentSlot(CompoundTag saved, CompoundTag preset, String slot, CompoundTag item) {
        if (item == null || preset.getCompoundOrEmpty("equipment").contains(slot)) return false;

        CompoundTag equipment = saved.getCompoundOrEmpty("equipment");
        boolean hasItem = item.contains("id");
        if (hasItem) {
            equipment.put(slot, item.copy());
        } else {
            equipment.remove(slot);
        }
        saved.put("equipment", equipment);
        return hasItem;
    }

    private static void mergeLegacyDropChance(CompoundTag saved, CompoundTag preset, String slot, float chance) {
        if (preset.getCompoundOrEmpty("drop_chances").contains(slot)) return;

        CompoundTag chances = saved.getCompoundOrEmpty("drop_chances");
        chances.put(slot, FloatTag.valueOf(chance));
        saved.put("drop_chances", chances);
    }

    /** Legacy lists replace every slot in their group. Named entries in the new format can override them. */
    private static void mergeLegacySlots(CompoundTag saved, CompoundTag preset, String legacyKey,
                                          String currentKey, List<String> slots) {
        ListTag legacy = preset.getList(legacyKey).orElse(null);
        if (legacy == null) return;

        CompoundTag slotsToSave = saved.getCompoundOrEmpty(currentKey);
        CompoundTag configured = preset.getCompoundOrEmpty(currentKey);
        for (int index = 0; index < slots.size(); index++) {
            String slot = slots.get(index);
            slotsToSave.remove(slot);
            if (index >= legacy.size() || configured.contains(slot)) continue;

            Tag value = legacy.get(index);
            if (value instanceof CompoundTag item && !item.contains("id")) continue;
            slotsToSave.put(slot, value.copy());
        }
        saved.put(currentKey, slotsToSave);
    }
}

package com.mobspawncontroller.network;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.active.ActiveSpawnSettings;
import com.mobspawncontroller.behavior.BehaviorBridge;
import com.mobspawncontroller.behavior.BehaviorStore;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.natural.NaturalSpawnSettings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobSpawnType;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public record ClientboundSyncRulesPayload(Map<ResourceLocation, EnumMap<MobSpawnType, Boolean>> rules,
                                          Set<ResourceLocation> attributeModifiedMobs,
                                          Map<ResourceLocation, NaturalSpawnSettings> naturalSpawnSettings,
                                          Map<ResourceLocation, ActiveSpawnSettings> activeSpawnSettings,
                                          Set<ResourceLocation> loadoutMobs,
                                          Set<ResourceLocation> behaviorMobs) {

    public static final ResourceLocation ID = MobSpawnController.id("sync_rules_v2");

    public static ClientboundSyncRulesPayload current() {
        return new ClientboundSyncRulesPayload(MobSpawnManager.getAllRules(),
                MobSpawnManager.getAttributeOverrideMobs(), MobSpawnManager.getAllNaturalSpawnSettings(),
                MobSpawnManager.getAllActiveSpawnSettings(), MobSpawnManager.getLoadoutMobs(),
                BehaviorBridge.enabled() ? BehaviorStore.configuredMobs() : Set.of());
    }

    public static ClientboundSyncRulesPayload read(FriendlyByteBuf buf) {
        return read(buf, false);
    }

    public static ClientboundSyncRulesPayload readWithBehavior(FriendlyByteBuf buf) {
        return read(buf, true);
    }

    private static ClientboundSyncRulesPayload read(FriendlyByteBuf buf, boolean includeBehavior) {
        int size = buf.readVarInt();
        Map<ResourceLocation, EnumMap<MobSpawnType, Boolean>> rules = new HashMap<>();
        for (int i = 0; i < size; i++) {
            ResourceLocation mobId = buf.readResourceLocation();
            int mapSize = buf.readVarInt();
            EnumMap<MobSpawnType, Boolean> map = new EnumMap<>(MobSpawnType.class);
            for (int j = 0; j < mapSize; j++) {
                int ordinal = buf.readVarInt();
                boolean allowed = buf.readBoolean();
                MobSpawnType[] values = MobSpawnType.values();
                if (ordinal >= 0 && ordinal < values.length) {
                    map.put(values[ordinal], allowed);
                }
            }
            rules.put(mobId, map);
        }
        int attributeSize = buf.readVarInt();
        Set<ResourceLocation> attributeModifiedMobs = new HashSet<>();
        for (int i = 0; i < attributeSize; i++) {
            attributeModifiedMobs.add(buf.readResourceLocation());
        }
        int naturalSize = buf.readVarInt();
        Map<ResourceLocation, NaturalSpawnSettings> naturalSpawnSettings = new HashMap<>();
        for (int i = 0; i < naturalSize; i++) {
            naturalSpawnSettings.put(buf.readResourceLocation(), NaturalSpawnSettings.read(buf));
        }
        int activeSize = buf.readVarInt();
        Map<ResourceLocation, ActiveSpawnSettings> activeSpawnSettings = new HashMap<>();
        for (int i = 0; i < activeSize; i++) {
            activeSpawnSettings.put(buf.readResourceLocation(), ActiveSpawnSettings.read(buf));
        }
        int loadoutSize = buf.readVarInt();
        Set<ResourceLocation> loadoutMobs = new HashSet<>();
        for (int i = 0; i < loadoutSize; i++) {
            loadoutMobs.add(buf.readResourceLocation());
        }
        Set<ResourceLocation> behaviorMobs = includeBehavior
                ? buf.readCollection(HashSet::new, FriendlyByteBuf::readResourceLocation)
                : Set.of();
        return new ClientboundSyncRulesPayload(rules, attributeModifiedMobs, naturalSpawnSettings,
                activeSpawnSettings, loadoutMobs, behaviorMobs);
    }

    public static void write(ClientboundSyncRulesPayload payload, FriendlyByteBuf buf) {
        buf.writeVarInt(payload.rules.size());
        payload.rules.forEach((mobId, map) -> {
            buf.writeResourceLocation(mobId);
            buf.writeVarInt(map.size());
            map.forEach((type, allowed) -> {
                buf.writeVarInt(type.ordinal());
                buf.writeBoolean(allowed);
            });
        });
        buf.writeVarInt(payload.attributeModifiedMobs.size());
        payload.attributeModifiedMobs.forEach(buf::writeResourceLocation);
        buf.writeVarInt(payload.naturalSpawnSettings.size());
        payload.naturalSpawnSettings.forEach((mobId, settings) -> {
            buf.writeResourceLocation(mobId);
            settings.write(buf);
        });
        buf.writeVarInt(payload.activeSpawnSettings.size());
        payload.activeSpawnSettings.forEach((mobId, settings) -> {
            buf.writeResourceLocation(mobId);
            settings.write(buf);
        });
        buf.writeVarInt(payload.loadoutMobs.size());
        payload.loadoutMobs.forEach(buf::writeResourceLocation);
    }

    public static void writeWithBehavior(ClientboundSyncRulesPayload payload, FriendlyByteBuf buf) {
        write(payload, buf);
        buf.writeCollection(payload.behaviorMobs, FriendlyByteBuf::writeResourceLocation);
    }
}

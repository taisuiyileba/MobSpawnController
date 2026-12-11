package com.mobspawncontroller.network;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.active.ActiveSpawnSettings;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.natural.NaturalSpawnSettings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public record ClientboundSyncRulesPayload(Map<Identifier, EnumMap<EntitySpawnReason, Boolean>> rules,
                                          Set<Identifier> attributeModifiedMobs,
                                          Map<Identifier, NaturalSpawnSettings> naturalSpawnSettings,
                                          Map<Identifier, ActiveSpawnSettings> activeSpawnSettings,
                                          Set<Identifier> loadoutMobs, Set<Identifier> behaviorMobs)
        implements CustomPacketPayload {

    public ClientboundSyncRulesPayload {
        Map<Identifier, EnumMap<EntitySpawnReason, Boolean>> ruleSnapshot = new HashMap<>();
        rules.forEach((mobId, mobRules) -> ruleSnapshot.put(mobId, new EnumMap<>(mobRules)));
        rules = Map.copyOf(ruleSnapshot);
        attributeModifiedMobs = Set.copyOf(attributeModifiedMobs);
        naturalSpawnSettings = Map.copyOf(naturalSpawnSettings);
        activeSpawnSettings = Map.copyOf(activeSpawnSettings);
        loadoutMobs = Set.copyOf(loadoutMobs);
        behaviorMobs=Set.copyOf(behaviorMobs);
    }

    /** Strip optional v1.5 tail for clients not advertising the behavior response channel. */
    public ClientboundSyncRulesPayload withoutBehaviorList() {
        return behaviorMobs.isEmpty() ? this : new ClientboundSyncRulesPayload(rules, attributeModifiedMobs,
                naturalSpawnSettings, activeSpawnSettings, loadoutMobs, Set.of());
    }

    public static ClientboundSyncRulesPayload current() {
        return new ClientboundSyncRulesPayload(MobSpawnManager.getAllRules(),
                MobSpawnManager.getAttributeOverrideMobs(), MobSpawnManager.getAllNaturalSpawnSettings(),
                MobSpawnManager.getAllActiveSpawnSettings(), MobSpawnManager.getLoadoutMobs(), com.mobspawncontroller.behavior.BehaviorBridge.enabled() ? com.mobspawncontroller.behavior.BehaviorStore.configuredMobs() : Set.of());
    }

    public static final Type<ClientboundSyncRulesPayload> TYPE =
            new Type<>(MobSpawnController.id("sync_rules_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundSyncRulesPayload> STREAM_CODEC =
            StreamCodec.of(ClientboundSyncRulesPayload::write, ClientboundSyncRulesPayload::read);

    private static ClientboundSyncRulesPayload read(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        Map<Identifier, EnumMap<EntitySpawnReason, Boolean>> rules = new HashMap<>();
        for (int i = 0; i < size; i++) {
            Identifier mobId = buf.readIdentifier();
            int mapSize = buf.readVarInt();
            EnumMap<EntitySpawnReason, Boolean> map = new EnumMap<>(EntitySpawnReason.class);
            for (int j = 0; j < mapSize; j++) {
                int ordinal = buf.readVarInt();
                boolean allowed = buf.readBoolean();
                EntitySpawnReason[] values = EntitySpawnReason.values();
                if (ordinal >= 0 && ordinal < values.length) {
                    map.put(values[ordinal], allowed);
                }
            }
            rules.put(mobId, map);
        }
        int attributeSize = buf.readVarInt();
        Set<Identifier> attributeModifiedMobs = new HashSet<>();
        for (int i = 0; i < attributeSize; i++) {
            attributeModifiedMobs.add(buf.readIdentifier());
        }
        int naturalSize = buf.readVarInt();
        Map<Identifier, NaturalSpawnSettings> naturalSpawnSettings = new HashMap<>();
        for (int i = 0; i < naturalSize; i++) {
            naturalSpawnSettings.put(buf.readIdentifier(), NaturalSpawnSettings.read(buf));
        }
        int activeSize = buf.readVarInt();
        Map<Identifier, ActiveSpawnSettings> activeSpawnSettings = new HashMap<>();
        for (int i = 0; i < activeSize; i++) {
            activeSpawnSettings.put(buf.readIdentifier(), ActiveSpawnSettings.read(buf));
        }
        int loadoutSize = buf.readVarInt();
        Set<Identifier> loadoutMobs = new HashSet<>();
        for (int i = 0; i < loadoutSize; i++) {
            loadoutMobs.add(buf.readIdentifier());
        }
        return new ClientboundSyncRulesPayload(rules, attributeModifiedMobs, naturalSpawnSettings,
                activeSpawnSettings, loadoutMobs, buf.isReadable() ? buf.readCollection(HashSet::new,b -> b.readIdentifier()) : Set.of());
    }

    private static void write(RegistryFriendlyByteBuf buf, ClientboundSyncRulesPayload payload) {
        buf.writeVarInt(payload.rules.size());
        payload.rules.forEach((mobId, map) -> {
            buf.writeIdentifier(mobId);
            buf.writeVarInt(map.size());
            map.forEach((type, allowed) -> {
                buf.writeVarInt(type.ordinal());
                buf.writeBoolean(allowed);
            });
        });
        buf.writeVarInt(payload.attributeModifiedMobs.size());
        payload.attributeModifiedMobs.forEach(buf::writeIdentifier);
        buf.writeVarInt(payload.naturalSpawnSettings.size());
        payload.naturalSpawnSettings.forEach((mobId, settings) -> {
            buf.writeIdentifier(mobId);
            settings.write(buf);
        });
        buf.writeVarInt(payload.activeSpawnSettings.size());
        payload.activeSpawnSettings.forEach((mobId, settings) -> {
            buf.writeIdentifier(mobId);
            settings.write(buf);
        });
        buf.writeVarInt(payload.loadoutMobs.size());
        payload.loadoutMobs.forEach(buf::writeIdentifier);
        if(!payload.behaviorMobs.isEmpty() && com.mobspawncontroller.behavior.BehaviorBridge.enabled()) buf.writeCollection(payload.behaviorMobs,(b,id)->b.writeIdentifier(id));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

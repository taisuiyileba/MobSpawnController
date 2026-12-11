package com.mobspawncontroller.network;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.active.ActiveSpawnSettings;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.natural.NaturalSpawnSettings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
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
                                          Set<ResourceLocation> loadoutMobs, Set<ResourceLocation> behaviorMobs)
        implements CustomPacketPayload {

    public ClientboundSyncRulesPayload(Map<ResourceLocation,EnumMap<MobSpawnType,Boolean>> rules, Set<ResourceLocation> attrs,
            Map<ResourceLocation,NaturalSpawnSettings> natural, Map<ResourceLocation,ActiveSpawnSettings> active, Set<ResourceLocation> loadout) {
        this(rules,attrs,natural,active,loadout,Set.of());
    }
    public ClientboundSyncRulesPayload {
        behaviorMobs = Set.copyOf(behaviorMobs);
        Map<ResourceLocation, EnumMap<MobSpawnType, Boolean>> ruleSnapshot = new HashMap<>();
        rules.forEach((mobId, mobRules) -> ruleSnapshot.put(mobId, new EnumMap<>(mobRules)));
        rules = Map.copyOf(ruleSnapshot);
        attributeModifiedMobs = Set.copyOf(attributeModifiedMobs);
        naturalSpawnSettings = Map.copyOf(naturalSpawnSettings);
        activeSpawnSettings = Map.copyOf(activeSpawnSettings);
        loadoutMobs = Set.copyOf(loadoutMobs);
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

    // NeoForge-only extension: keep the Fabric schema unchanged.
    public static final StreamCodec<RegistryFriendlyByteBuf,ClientboundSyncRulesPayload> BEHAVIOR_CODEC = StreamCodec.of((buf,payload)->{
        write(buf,payload);buf.writeCollection(payload.behaviorMobs,net.minecraft.network.FriendlyByteBuf::writeResourceLocation);
    },buf->{
        var p=read(buf);return new ClientboundSyncRulesPayload(p.rules,p.attributeModifiedMobs,p.naturalSpawnSettings,p.activeSpawnSettings,p.loadoutMobs,
                buf.readCollection(HashSet::new,net.minecraft.network.FriendlyByteBuf::readResourceLocation));
    });
    private static ClientboundSyncRulesPayload read(RegistryFriendlyByteBuf buf) {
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
        return new ClientboundSyncRulesPayload(rules, attributeModifiedMobs, naturalSpawnSettings,
                activeSpawnSettings, loadoutMobs);
    }

    private static void write(RegistryFriendlyByteBuf buf, ClientboundSyncRulesPayload payload) {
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

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

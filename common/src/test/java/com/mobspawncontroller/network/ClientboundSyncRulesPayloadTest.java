package com.mobspawncontroller.network;

import com.google.gson.JsonObject;
import com.mobspawncontroller.active.ActiveSpawnSettings;
import com.mobspawncontroller.active.ActiveSpawnSettingsJsonCodec;
import com.mobspawncontroller.natural.NaturalSpawnSettingsJsonCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobSpawnType;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientboundSyncRulesPayloadTest {

    @Test
    void snapshotsMutableRuleStateBeforeDeferredEncoding() {
        ResourceLocation mobId = ResourceLocation.fromNamespaceAndPath("minecraft", "allay");
        EnumMap<MobSpawnType, Boolean> mobRules = new EnumMap<>(MobSpawnType.class);
        mobRules.put(MobSpawnType.NATURAL, false);
        Map<ResourceLocation, EnumMap<MobSpawnType, Boolean>> rules = new HashMap<>();
        rules.put(mobId, mobRules);
        Set<ResourceLocation> attributeMobs = new HashSet<>();
        attributeMobs.add(mobId);
        Map<ResourceLocation, ActiveSpawnSettings> activeSettings = new HashMap<>();
        JsonObject activeConfig = new JsonObject();
        activeConfig.addProperty("min_rest_days", 5);
        activeSettings.put(mobId, ActiveSpawnSettingsJsonCodec.decode(activeConfig));
        JsonObject naturalConfig = new JsonObject();
        naturalConfig.addProperty("min_rest_days", 3);

        Set<ResourceLocation> loadoutMobs = new HashSet<>();
        loadoutMobs.add(mobId);

        ClientboundSyncRulesPayload payload = new ClientboundSyncRulesPayload(
                rules, attributeMobs, Map.of(mobId, NaturalSpawnSettingsJsonCodec.decode(naturalConfig)),
                activeSettings, loadoutMobs);

        mobRules.put(MobSpawnType.COMMAND, false);
        rules.clear();
        attributeMobs.clear();
        activeSettings.clear();
        loadoutMobs.clear();

        assertTrue(payload.rules().containsKey(mobId));
        assertFalse(payload.rules().get(mobId).containsKey(MobSpawnType.COMMAND));
        assertTrue(payload.attributeModifiedMobs().contains(mobId));
        assertTrue(payload.activeSpawnSettings().containsKey(mobId));
        assertTrue(payload.loadoutMobs().contains(mobId));

        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            ClientboundSyncRulesPayload.STREAM_CODEC.encode(buffer, payload);
            ClientboundSyncRulesPayload decoded = ClientboundSyncRulesPayload.STREAM_CODEC.decode(buffer);
            assertEquals(payload, decoded);
        } finally {
            buffer.release();
        }
    }
}

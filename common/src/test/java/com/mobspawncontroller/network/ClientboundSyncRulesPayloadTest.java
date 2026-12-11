package com.mobspawncontroller.network;

import com.google.gson.JsonObject;
import com.mobspawncontroller.active.ActiveSpawnSettings;
import com.mobspawncontroller.active.ActiveSpawnSettingsJsonCodec;
import com.mobspawncontroller.natural.NaturalSpawnSettingsJsonCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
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
        Identifier mobId = Identifier.fromNamespaceAndPath("minecraft", "allay");
        EnumMap<EntitySpawnReason, Boolean> mobRules = new EnumMap<>(EntitySpawnReason.class);
        mobRules.put(EntitySpawnReason.NATURAL, false);
        Map<Identifier, EnumMap<EntitySpawnReason, Boolean>> rules = new HashMap<>();
        rules.put(mobId, mobRules);
        Set<Identifier> attributeMobs = new HashSet<>();
        attributeMobs.add(mobId);
        Map<Identifier, ActiveSpawnSettings> activeSettings = new HashMap<>();
        JsonObject activeConfig = new JsonObject();
        activeConfig.addProperty("min_rest_days", 5);
        activeSettings.put(mobId, ActiveSpawnSettingsJsonCodec.decode(activeConfig));
        JsonObject naturalConfig = new JsonObject();
        naturalConfig.addProperty("min_rest_days", 3);

        Set<Identifier> loadoutMobs = new HashSet<>();
        loadoutMobs.add(mobId);

        ClientboundSyncRulesPayload payload = new ClientboundSyncRulesPayload(
                rules, attributeMobs, Map.of(mobId, NaturalSpawnSettingsJsonCodec.decode(naturalConfig)),
                activeSettings, loadoutMobs, Set.of());

        mobRules.put(EntitySpawnReason.COMMAND, false);
        rules.clear();
        attributeMobs.clear();
        activeSettings.clear();
        loadoutMobs.clear();

        assertTrue(payload.rules().containsKey(mobId));
        assertFalse(payload.rules().get(mobId).containsKey(EntitySpawnReason.COMMAND));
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
    @Test
    void legacyClientGetsTheOriginalFiveFieldFrame() {
        var id=Identifier.fromNamespaceAndPath("minecraft","zombie");
        var packet=new ClientboundSyncRulesPayload(Map.of(),Set.of(),Map.of(),Map.of(),Set.of(),Set.of(id));
        var b=new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);
        try {
            ClientboundSyncRulesPayload.STREAM_CODEC.encode(b,packet.withoutBehaviorList());
            for(int i=0;i<5;i++) assertEquals(0,b.readVarInt());
            assertFalse(b.isReadable());
            assertEquals(Set.of(id),packet.behaviorMobs());
        } finally {b.release();}
    }
}

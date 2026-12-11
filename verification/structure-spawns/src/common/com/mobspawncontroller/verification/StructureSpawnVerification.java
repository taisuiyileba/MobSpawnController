package com.mobspawncontroller.verification;

import com.google.gson.*;
import com.mobspawncontroller.active.*;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.*;

import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;

/** Opt-in real dedicated-server reproduction. Never included in ordinary builds. */
public final class StructureSpawnVerification {
    private static final JsonObject REPORT = new JsonObject();
    private static final JsonArray CHECKS = new JsonArray();
    private static final JsonArray CASES = new JsonArray();
    private static Method findPosition, matchesPosition, matchesDistance, matchesStructure;

    public static void run(MinecraftServer server) {
        try {
            findPosition = method("findPosition", ServerLevel.class, BlockPos.class, ActiveSpawnSettings.class);
            matchesPosition = method("matchesPosition", ServerLevel.class, BlockPos.class, ActiveSpawnSettings.class);
            matchesDistance = method("matchesPlayerDistance", BlockPos.class, BlockPos.class, ActiveSpawnSettings.class);
            matchesStructure = method("matchesAnyStructure", ServerLevel.class, BlockPos.class, List.class);
            ServerLevel level = server.overworld();
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            level.setDayTime(18000);
            server.getWorldData().overworldData().setGameTime(20);
            MobSpawnManager.clearAll();
            for (String id : List.of("minecraft:swamp_hut", "minecraft:village_plains")) {
                testStructure(server, level, id);
            }
            REPORT.addProperty("passed", true);
        } catch (Throwable error) {
            REPORT.addProperty("passed", false);
            REPORT.addProperty("error", error.toString());
            error.printStackTrace();
        } finally {
            REPORT.add("checks", CHECKS);
            REPORT.add("cases", CASES);
            REPORT.addProperty("java", System.getProperty("java.runtime.version"));
            try {
                Files.writeString(Path.of("structure-spawn-results.json"),
                        new GsonBuilder().setPrettyPrinting().create().toJson(REPORT));
            } catch (Exception error) { throw new RuntimeException(error); }
            MobSpawnManager.clearAll();
            System.out.println("MSC_STRUCTURE_VERIFICATION " + REPORT.get("passed"));
            server.halt(false);
        }
    }

    private static void testStructure(MinecraftServer server, ServerLevel level, String id) throws Exception {
        System.out.println("MSC_STRUCTURE locating " + id);
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var holder = registry.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, resource(id)));
        var nearest = level.getChunkSource().getGenerator().findNearestMapStructure(
                level, HolderSet.direct(holder), BlockPos.ZERO, 100, false);
        check(id + " can be located in the natural world", nearest != null);
        BlockPos located = nearest.getFirst();
        level.getChunkAt(located);
        var starts = level.structureManager().startsForStructure(new ChunkPos(located), s -> s == holder.value());
        check(id + " has a real generated StructureStart", !starts.isEmpty());
        StructureStart start = starts.get(0);
        BoundingBox box = start.getBoundingBox();
        BlockPos center = box.getCenter();
        // Load the entire sampling ring, without adding a connected client or using a user's world.
        for (int x = (center.getX() - 80) >> 4; x <= (center.getX() + 80) >> 4; x++) {
            for (int z = (center.getZ() - 80) >> 4; z <= (center.getZ() + 80) >> 4; z++) level.getChunk(x, z);
        }
        BlockPos floor = findFloor(level, box);
        check(id + " contains a clear two-block-high floor", floor != null);
        JsonObject result = new JsonObject();
        result.addProperty("structure", id);
        result.addProperty("bounding_box", box.toString());
        result.addProperty("floor", floor.toShortString());
        CASES.add(result);
        check(id + " exact ID matches", structure(level, floor, List.of(id)));
        check(id + " wildcard matches", structure(level, floor, List.of("*")));
        check(id + " vanilla structure tag matches", structure(level, floor,
                List.of(id.equals("minecraft:swamp_hut") ? "#minecraft:cats_spawn_in" : "#minecraft:village")));
        check(id + " different structure ID does not match",
                !structure(level, floor, List.of("minecraft:fortress")));

        ServerPlayer player = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "StructureTest"));
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(server,
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player) {
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet) { }
        };
        player.setPos(floor.getX(), floor.getY(), floor.getZ());
        JsonObject base = new JsonObject();
        base.addProperty("enabled", true);
        base.add("structures", strings(id));
        ActiveSpawnSettings defaults = settings(base);
        result.add("default_candidates_player_inside", sample(level, player.blockPosition(), defaults, 10000));

        JsonObject close = base.deepCopy();
        close.addProperty("min_distance", 0); close.addProperty("max_distance", 12);
        close.addProperty("attempts", 128); close.addProperty("obey_spawn_rules", false);
        result.add("close_candidates_full_height", sample(level, player.blockPosition(), settings(close), 10000));
        JsonObject focused = close.deepCopy();
        focused.addProperty("min_height", floor.getY()); focused.addProperty("max_height", floor.getY());
        result.add("close_candidates_floor_height", sample(level, player.blockPosition(), settings(focused), 10000));

        JsonObject excluded = focused.deepCopy();
        excluded.add("excluded_structures", strings(id));
        check(id + " excluded structure takes priority", !(boolean) matchesPosition.invoke(null, level, floor, settings(excluded)));

        // Calls the public tick with a non-spectator server player, real registry, finalization and join hooks.
        level.players().add(player);
        try {
            JsonObject spawned = new JsonObject();
            for (EntityType<?> type : entityTypes()) {
                String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
                int count = trigger(level, type, settings(focused), 30);
                spawned.addProperty(entityId, count);
                check(id + " public extra-spawner tick creates " + entityId, count > 0);
            }
            result.add("spawned_30_triggers_focused", spawned);

            int defaultCount = trigger(level, EntityType.ZOMBIE, defaults, 120);
            result.addProperty("zombies_default_120_triggers_player_inside", defaultCount);
            if (id.equals("minecraft:swamp_hut")) {
                check("small hut plus default minimum player distance produces no zombies", defaultCount == 0);
            }

            JsonObject invalid = focused.deepCopy();
            invalid.add("structures", strings("minecraft:fortress"));
            check(id + " nonmatching structure creates zero zombies",
                    trigger(level, EntityType.ZOMBIE, settings(invalid), 30) == 0);
            check(id + " excluded structure creates zero zombies",
                    trigger(level, EntityType.ZOMBIE, settings(excluded), 30) == 0);
            MobSpawnManager.setAllowed(BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.ZOMBIE), MobSpawnType.NATURAL, false);
            check(id + " natural-spawn toggle also controls extra spawning",
                    trigger(level, EntityType.ZOMBIE, settings(focused), 30) == 0);
            MobSpawnManager.clearAll();

            // A player standing outside the small structure can use the default 24-64 block range.
            player.setPos(floor.getX() + 32, floor.getY(), floor.getZ());
            JsonObject outside = base.deepCopy();
            outside.addProperty("attempts", 128); outside.addProperty("obey_spawn_rules", false);
            outside.addProperty("min_height", floor.getY()); outside.addProperty("max_height", floor.getY());
            int outsideCount = trigger(level, EntityType.ZOMBIE, settings(outside), 120);
            result.addProperty("zombies_120_triggers_player_32_blocks_away", outsideCount);
            check(id + " default distance can spawn with player outside", outsideCount > 0);
        } finally {
            level.players().remove(player);
            MobSpawnManager.clearAll();
        }
        System.out.println("MSC_STRUCTURE finished " + id + " " + result);
    }

    private static List<EntityType<?>> entityTypes() {
        List<EntityType<?>> types = new ArrayList<>(List.of(EntityType.ZOMBIE, EntityType.COW));
        BuiltInRegistries.ENTITY_TYPE.getOptional(resource("alexsmobs:raccoon")).ifPresent(types::add);
        return types;
    }

    private static int trigger(ServerLevel level, EntityType<?> type, ActiveSpawnSettings settings, int triggers) {
        MobSpawnManager.setActiveSpawnSettings(BuiltInRegistries.ENTITY_TYPE.getKey(type), settings);
        int count = 0;
        level.random.setSeed(87654);
        for (int i = 0; i < triggers; i++) {
            Set<UUID> before = new HashSet<>();
            for (Entity entity : level.getAllEntities()) before.add(entity.getUUID());
            ActiveSpawner.tick(level);
            List<Entity> created = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity.getType() == type && !before.contains(entity.getUUID())) {
                    if (!structureUnchecked(level, entity.blockPosition(), settings.structures())) {
                        throw new AssertionError("Spawned outside the configured structure: " + entity.blockPosition());
                    }
                    count++;
                    created.add(entity);
                }
            }
            created.forEach(Entity::discard);
        }
        MobSpawnManager.setActiveSpawnSettings(BuiltInRegistries.ENTITY_TYPE.getKey(type), ActiveSpawnSettings.defaults());
        return count;
    }

    private static JsonObject sample(ServerLevel level, BlockPos center, ActiveSpawnSettings settings, int attempts) throws Exception {
        level.random.setSeed(87654);
        int found = 0, inStructure = 0, distance = 0, accepted = 0;
        for (int i = 0; i < attempts; i++) {
            BlockPos pos = (BlockPos) findPosition.invoke(null, level, center, settings);
            if (pos == null) continue;
            found++;
            boolean inside = structure(level, pos, settings.structures());
            boolean range = (boolean) matchesDistance.invoke(null, pos, center, settings);
            if (inside) inStructure++;
            if (range) distance++;
            if (inside && range && (boolean) matchesPosition.invoke(null, level, pos, settings)) accepted++;
        }
        JsonObject data = new JsonObject();
        data.addProperty("attempts", attempts); data.addProperty("ground_found", found);
        data.addProperty("inside_structure", inStructure); data.addProperty("in_player_distance", distance);
        data.addProperty("accepted_before_entity_checks", accepted);
        return data;
    }

    private static BlockPos findFloor(ServerLevel level, BoundingBox box) {
        BlockPos center = box.getCenter();
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState at = level.getBlockState(pos), below = level.getBlockState(pos.below());
            if (!level.getFluidState(pos).isEmpty() || !at.getCollisionShape(level, pos).isEmpty()
                    || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    || !below.isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            double dist = pos.distSqr(center);
            if (dist < nearest) { best = pos.immutable(); nearest = dist; }
        }
        return best;
    }

    private static Method method(String name, Class<?>... arguments) throws Exception {
        Method method = ActiveSpawner.class.getDeclaredMethod(name, arguments);
        method.setAccessible(true);
        return method;
    }
    private static boolean structure(ServerLevel level, BlockPos pos, List<String> selectors) throws Exception {
        return (boolean) matchesStructure.invoke(null, level, pos, selectors);
    }
    private static boolean structureUnchecked(ServerLevel level, BlockPos pos, List<String> selectors) {
        try { return structure(level, pos, selectors); } catch (Exception e) { throw new RuntimeException(e); }
    }
    private static ResourceLocation resource(String id) { return ResourceLocation.tryParse(id); }
    private static ActiveSpawnSettings settings(JsonObject json) { return ActiveSpawnSettingsJsonCodec.decode(json); }
    private static JsonArray strings(String value) { JsonArray list = new JsonArray(); list.add(value); return list; }
    private static void check(String name, boolean passed) {
        JsonObject result = new JsonObject(); result.addProperty("name", name); result.addProperty("passed", passed);
        CHECKS.add(result);
        if (!passed) throw new AssertionError(name);
    }
}

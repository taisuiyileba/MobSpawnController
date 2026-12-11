package com.mobspawncontroller.verification;

import com.google.gson.*;
import com.mobspawncontroller.active.ActiveSpawnSettingsJsonCodec;
import com.mobspawncontroller.active.ActiveSpawner;
import com.mobspawncontroller.attribute.PendingAttributesHolder;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.natural.SpawnCheckHolder;
import com.mojang.authlib.GameProfile;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** Reproduces with the real registered boss and its shipped structure NBT. Never shipped. */
@Mod.EventBusSubscriber(modid = "mobspawncontroller")
public final class LegendaryMonsterVerification {
    private static final ResourceLocation ID = new ResourceLocation("legendary_monsters:posessed_paladin");
    private static final BlockPos POSITION = new BlockPos(4, 0, 4);
    private static final JsonObject REPORT = new JsonObject();
    private static final JsonArray CASES = new JsonArray();
    private static EntityType<?> type;
    private static CompoundTag bossTemplate;
    private static Mob skillTarget;
    private static Float receivedSkillDamage;

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (event.getEntity() == skillTarget) receivedSkillDamage = event.getAmount();
    }

    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        try {
            JsonObject provenance = JsonParser.parseString(Files.readString(Path.of("legendary-monsters-run.json")))
                    .getAsJsonObject();
            provenance.addProperty("minecraft", SharedConstants.getCurrentVersion().getName());
            provenance.addProperty("forge", loadedModVersion("forge"));
            provenance.addProperty("mobspawncontroller_version", loadedModVersion("mobspawncontroller"));
            REPORT.add("provenance", provenance);

            ServerLevel level = server.overworld();
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            level.getChunk(0, 0);
            type = BuiltInRegistries.ENTITY_TYPE.getOptional(ID).orElseThrow();
            ResourceLocation resource = new ResourceLocation("legendary_monsters:structures/collapsed_kingdom_arena.nbt");
            CompoundTag arena;
            try (var input = server.getResourceManager().getResource(resource).orElseThrow().open()) {
                arena = NbtIo.readCompressed(input);
            }
            for (Tag tag : arena.getList("entities", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) tag;
                if (entry.getCompound("nbt").getString("id").equals(ID.toString())) {
                    bossTemplate = entry.copy();
                    break;
                }
            }
            if (bossTemplate == null) throw new AssertionError("No real paladin NBT in the arena");
            REPORT.addProperty("boss_class", type.create(level).getClass().getName());
            REPORT.addProperty("template_entity_nbt", bossTemplate.getCompound("nbt").toString());
            MobSpawnManager.clearAll();
            MobSpawnManager.setAttributeOverrides(ID, Map.of(
                    BuiltInRegistries.ATTRIBUTE.getKey(Attributes.MAX_HEALTH), 2000.0,
                    BuiltInRegistries.ATTRIBUTE.getKey(Attributes.ARMOR), 31.0));
            Mob limitProbe = (Mob) type.spawn(level, POSITION, MobSpawnType.SPAWN_EGG);
            snapshot("attribute_limits_requested_health_2000_armor_31", limitProbe);
            limitProbe.discard();
            configuredAttributes();
            Mob egg = (Mob) type.spawn(level, POSITION, MobSpawnType.SPAWN_EGG);
            snapshot("spawn_egg_before_tick", egg);
            level.tickNonPassenger(egg);
            snapshot("spawn_egg_after_tick", egg);
            egg.discard();

            liveTemplate(level, true, false);
            liveTemplate(level, true, true);
            liveTemplate(level, false, true);
            generatedTemplate(level, true, false, false);
            generatedTemplate(level, true, true, false);
            generatedTemplate(level, false, true, false);
            generatedTemplate(level, false, true, true);
            existingNbt(level);
            skillDamage(level);
            extraSpawn(server, level);
            REPORT.addProperty("completed", true);
        } catch (Throwable error) {
            REPORT.addProperty("completed", false);
            REPORT.addProperty("error", error.toString());
            error.printStackTrace();
        } finally {
            REPORT.add("cases", CASES);
            REPORT.addProperty("java", System.getProperty("java.runtime.version"));
            try {
                Files.writeString(Path.of("legendary-monsters-results.json"),
                        new GsonBuilder().setPrettyPrinting().create().toJson(REPORT));
            } catch (Exception error) { throw new RuntimeException(error); }
            MobSpawnManager.clearAll();
            System.out.println("MSC_LEGENDARY_VERIFICATION " + REPORT.get("completed"));
            server.halt(false);
        }
    }

    private static String loadedModVersion(String modId) {
        return ModList.get().getModContainerById(modId).orElseThrow().getModInfo().getVersion().toString();
    }

    private static void configuredAttributes() {
        MobSpawnManager.setAttributeOverrides(ID, Map.of(
                BuiltInRegistries.ATTRIBUTE.getKey(Attributes.MAX_HEALTH), 800.0,
                BuiltInRegistries.ATTRIBUTE.getKey(Attributes.ATTACK_DAMAGE), 77.0,
                BuiltInRegistries.ATTRIBUTE.getKey(Attributes.ARMOR), 23.0));
    }

    private static StructureTemplate template(ServerLevel level) {
        // Keep the shipped entity NBT intact; remove building blocks and relocate the entity only.
        CompoundTag root = new CompoundTag();
        root.put("size", ints(4, 8, 4));
        root.put("blocks", new ListTag());
        root.put("palette", new ListTag());
        CompoundTag entry = bossTemplate.copy();
        entry.put("pos", doubles(1.5, 1, 1.5));
        entry.put("blockPos", ints(1, 1, 1));
        ListTag entities = new ListTag();
        entities.add(entry);
        root.put("entities", entities);
        StructureTemplate template = new StructureTemplate();
        template.load(level.registryAccess().lookupOrThrow(Registries.BLOCK), root);
        return template;
    }

    private static void liveTemplate(ServerLevel level, boolean finalize, boolean deny) {
        MobSpawnManager.clearAll();
        configuredAttributes();
        if (deny) MobSpawnManager.setAllowed(ID, MobSpawnType.STRUCTURE, false);
        Set<UUID> before = ids(level);
        boolean placed = template(level).placeInWorld(level, POSITION, POSITION,
                new StructurePlaceSettings().setFinalizeEntities(finalize), level.random, 18);
        List<Mob> created = created(level, before);
        JsonObject result = count("live_template_finalize_" + finalize + "_deny_" + deny, placed, created.size());
        for (Mob mob : created) {
            result.add("before_tick", stats(mob));
            level.tickNonPassenger(mob);
            result.add("after_tick", stats(mob));
            mob.discard();
        }
    }

    private static void generatedTemplate(ServerLevel level, boolean finalize, boolean deny, boolean denyAll) {
        MobSpawnManager.clearAll();
        configuredAttributes();
        if (deny) MobSpawnManager.setAllowed(ID, MobSpawnType.STRUCTURE, false);
        if (denyAll) MobSpawnManager.setAllAllowed(ID, false);
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(0, 0), UpgradeData.EMPTY, level,
                level.registryAccess().registryOrThrow(Registries.BIOME), null);
        WorldGenRegion region = new WorldGenRegion(level, List.of(chunk), ChunkStatus.EMPTY, 0);
        boolean placed = template(level).placeInWorld(region, POSITION, POSITION,
                new StructurePlaceSettings().setFinalizeEntities(finalize), level.random, 18);
        JsonObject result = count("worldgen_template_finalize_" + finalize + "_deny_" + deny + "_all_" + denyAll,
                placed, chunk.getEntities().size());
        for (CompoundTag saved : chunk.getEntities()) {
            Mob mob = (Mob) EntityType.loadEntityRecursive(saved, level, entity -> entity);
            result.add("serialized", stats(mob));
            level.addWorldGenChunkEntities(Stream.of(mob));
            result.add("after_worldgen_join", stats(mob));
            level.tickNonPassenger(mob);
            result.add("after_tick", stats(mob));
            mob.discard();
        }
    }

    private static void existingNbt(ServerLevel level) {
        MobSpawnManager.clearAll();
        configuredAttributes();
        CompoundTag saved = bossTemplate.getCompound("nbt").copy();
        saved.remove("UUID");
        Mob mob = (Mob) EntityType.loadEntityRecursive(saved, level, entity -> entity);
        mob.moveTo(6, 1, 6);
        snapshot("existing_template_nbt_before_join", mob);
        level.addWorldGenChunkEntities(Stream.of(mob));
        snapshot("existing_template_nbt_after_worldgen_join", mob);
        level.tickNonPassenger(mob);
        snapshot("existing_template_nbt_after_tick", mob);
        mob.discard();
    }

    private static void extraSpawn(MinecraftServer server, ServerLevel level) {
        MobSpawnManager.clearAll();
        configuredAttributes();
        ServerPlayer player = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "LegendaryTest"));
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(server,
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player) {
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet) { }
        };
        player.setPos(8, 0, 8);
        level.players().add(player);
        try {
            JsonObject settings = new JsonObject();
            settings.addProperty("enabled", true);
            settings.addProperty("chance_per_second", 1);
            settings.addProperty("attempts", 128);
            settings.addProperty("min_amount", 1);
            settings.addProperty("max_amount", 1);
            settings.addProperty("min_distance", 0);
            settings.addProperty("max_distance", 4);
            settings.addProperty("min_height", 0);
            settings.addProperty("max_height", 0);
            settings.addProperty("placement", "air");
            settings.addProperty("obey_spawn_rules", false);
            MobSpawnManager.setActiveSpawnSettings(ID, ActiveSpawnSettingsJsonCodec.decode(settings));
            server.getWorldData().overworldData().setGameTime(20);
            for (boolean deny : List.of(false, true)) {
                if (deny) MobSpawnManager.setAllowed(ID, MobSpawnType.NATURAL, false);
                Set<UUID> before = ids(level);
                for (int i = 0; i < 5; i++) ActiveSpawner.tick(level);
                List<Mob> created = created(level, before);
                count("extra_spawner_deny_natural_" + deny, true, created.size());
                for (Mob mob : created) {
                    snapshot("extra_spawner_entity", mob);
                    mob.discard();
                }
            }
        } finally {
            level.players().remove(player);
        }
    }

    private static void skillDamage(ServerLevel level) throws Exception {
        MobSpawnManager.clearAll();
        configuredAttributes();
        for (double attack : List.of(15.0, 77.0)) {
            MobSpawnManager.setAttributeOverrides(ID, Map.of(
                    BuiltInRegistries.ATTRIBUTE.getKey(Attributes.ATTACK_DAMAGE), attack));
            Mob boss = (Mob) type.spawn(level, POSITION, MobSpawnType.SPAWN_EGG);
            Mob target = EntityType.COW.create(level);
            target.moveTo(boss.getX() + 1, boss.getY(), boss.getZ() + 1);
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            target.setHealth(100);
            level.addFreshEntity(target);
            skillTarget = target;
            receivedSkillDamage = null;
            try {
                var skill = boss.getClass().getDeclaredMethod("StraightLineAreaAttack", float.class,
                        float.class, float.class, int.class, float.class, boolean.class, float.class);
                skill.setAccessible(true);
                skill.invoke(boss, 2F, 2F, 4F, 0, 10F, false, 0F);
                JsonObject result = new JsonObject();
                result.addProperty("name", "real_skill_with_attack_attribute_" + attack);
                result.addProperty("attack_base", boss.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
                result.addProperty("target_max_health_before_attack", 100);
                result.addProperty("skill_damage_argument", 10);
                result.addProperty("living_hurt_event_amount", receivedSkillDamage);
                CASES.add(result);
            } finally {
                skillTarget = null;
                target.discard();
                boss.discard();
            }
        }
    }

    private static JsonObject stats(Mob mob) {
        JsonObject data = new JsonObject();
        data.addProperty("max_health_base", mob.getAttributeBaseValue(Attributes.MAX_HEALTH));
        data.addProperty("max_health", mob.getMaxHealth());
        data.addProperty("health", mob.getHealth());
        data.addProperty("attack_base", mob.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
        data.addProperty("armor_base", mob.getAttributeBaseValue(Attributes.ARMOR));
        data.addProperty("spawn_checked", ((SpawnCheckHolder) mob).mobspawncontroller$isSpawnChecked());
        data.addProperty("joined_marker", ((SpawnCheckHolder) mob).mobspawncontroller$hasJoined());
        data.addProperty("pending", ((PendingAttributesHolder) mob).mobspawncontroller$getAttributeState().name());
        try { data.addProperty("sleep", (boolean) mob.getClass().getMethod("isSleep").invoke(mob)); }
        catch (Exception error) { throw new RuntimeException(error); }
        return data;
    }

    private static void snapshot(String name, Mob mob) {
        JsonObject result = stats(mob);
        result.addProperty("name", name);
        CASES.add(result);
        System.out.println("MSC_LEGENDARY " + result);
    }

    private static JsonObject count(String name, boolean placed, int amount) {
        JsonObject result = new JsonObject();
        result.addProperty("name", name);
        result.addProperty("placed", placed);
        result.addProperty("count", amount);
        CASES.add(result);
        System.out.println("MSC_LEGENDARY " + result);
        return result;
    }

    private static Set<UUID> ids(ServerLevel level) {
        Set<UUID> result = new HashSet<>();
        for (Entity entity : level.getAllEntities()) result.add(entity.getUUID());
        return result;
    }

    private static List<Mob> created(ServerLevel level, Set<UUID> before) {
        List<Mob> result = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity.getType() == type && !before.contains(entity.getUUID())) result.add((Mob) entity);
        }
        return result;
    }

    private static ListTag ints(int... values) {
        ListTag list = new ListTag();
        for (int value : values) list.add(IntTag.valueOf(value));
        return list;
    }

    private static ListTag doubles(double... values) {
        ListTag list = new ListTag();
        for (double value : values) list.add(DoubleTag.valueOf(value));
        return list;
    }
}

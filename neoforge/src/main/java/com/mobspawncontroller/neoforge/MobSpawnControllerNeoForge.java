package com.mobspawncontroller.neoforge;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.active.ActiveSpawner;
import com.mobspawncontroller.command.MobSpawnCommand;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.natural.SpawnInterception;
import com.mobspawncontroller.network.ClientboundSyncAttributesPayload;
import com.mobspawncontroller.network.ClientboundSyncLoadoutPayload;
import com.mobspawncontroller.network.ClientboundSyncRulesPayload;
import com.mobspawncontroller.network.ClientboundSyncStructuresPayload;
import com.mobspawncontroller.network.ServerboundRequestAttributesPayload;
import com.mobspawncontroller.network.ServerboundRequestLoadoutPayload;
import com.mobspawncontroller.network.ServerboundRequestRulesPayload;
import com.mobspawncontroller.network.ServerboundRequestStructuresPayload;
import com.mobspawncontroller.network.ServerboundSetActiveSpawnPayload;
import com.mobspawncontroller.network.ServerboundSetAttributesPayload;
import com.mobspawncontroller.network.ServerboundSetLoadoutPayload;
import com.mobspawncontroller.network.ServerboundSetNaturalSpawnPayload;
import com.mobspawncontroller.network.ServerboundToggleSpawnPayload;
import com.mobspawncontroller.platform.ModCompat;
import com.mobspawncontroller.platform.NetworkBridge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(MobSpawnController.MOD_ID)
public final class MobSpawnControllerNeoForge {

    public MobSpawnControllerNeoForge(IEventBus modBus) {
        ModCompat.setModLoadedChecker(modId -> ModList.get().isLoaded(modId));
        MobSpawnController.setConfigDirectory(FMLPaths.CONFIGDIR.get());
        MobSpawnController.init();
        com.mobspawncontroller.neoforge.behavior.NeoBehaviors.register();
        NetworkBridge.setSender(new NeoForgePacketSender());

        modBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::onServerStarting);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onSpawnPlacementCheck);
        NeoForge.EVENT_BUS.addListener(this::onPositionCheck);
        // Cancelling this event only skips Mob#finalizeSpawn; the mob still spawns, so judge it regardless.
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, true, FinalizeSpawnEvent.class, this::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(this::onLevelTick);

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            MobSpawnControllerNeoForgeClient.init(modBus);
        }
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(MobSpawnController.MOD_ID).versioned("15").optional();
        registrar.playToServer(ServerboundToggleSpawnPayload.TYPE, ServerboundToggleSpawnPayload.STREAM_CODEC,
                (payload, context) -> ServerboundToggleSpawnPayload.handle(payload, (ServerPlayer) context.player()));
        registrar.playToServer(ServerboundRequestRulesPayload.TYPE, ServerboundRequestRulesPayload.STREAM_CODEC,
                (payload, context) -> ServerboundRequestRulesPayload.handle(payload, (ServerPlayer) context.player()));
        registrar.playToServer(ServerboundRequestAttributesPayload.TYPE, ServerboundRequestAttributesPayload.STREAM_CODEC,
                (payload, context) -> ServerboundRequestAttributesPayload.handle(payload, (ServerPlayer) context.player()));
        registrar.playToServer(ServerboundSetAttributesPayload.TYPE, ServerboundSetAttributesPayload.STREAM_CODEC,
                (payload, context) -> ServerboundSetAttributesPayload.handle(payload, (ServerPlayer) context.player()));
        registrar.playToServer(ServerboundSetNaturalSpawnPayload.TYPE, ServerboundSetNaturalSpawnPayload.STREAM_CODEC,
                (payload, context) -> ServerboundSetNaturalSpawnPayload.handle(payload, (ServerPlayer) context.player()));
        registrar.playToServer(ServerboundSetActiveSpawnPayload.TYPE, ServerboundSetActiveSpawnPayload.STREAM_CODEC,
                (payload, context) -> ServerboundSetActiveSpawnPayload.handle(payload, (ServerPlayer) context.player()));
        registrar.playToServer(ServerboundRequestStructuresPayload.TYPE, ServerboundRequestStructuresPayload.STREAM_CODEC,
                (payload, context) -> ServerboundRequestStructuresPayload.handle(payload, (ServerPlayer) context.player()));
        registrar.playToServer(ServerboundRequestLoadoutPayload.TYPE, ServerboundRequestLoadoutPayload.STREAM_CODEC,
                (payload, context) -> ServerboundRequestLoadoutPayload.handle(payload, (ServerPlayer) context.player()));
        registrar.playToServer(ServerboundSetLoadoutPayload.TYPE, ServerboundSetLoadoutPayload.STREAM_CODEC,
                (payload, context) -> ServerboundSetLoadoutPayload.handle(payload, (ServerPlayer) context.player()));
        registrar.playToServer(com.mobspawncontroller.network.BehaviorRequest.TYPE, com.mobspawncontroller.network.BehaviorRequest.STREAM_CODEC,
                (payload, context) -> com.mobspawncontroller.neoforge.behavior.NeoBehaviors.handle(payload, (ServerPlayer)context.player()));
        registrar.playToClient(com.mobspawncontroller.network.BehaviorSync.TYPE, com.mobspawncontroller.network.BehaviorSync.STREAM_CODEC);
        registrar.playToClient(ClientboundSyncRulesPayload.TYPE, ClientboundSyncRulesPayload.STREAM_CODEC);
        registrar.playToClient(ClientboundSyncAttributesPayload.TYPE, ClientboundSyncAttributesPayload.STREAM_CODEC);
        registrar.playToClient(ClientboundSyncStructuresPayload.TYPE, ClientboundSyncStructuresPayload.STREAM_CODEC);
        registrar.playToClient(ClientboundSyncLoadoutPayload.TYPE, ClientboundSyncLoadoutPayload.STREAM_CODEC);
    }

    private void onServerStarting(ServerStartingEvent event) {
        MobSpawnController.serverStarting();
    }

    private void onServerStopping(ServerStoppingEvent event) {
        MobSpawnController.serverStopping();
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        MobSpawnCommand.register(event.getDispatcher());
    }

    private void onSpawnPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        Identifier mobId = BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntityType());
        EntitySpawnReason type = event.getSpawnType();
        Boolean allowed = MobSpawnManager.getAllowed(mobId, type);
        if (allowed != null && !allowed) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    private void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        Identifier mobId = BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntity().getType());
        EntitySpawnReason type = event.getSpawnType();
        Boolean allowed = MobSpawnManager.getAllowed(mobId, type);
        if (allowed != null && !allowed) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    private void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (SpawnInterception.isSpawnChecked(event.getEntity())) {
            return;
        }
        if (!SpawnInterception.checkBeforeFinalize(event.getEntity(), event.getLevel(), event.getSpawnType())) {
            // NeoForge rejects setSpawnCancelled once the mob joined, which happens when finalizeSpawn runs late.
            if (event.getEntity().isAddedToLevel()) {
                event.getEntity().discard();
                event.setCanceled(true);
            } else {
                event.setSpawnCancelled(true);
            }
        }
    }

    private void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            ActiveSpawner.tick(level);
        }
    }

    private static final class NeoForgePacketSender implements NetworkBridge.PacketSender {
        @Override
        public void sendToServer(CustomPacketPayload payload) {
            // Dedicated servers do not send serverbound packets.
        }

        @Override
        public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
            if (player.connection.hasChannel(payload.type())) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }
}

package com.mobspawncontroller.fabric;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.active.ActiveSpawner;
import com.mobspawncontroller.command.MobSpawnCommand;
import com.mobspawncontroller.network.ClientboundSyncAttributesPayload;
import com.mobspawncontroller.network.ClientboundSyncLoadoutPayload;
import com.mobspawncontroller.network.ClientboundSyncRulesPayload;
import com.mobspawncontroller.network.ClientboundSyncStructuresPayload;
import com.mobspawncontroller.network.ServerboundRequestAttributesPayload;
import com.mobspawncontroller.network.ServerboundRequestLoadoutPayload;
import com.mobspawncontroller.network.ServerboundRequestRulesPayload;
import com.mobspawncontroller.network.ServerboundRequestStructuresPayload;
import com.mobspawncontroller.network.ServerboundSetAttributesPayload;
import com.mobspawncontroller.network.ServerboundSetActiveSpawnPayload;
import com.mobspawncontroller.network.ServerboundSetLoadoutPayload;
import com.mobspawncontroller.network.ServerboundSetNaturalSpawnPayload;
import com.mobspawncontroller.network.ServerboundToggleSpawnPayload;
import com.mobspawncontroller.platform.NetworkBridge;
import com.mobspawncontroller.fabric.behavior.FabricBehaviors;
import com.mobspawncontroller.network.BehaviorRequest;
import com.mobspawncontroller.network.BehaviorSync;
import com.mobspawncontroller.platform.ModCompat;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class MobSpawnControllerFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        ModCompat.setModLoadedChecker(FabricLoader.getInstance()::isModLoaded);
        MobSpawnController.setConfigDirectory(FabricLoader.getInstance().getConfigDir());
        MobSpawnController.init();
        com.mobspawncontroller.fabric.scale.FabricMobScale.register();
        FabricBehaviors.register();
        registerPayloads();

        NetworkBridge.setToPlayerSender(MobSpawnControllerFabric::sendToPlayer);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                MobSpawnCommand.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> MobSpawnController.serverStarting());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> MobSpawnController.serverStopping());
        ServerTickEvents.END_WORLD_TICK.register(ActiveSpawner::tick);
    }

    private static void registerPayloads() {
        ServerPlayNetworking.registerGlobalReceiver(FabricBehaviors.REQUEST,(server,player,handler,buf,response)->{
            var request=BehaviorRequest.read(buf);
            server.execute(()->FabricBehaviors.handle(request,player));
        });
        ServerPlayNetworking.registerGlobalReceiver(ServerboundToggleSpawnPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerboundToggleSpawnPayload payload = ServerboundToggleSpawnPayload.read(buf);
                    server.execute(() -> ServerboundToggleSpawnPayload.handle(payload, player));
                });
        ServerPlayNetworking.registerGlobalReceiver(ServerboundRequestRulesPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerboundRequestRulesPayload payload = ServerboundRequestRulesPayload.read(buf);
                    server.execute(() -> ServerboundRequestRulesPayload.handle(payload, player));
                });
        ServerPlayNetworking.registerGlobalReceiver(ServerboundRequestAttributesPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerboundRequestAttributesPayload payload = ServerboundRequestAttributesPayload.read(buf);
                    server.execute(() -> ServerboundRequestAttributesPayload.handle(payload, player));
                });
        ServerPlayNetworking.registerGlobalReceiver(ServerboundSetAttributesPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerboundSetAttributesPayload payload = ServerboundSetAttributesPayload.read(buf);
                    server.execute(() -> ServerboundSetAttributesPayload.handle(payload, player));
                });
        ServerPlayNetworking.registerGlobalReceiver(ServerboundSetNaturalSpawnPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerboundSetNaturalSpawnPayload payload = ServerboundSetNaturalSpawnPayload.read(buf);
                    server.execute(() -> ServerboundSetNaturalSpawnPayload.handle(payload, player));
                });
        ServerPlayNetworking.registerGlobalReceiver(ServerboundSetActiveSpawnPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerboundSetActiveSpawnPayload payload = ServerboundSetActiveSpawnPayload.read(buf);
                    server.execute(() -> ServerboundSetActiveSpawnPayload.handle(payload, player));
                });
        ServerPlayNetworking.registerGlobalReceiver(ServerboundRequestStructuresPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerboundRequestStructuresPayload payload = ServerboundRequestStructuresPayload.read(buf);
                    server.execute(() -> ServerboundRequestStructuresPayload.handle(payload, player));
                });
        ServerPlayNetworking.registerGlobalReceiver(ServerboundRequestLoadoutPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerboundRequestLoadoutPayload payload = ServerboundRequestLoadoutPayload.read(buf);
                    server.execute(() -> ServerboundRequestLoadoutPayload.handle(payload, player));
                });
        ServerPlayNetworking.registerGlobalReceiver(ServerboundSetLoadoutPayload.ID,
                (server, player, handler, buf, responseSender) -> {
                    ServerboundSetLoadoutPayload payload = ServerboundSetLoadoutPayload.read(buf);
                    server.execute(() -> ServerboundSetLoadoutPayload.handle(payload, player));
                });
    }

    private static void sendToPlayer(ServerPlayer player, Object payload) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        if (payload instanceof BehaviorSync sync) {
            if (ServerPlayNetworking.canSend(player,FabricBehaviors.SYNC)) {
                BehaviorSync.write(sync,buf); ServerPlayNetworking.send(player,FabricBehaviors.SYNC,buf);
            }
        } else if (payload instanceof ClientboundSyncRulesPayload rules) {
            if (ServerPlayNetworking.canSend(player,FabricBehaviors.RULES)) {
                ClientboundSyncRulesPayload.writeWithBehavior(rules,buf);
                ServerPlayNetworking.send(player,FabricBehaviors.RULES,buf); return;
            }
            if (!ServerPlayNetworking.canSend(player, ClientboundSyncRulesPayload.ID)) {
                return;
            }
            ClientboundSyncRulesPayload.write(rules, buf);
            ServerPlayNetworking.send(player, ClientboundSyncRulesPayload.ID, buf);
        } else if (payload instanceof ClientboundSyncAttributesPayload attributes) {
            if (!ServerPlayNetworking.canSend(player, ClientboundSyncAttributesPayload.ID)) {
                return;
            }
            ClientboundSyncAttributesPayload.write(attributes, buf);
            ServerPlayNetworking.send(player, ClientboundSyncAttributesPayload.ID, buf);
        } else if (payload instanceof ClientboundSyncStructuresPayload structures) {
            if (!ServerPlayNetworking.canSend(player, ClientboundSyncStructuresPayload.ID)) {
                return;
            }
            ClientboundSyncStructuresPayload.write(structures, buf);
            ServerPlayNetworking.send(player, ClientboundSyncStructuresPayload.ID, buf);
        } else if (payload instanceof ClientboundSyncLoadoutPayload loadout) {
            if (!ServerPlayNetworking.canSend(player, ClientboundSyncLoadoutPayload.ID)) {
                return;
            }
            ClientboundSyncLoadoutPayload.write(loadout, buf);
            ServerPlayNetworking.send(player, ClientboundSyncLoadoutPayload.ID, buf);
        }
    }
}

package com.mobspawncontroller.neoforge;

import com.mobspawncontroller.client.ClientRuleSync;
import com.mobspawncontroller.client.gui.MobSpawnControllerScreen;
import com.mobspawncontroller.network.ServerboundSetNaturalSpawnPayload;
import com.mobspawncontroller.network.ClientboundSyncAttributesPayload;
import com.mobspawncontroller.network.ClientboundSyncLoadoutPayload;
import com.mobspawncontroller.network.ClientboundSyncRulesPayload;
import com.mobspawncontroller.network.ClientboundSyncStructuresPayload;
import com.mobspawncontroller.platform.NetworkBridge;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class MobSpawnControllerNeoForgeClient {

    private static final KeyMapping OPEN_GUI_KEY = new KeyMapping(
            "key.mobspawncontroller.open_gui",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mobspawncontroller", "controls"))
    );

    private MobSpawnControllerNeoForgeClient() {
    }

    public static void init(IEventBus modBus) {
        com.mobspawncontroller.behavior.BehaviorBridge.setEditorChannel(() -> Minecraft.getInstance().getConnection() != null && Minecraft.getInstance().getConnection().hasChannel(com.mobspawncontroller.network.BehaviorRequest.TYPE));
        NetworkBridge.setSender(new NetworkBridge.PacketSender() {
            @Override
            public void sendToServer(CustomPacketPayload payload) {
                ClientPacketDistributor.sendToServer(payload);
            }

            @Override
            public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
                if (player.connection.hasChannel(payload.type())) {
                    PacketDistributor.sendToPlayer(player, payload);
                }
            }
        });
        modBus.addListener(MobSpawnControllerNeoForgeClient::onRegisterKeyMappings);
        modBus.addListener(MobSpawnControllerNeoForgeClient::onRegisterPayloadHandlers);
        NeoForge.EVENT_BUS.addListener(MobSpawnControllerNeoForgeClient::onClientTick);
    }

    private static void onRegisterPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(com.mobspawncontroller.network.BehaviorSync.TYPE, (payload, context) -> ClientRuleSync.handle(payload));
        event.register(ClientboundSyncRulesPayload.TYPE, (payload, context) -> ClientRuleSync.handle(payload));
        event.register(ClientboundSyncAttributesPayload.TYPE, (payload, context) -> ClientRuleSync.handle(payload));
        event.register(ClientboundSyncStructuresPayload.TYPE, (payload, context) -> ClientRuleSync.handle(payload));
        event.register(ClientboundSyncLoadoutPayload.TYPE, (payload, context) -> ClientRuleSync.handle(payload));
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_GUI_KEY);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        while (OPEN_GUI_KEY.consumeClick()) {
            if (mc.screen == null) {
                if (mc.player.connection.hasChannel(ServerboundSetNaturalSpawnPayload.TYPE)) {
                    mc.setScreen(new MobSpawnControllerScreen());
                } else {
                    mc.player.sendOverlayMessage(Component.translatable("gui.mobspawncontroller.incompatible_server"));
                }
            }
        }
    }
}

package com.mobspawncontroller.network;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.attribute.MobAttributeControl;
import com.mobspawncontroller.attribute.MobAttributeDiscovery;
import com.mobspawncontroller.platform.NetworkBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.List;

public record ServerboundRequestAttributesPayload(Identifier mobId) implements CustomPacketPayload {

    public static final Type<ServerboundRequestAttributesPayload> TYPE =
            new Type<>(MobSpawnController.id("request_attributes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundRequestAttributesPayload> STREAM_CODEC =
            StreamCodec.of(ServerboundRequestAttributesPayload::write, ServerboundRequestAttributesPayload::read);

    private static ServerboundRequestAttributesPayload read(RegistryFriendlyByteBuf buf) {
        return new ServerboundRequestAttributesPayload(buf.readIdentifier());
    }

    private static void write(RegistryFriendlyByteBuf buf, ServerboundRequestAttributesPayload payload) {
        buf.writeIdentifier(payload.mobId);
    }

    public static void handle(ServerboundRequestAttributesPayload payload, ServerPlayer player) {
        if (player == null || !player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            return;
        }

        List<MobAttributeControl> controls = MobAttributeDiscovery.discover(player.level(), payload.mobId);
        NetworkBridge.sendToPlayer(player, new ClientboundSyncAttributesPayload(payload.mobId, controls));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

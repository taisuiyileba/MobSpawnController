package com.mobspawncontroller.network;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.command.MobSpawnManager;
import com.mobspawncontroller.loadout.LoadoutParsing;
import com.mobspawncontroller.loadout.LoadoutPreset;
import com.mobspawncontroller.loadout.LoadoutSlotRule;
import com.mobspawncontroller.loadout.MobLoadout;
import com.mobspawncontroller.platform.NetworkBridge;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

public record ServerboundSetLoadoutPayload(Identifier mobId, MobLoadout loadout) implements CustomPacketPayload {

    public static final Type<ServerboundSetLoadoutPayload> TYPE = new Type<>(MobSpawnController.id("set_loadout"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundSetLoadoutPayload> STREAM_CODEC =
            StreamCodec.of(ServerboundSetLoadoutPayload::write, ServerboundSetLoadoutPayload::read);

    private static ServerboundSetLoadoutPayload read(RegistryFriendlyByteBuf buf) {
        return new ServerboundSetLoadoutPayload(buf.readIdentifier(), MobLoadout.read(buf));
    }

    private static void write(RegistryFriendlyByteBuf buf, ServerboundSetLoadoutPayload payload) {
        buf.writeIdentifier(payload.mobId);
        payload.loadout.write(buf);
    }

    public static void handle(ServerboundSetLoadoutPayload payload, ServerPlayer player) {
        if (player == null || !player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return;
        Component error = validate(payload.loadout, player.registryAccess());
        if (error != null) {
            player.sendSystemMessage(Component.translatable("gui.mobspawncontroller.loadout.error.rejected",
                    error).withStyle(ChatFormatting.RED));
        } else {
            MobSpawnManager.setLoadout(payload.mobId, payload.loadout);
            MobSpawnManager.save();
        }
        NetworkBridge.sendToPlayer(player, new ClientboundSyncLoadoutPayload(payload.mobId,
                MobSpawnManager.getLoadout(payload.mobId)));
        NetworkBridge.sendToPlayer(player, ClientboundSyncRulesPayload.current());
    }

    /** The GUI validates too, but the server re-parses so a stale or modified client cannot store broken data. */
    private static Component validate(MobLoadout loadout, HolderLookup.Provider registries) {
        for (LoadoutPreset preset : loadout.presets()) {
            try {
                for (LoadoutSlotRule rule : preset.slots().values()) {
                    if (rule.mode() == LoadoutSlotRule.Mode.SET) LoadoutParsing.parseItem(rule.item(), registries);
                }
                LoadoutParsing.parseNbt(preset.nbt());
            } catch (CommandSyntaxException exception) {
                return Component.literal(preset.name() + ": ").append(LoadoutParsing.describeError(exception));
            }
        }
        return null;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

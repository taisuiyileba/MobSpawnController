package com.mobspawncontroller.network;
import com.mobspawncontroller.MobSpawnController;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
public record BehaviorSync(Identifier mobId, int supportedMask, int restrictedMask) implements CustomPacketPayload {
    public static final Type<BehaviorSync> TYPE = new Type<>(MobSpawnController.id("behavior_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf,BehaviorSync> STREAM_CODEC = StreamCodec.of(BehaviorSync::write,BehaviorSync::read);
    private static BehaviorSync read(RegistryFriendlyByteBuf buf) { return new BehaviorSync(buf.readIdentifier(), buf.readVarInt(), buf.readVarInt()); }
    private static void write(RegistryFriendlyByteBuf buf, BehaviorSync p) { buf.writeIdentifier(p.mobId); buf.writeVarInt(p.supportedMask); buf.writeVarInt(p.restrictedMask); }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

package com.mobspawncontroller.network;
import com.mobspawncontroller.MobSpawnController;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
public record BehaviorRequest(Identifier mobId, boolean write, int restrictedMask) implements CustomPacketPayload {
    public static final Type<BehaviorRequest> TYPE = new Type<>(MobSpawnController.id("behavior_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf,BehaviorRequest> STREAM_CODEC = StreamCodec.of(BehaviorRequest::write,BehaviorRequest::read);
    private static BehaviorRequest read(RegistryFriendlyByteBuf buf) { return new BehaviorRequest(buf.readIdentifier(), buf.readBoolean(), buf.readVarInt()); }
    private static void write(RegistryFriendlyByteBuf buf, BehaviorRequest p) { buf.writeIdentifier(p.mobId); buf.writeBoolean(p.write); buf.writeVarInt(p.restrictedMask); }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

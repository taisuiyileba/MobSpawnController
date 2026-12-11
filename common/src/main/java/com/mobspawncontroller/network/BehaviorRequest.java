package com.mobspawncontroller.network;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import com.mobspawncontroller.MobSpawnController;
import net.minecraft.resources.ResourceLocation;
public record BehaviorRequest(ResourceLocation mobId, boolean write, int restrictedMask) implements CustomPacketPayload {
    public static final Type<BehaviorRequest> TYPE = new Type<>(MobSpawnController.id("behavior_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf,BehaviorRequest> STREAM_CODEC = StreamCodec.of(BehaviorRequest::write,BehaviorRequest::read);
    @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
    public static BehaviorRequest read(RegistryFriendlyByteBuf buf) { return new BehaviorRequest(buf.readResourceLocation(),buf.readBoolean(),buf.readVarInt()); }
    public static void write(RegistryFriendlyByteBuf buf,BehaviorRequest p) { buf.writeResourceLocation(p.mobId); buf.writeBoolean(p.write); buf.writeVarInt(p.restrictedMask); }
}

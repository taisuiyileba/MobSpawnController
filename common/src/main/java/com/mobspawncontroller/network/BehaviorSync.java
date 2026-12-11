package com.mobspawncontroller.network;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import com.mobspawncontroller.MobSpawnController;
import net.minecraft.resources.ResourceLocation;
public record BehaviorSync(ResourceLocation mobId,int supportedMask,int restrictedMask) implements CustomPacketPayload {
    public static final Type<BehaviorSync> TYPE = new Type<>(MobSpawnController.id("behavior_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf,BehaviorSync> STREAM_CODEC = StreamCodec.of(BehaviorSync::write,BehaviorSync::read);
    @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
    public static BehaviorSync read(RegistryFriendlyByteBuf buf) { return new BehaviorSync(buf.readResourceLocation(),buf.readVarInt(),buf.readVarInt()); }
    public static void write(RegistryFriendlyByteBuf buf,BehaviorSync p) { buf.writeResourceLocation(p.mobId); buf.writeVarInt(p.supportedMask); buf.writeVarInt(p.restrictedMask); }
}

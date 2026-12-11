package com.mobspawncontroller.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
public record BehaviorSync(ResourceLocation mobId,int supportedMask,int restrictedMask) {
    public static BehaviorSync read(FriendlyByteBuf buf) { return new BehaviorSync(buf.readResourceLocation(),buf.readVarInt(),buf.readVarInt()); }
    public static void write(BehaviorSync p,FriendlyByteBuf buf) { buf.writeResourceLocation(p.mobId); buf.writeVarInt(p.supportedMask); buf.writeVarInt(p.restrictedMask); }
}

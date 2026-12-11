package com.mobspawncontroller.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
public record BehaviorRequest(ResourceLocation mobId, boolean write, int restrictedMask) {
    public static BehaviorRequest read(FriendlyByteBuf buf) { return new BehaviorRequest(buf.readResourceLocation(),buf.readBoolean(),buf.readVarInt()); }
    public static void write(BehaviorRequest p,FriendlyByteBuf buf) { buf.writeResourceLocation(p.mobId); buf.writeBoolean(p.write); buf.writeVarInt(p.restrictedMask); }
}

package com.mobspawncontroller.fabric;
import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.network.ClientboundSyncRulesPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** New discriminator so the old rules packet never changes on the wire. */
public record BehaviorRules(ClientboundSyncRulesPayload rules) implements CustomPacketPayload {
    public static final Type<BehaviorRules> TYPE = new Type<>(MobSpawnController.id("rules_with_behavior"));
    public static final StreamCodec<RegistryFriendlyByteBuf,BehaviorRules> CODEC =
        ClientboundSyncRulesPayload.BEHAVIOR_CODEC.map(BehaviorRules::new,BehaviorRules::rules);
    public Type<BehaviorRules> type(){return TYPE;}
}

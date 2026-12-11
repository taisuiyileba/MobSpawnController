package com.mobspawncontroller.network;

import com.mobspawncontroller.MobSpawnController;
import com.mobspawncontroller.attribute.MobAttributeControl;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public record ClientboundSyncAttributesPayload(Identifier mobId, List<MobAttributeControl> controls)
        implements CustomPacketPayload {

    public static final Type<ClientboundSyncAttributesPayload> TYPE =
            new Type<>(MobSpawnController.id("sync_attributes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundSyncAttributesPayload> STREAM_CODEC =
            StreamCodec.of(ClientboundSyncAttributesPayload::write, ClientboundSyncAttributesPayload::read);

    private static ClientboundSyncAttributesPayload read(RegistryFriendlyByteBuf buf) {
        Identifier mobId = buf.readIdentifier();
        int size = buf.readVarInt();
        List<MobAttributeControl> controls = new ArrayList<>(size);
        MobAttributeControl.ControlType[] types = MobAttributeControl.ControlType.values();
        for (int i = 0; i < size; i++) {
            Identifier id = buf.readIdentifier();
            String descriptionKey = buf.readUtf(256);
            String source = buf.readUtf(64);
            int typeOrdinal = buf.readVarInt();
            MobAttributeControl.ControlType type = typeOrdinal >= 0 && typeOrdinal < types.length
                    ? types[typeOrdinal] : MobAttributeControl.ControlType.NUMBER;
            double value = buf.readDouble();
            double defaultValue = buf.readDouble();
            double minValue = buf.readDouble();
            double maxValue = buf.readDouble();
            boolean overridden = buf.readBoolean();
            controls.add(new MobAttributeControl(id, descriptionKey, source, type, value, defaultValue,
                    minValue, maxValue, overridden));
        }
        return new ClientboundSyncAttributesPayload(mobId, controls);
    }

    private static void write(RegistryFriendlyByteBuf buf, ClientboundSyncAttributesPayload payload) {
        buf.writeIdentifier(payload.mobId);
        buf.writeVarInt(payload.controls.size());
        for (MobAttributeControl control : payload.controls) {
            buf.writeIdentifier(control.id());
            buf.writeUtf(control.descriptionKey(), 256);
            buf.writeUtf(control.source(), 64);
            buf.writeVarInt(control.type().ordinal());
            buf.writeDouble(control.value());
            buf.writeDouble(control.defaultValue());
            buf.writeDouble(control.minValue());
            buf.writeDouble(control.maxValue());
            buf.writeBoolean(control.overridden());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

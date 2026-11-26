package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** One spare hand goes for something. */
public record SpareClawPayload(int wielder, int hand, int target) implements CustomPacketPayload {
    public static final Type<SpareClawPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "spare_claw"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpareClawPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeByte(payload.hand());
                buf.writeVarInt(payload.target());
            },
            buf -> new SpareClawPayload(buf.readVarInt(), buf.readByte(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

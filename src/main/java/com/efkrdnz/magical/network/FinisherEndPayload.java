package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The body in a finisher has died now, or been {@code spared}: something bought its death back. */
public record FinisherEndPayload(int victim, boolean spared) implements CustomPacketPayload {
    public static final Type<FinisherEndPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "finisher_end"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FinisherEndPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.victim());
                buf.writeBoolean(payload.spared());
            },
            buf -> new FinisherEndPayload(buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

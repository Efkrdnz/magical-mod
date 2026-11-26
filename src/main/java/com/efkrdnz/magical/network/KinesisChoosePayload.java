package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The Hold a wielder turned the wheel to: an ordinal of {@code KinesisHold}. */
public record KinesisChoosePayload(int hold) implements CustomPacketPayload {
    public static final Type<KinesisChoosePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "kinesis_choose"));

    public static final StreamCodec<RegistryFriendlyByteBuf, KinesisChoosePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(payload.hold()),
            buf -> new KinesisChoosePayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

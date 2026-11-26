package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The stance a wielder turned the wheel of empty hands to: an ordinal of {@code HandStance}. */
public record KinesisStancePayload(int stance) implements CustomPacketPayload {
    public static final Type<KinesisStancePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "kinesis_stance"));

    public static final StreamCodec<RegistryFriendlyByteBuf, KinesisStancePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(payload.stance()),
            buf -> new KinesisStancePayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** A gesture made with a Telekinesis hand that is holding: an ordinal of {@code KinesisGesture}. */
public record KinesisGesturePayload(int gesture) implements CustomPacketPayload {
    public static final Type<KinesisGesturePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "kinesis_gesture"));

    public static final StreamCodec<RegistryFriendlyByteBuf, KinesisGesturePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(payload.gesture()),
            buf -> new KinesisGesturePayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

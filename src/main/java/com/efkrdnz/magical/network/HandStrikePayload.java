package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * A wielder's hands ({@code HandPair} mask) have begun a blow ({@code Strike} by ordinal; NONE ends one),
 * of this rung and tuned size, {@code ticks} long in all.
 */
public record HandStrikePayload(int wielder, int hands, int strike, int rung, float size, int ticks) implements CustomPacketPayload {
    public static final Type<HandStrikePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "hand_strike"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HandStrikePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeByte(payload.hands());
                buf.writeByte(payload.strike());
                buf.writeByte(payload.rung());
                buf.writeFloat(payload.size());
                buf.writeVarInt(payload.ticks());
            },
            buf -> new HandStrikePayload(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readFloat(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

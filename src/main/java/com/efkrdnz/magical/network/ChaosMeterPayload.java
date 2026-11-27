package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The Chaos meter of this player's Brawl, 0 to 100, whether they are in Mayhem, and whether they have the meter at
 * all (the hands and the Authority of Chaos both); sent to them alone, when it changes.
 */
public record ChaosMeterPayload(float chaos, boolean raging, boolean bonded) implements CustomPacketPayload {
    public static final Type<ChaosMeterPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "chaos_meter"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChaosMeterPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeFloat(payload.chaos());
                buf.writeBoolean(payload.raging());
                buf.writeBoolean(payload.bonded());
            },
            buf -> new ChaosMeterPayload(buf.readFloat(), buf.readBoolean(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

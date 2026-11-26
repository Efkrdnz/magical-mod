package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** How many spare hands stand behind a wielder. */
public record SpareHandsPayload(int wielder, int count) implements CustomPacketPayload {
    public static final Type<SpareHandsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "spare_hands"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpareHandsPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeByte(payload.count());
            },
            buf -> new SpareHandsPayload(buf.readVarInt(), buf.readByte()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

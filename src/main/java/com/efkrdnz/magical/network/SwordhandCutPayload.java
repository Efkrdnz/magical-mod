package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** What this hand of somebody's has just begun ({@code Cut}), and for how many ticks; {@code drawn} is how far a bow was. */
public record SwordhandCutPayload(int wielder, int hand, int cut, int total, float drawn) implements CustomPacketPayload {
    public static final Type<SwordhandCutPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "swordhand_cut"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwordhandCutPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeByte(payload.hand());
                buf.writeByte(payload.cut());
                buf.writeVarInt(payload.total());
                buf.writeFloat(payload.drawn());
            },
            buf -> new SwordhandCutPayload(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readVarInt(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

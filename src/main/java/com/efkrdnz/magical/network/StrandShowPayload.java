package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Something has happened to one string of somebody's, so far along it from the finger. */
public record StrandShowPayload(int wielder, int strand, Kind kind, float share) implements CustomPacketPayload {
    /** Sent by ordinal. */
    public enum Kind {
        /** Struck, and it held. */
        PLUCKED,
        /** It is cut. */
        CUT,
        /** Something has gone through it and come out in two. */
        CUTS
    }

    private static final Kind[] KINDS = Kind.values();

    public static final Type<StrandShowPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "strand_show"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StrandShowPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeVarInt(payload.strand());
                buf.writeByte(payload.kind().ordinal());
                buf.writeFloat(payload.share());
            },
            buf -> new StrandShowPayload(buf.readVarInt(), buf.readVarInt(), KINDS[Math.floorMod(buf.readByte(), KINDS.length)], buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

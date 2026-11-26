package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * A sound to be seen. A shell runs out from {@code from} to {@code reach}; a front runs that far along {@code way},
 * {@code wide} at its end; a ray is at once from one end to the other.
 *
 * @param hand whose hand it is, for shells that cross; 0 for one that does not
 * @param note how high, 0 to 24
 */
public record ResoundShowPayload(Kind kind, int wielder, int hand, Vec3 from, Vec3 way, float reach, float wide, float speed, int note, int rgb)
        implements CustomPacketPayload {
    /** Sent by ordinal: add at the end. */
    public enum Kind {
        SHELL, FRONT, RAY;

        private static final Kind[] VALUES = values();

        static Kind byOrdinal(int ordinal) {
            return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : SHELL;
        }
    }

    public static final Type<ResoundShowPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "resound_show"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ResoundShowPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeByte(payload.kind().ordinal());
                buf.writeVarInt(payload.wielder());
                buf.writeByte(payload.hand());
                buf.writeVec3(payload.from());
                buf.writeVec3(payload.way());
                buf.writeFloat(payload.reach());
                buf.writeFloat(payload.wide());
                buf.writeFloat(payload.speed());
                buf.writeByte(payload.note());
                buf.writeInt(payload.rgb());
            },
            buf -> new ResoundShowPayload(Kind.byOrdinal(buf.readByte()), buf.readVarInt(), buf.readByte(), buf.readVec3(), buf.readVec3(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

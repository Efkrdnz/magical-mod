package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Where a player and their body stand with each other: a {@link Stage}, the entity that is the body (-1 for none) and
 * the ticks the stage has left.
 */
public record SpiritPayload(int player, UUID id, int stage, int body, int ticks) implements CustomPacketPayload {
    /** Sent by ordinal. */
    public enum Stage {
        /** In their body. */
        NONE,
        /** Their hands are at it. */
        DRAWING,
        OUT,
        /** Just back in it. */
        HOME;

        private static final Stage[] VALUES = values();

        public static Stage byOrdinal(int ordinal) {
            return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : NONE;
        }
    }

    public static final Type<SpiritPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "spirit"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpiritPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.player());
                buf.writeUUID(payload.id());
                buf.writeByte(payload.stage());
                buf.writeVarInt(payload.body() + 1);
                buf.writeVarInt(payload.ticks());
            },
            buf -> new SpiritPayload(buf.readVarInt(), buf.readUUID(), buf.readByte(), buf.readVarInt() - 1, buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

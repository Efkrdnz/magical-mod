package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The effect spawner screen's Place: the effect, the block, and the values. Re-checked and clamped on the server. */
public record PlaceEffectPayload(int kind, BlockPos pos, float[] values) implements CustomPacketPayload {
    /** More values than any effect has fields; a longer list is refused rather than read. */
    private static final int MAX_VALUES = 8;

    public static final Type<PlaceEffectPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "place_effect"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlaceEffectPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> write(buf, payload.kind(), payload.pos(), payload.values()),
            buf -> {
                int kind = buf.readVarInt();
                BlockPos pos = buf.readBlockPos();
                return new PlaceEffectPayload(kind, pos, readValues(buf));
            });

    static void write(RegistryFriendlyByteBuf buf, int kind, BlockPos pos, float[] values) {
        buf.writeVarInt(kind);
        buf.writeBlockPos(pos);
        buf.writeVarInt(values.length);
        for (float value : values) {
            buf.writeFloat(value);
        }
    }

    static float[] readValues(RegistryFriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_VALUES) {
            throw new DecoderException("effect spawner: " + count + " values");
        }
        float[] values = new float[count];
        for (int i = 0; i < count; i++) {
            values[i] = buf.readFloat();
        }
        return values;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

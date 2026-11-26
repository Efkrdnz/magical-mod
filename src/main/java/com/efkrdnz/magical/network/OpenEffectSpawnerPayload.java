package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Opens the effect spawner's screen: which effect ({@code EffectSpawnKind} ordinal), the block it
 * goes on, and the values the spawner last placed with.
 */
public record OpenEffectSpawnerPayload(int kind, BlockPos pos, float[] values) implements CustomPacketPayload {
    public static final Type<OpenEffectSpawnerPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "open_effect_spawner"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenEffectSpawnerPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> PlaceEffectPayload.write(buf, payload.kind(), payload.pos(), payload.values()),
            buf -> {
                int kind = buf.readVarInt();
                BlockPos pos = buf.readBlockPos();
                return new OpenEffectSpawnerPayload(kind, pos, PlaceEffectPayload.readValues(buf));
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

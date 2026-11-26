package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** A fist comes out of a crack it did not go into: where, which way, which hand ({@code HandPair}) and how big. */
public record RendFistPayload(Vec3 at, Vec3 way, int hand, float size) implements CustomPacketPayload {
    public static final Type<RendFistPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "rend_fist"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RendFistPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVec3(payload.at());
                buf.writeVec3(payload.way());
                buf.writeByte(payload.hand());
                buf.writeFloat(payload.size());
            },
            buf -> new RendFistPayload(buf.readVec3(), buf.readVec3(), buf.readByte(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

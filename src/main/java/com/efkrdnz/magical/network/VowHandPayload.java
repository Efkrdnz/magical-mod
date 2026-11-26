package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** A hand of somebody who is not there answers a blow: where, which way its palm is turned and which hand it is. */
public record VowHandPayload(Vec3 at, Vec3 way, int hand) implements CustomPacketPayload {
    public static final Type<VowHandPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "vow_hand"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VowHandPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVec3(payload.at());
                buf.writeVec3(payload.way());
                buf.writeByte(payload.hand());
            },
            buf -> new VowHandPayload(buf.readVec3(), buf.readVec3(), buf.readByte()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

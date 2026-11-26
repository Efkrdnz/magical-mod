package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** What these hands of somebody's have just begun ({@code PuppetAct}); {@code finger} is the one that throws. */
public record PuppetActPayload(int wielder, int hands, int act, int finger) implements CustomPacketPayload {
    public static final Type<PuppetActPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "puppet_act"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PuppetActPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeByte(payload.hands());
                buf.writeByte(payload.act());
                buf.writeByte(payload.finger());
            },
            buf -> new PuppetActPayload(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readByte()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

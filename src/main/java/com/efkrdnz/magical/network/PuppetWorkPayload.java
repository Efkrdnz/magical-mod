package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * A body worked on somebody's strings: which hand, and what it is about ({@code state} 0 for no more, 1 walked, 2
 * hanging slack, 3 jerked), and where it is walked to, which a player who is the puppet walks to on their own client.
 */
public record PuppetWorkPayload(int wielder, int body, int side, int state, float x, float y, float z) implements CustomPacketPayload {
    public static final Type<PuppetWorkPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "puppet_work"));

    public static final int ENDED = 0;
    public static final int WORKED = 1;
    public static final int HANGING = 2;
    public static final int JERKED = 3;

    public static final StreamCodec<RegistryFriendlyByteBuf, PuppetWorkPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeVarInt(payload.body());
                buf.writeByte(payload.side());
                buf.writeByte(payload.state());
                buf.writeFloat(payload.x());
                buf.writeFloat(payload.y());
                buf.writeFloat(payload.z());
            },
            buf -> new PuppetWorkPayload(buf.readVarInt(), buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

    public static PuppetWorkPayload ended(int wielder, int body) {
        return new PuppetWorkPayload(wielder, body, 0, ENDED, 0.0F, 0.0F, 0.0F);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

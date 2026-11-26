package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * What these hands of somebody's have just begun ({@code SoundGesture}); {@code plays} for one held up until its next
 * note, {@code charge} for what is in a clap.
 */
public record ResoundHandPayload(int wielder, int hands, int gesture, int total, boolean plays, float charge) implements CustomPacketPayload {
    public static final Type<ResoundHandPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "resound_hand"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ResoundHandPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeByte(payload.hands());
                buf.writeByte(payload.gesture());
                buf.writeVarInt(payload.total());
                buf.writeBoolean(payload.plays());
                buf.writeFloat(payload.charge());
            },
            buf -> new ResoundHandPayload(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readVarInt(), buf.readBoolean(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

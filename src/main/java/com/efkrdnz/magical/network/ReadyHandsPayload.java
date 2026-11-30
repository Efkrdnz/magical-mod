package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * How one wielder's two ghost hands stand, for everyone who can see them: out or not, in which stance
 * ({@code HandStance} by ordinal) and which of its modes ({@code StanceMode} by ordinal, -1 for a stance of
 * one), each hand's clock in game time, and the projectile each palm holds (-1 for none).
 */
public record ReadyHandsPayload(int wielder, boolean out, int stance, int mode, HandPair.Hand left, HandPair.Hand right, int leftHeld,
        int rightHeld) implements CustomPacketPayload {
    public static final Type<ReadyHandsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "ready_hands"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ReadyHandsPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeBoolean(payload.out());
                buf.writeByte(payload.stance());
                buf.writeByte(payload.mode());
                write(buf, payload.left());
                write(buf, payload.right());
                buf.writeInt(payload.leftHeld());
                buf.writeInt(payload.rightHeld());
            },
            buf -> new ReadyHandsPayload(buf.readVarInt(), buf.readBoolean(), buf.readByte(), buf.readByte(), read(buf), read(buf),
                    buf.readInt(), buf.readInt()));

    private static void write(RegistryFriendlyByteBuf buf, HandPair.Hand hand) {
        buf.writeLong(hand.until());
        buf.writeBoolean(hand.broken());
    }

    private static HandPair.Hand read(RegistryFriendlyByteBuf buf) {
        return new HandPair.Hand(buf.readLong(), buf.readBoolean());
    }

    public HandPair pair() {
        return new HandPair(left, right);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

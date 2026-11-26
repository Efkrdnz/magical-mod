package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** A guarding hand has gone out to meet something: which ({@code HandPair} mask), how ({@code GuardRule.Answer} by ordinal) and where. */
public record HandAnswerPayload(int wielder, int hands, int answer, Vec3 at) implements CustomPacketPayload {
    public static final Type<HandAnswerPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "hand_answer"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HandAnswerPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeByte(payload.hands());
                buf.writeByte(payload.answer());
                buf.writeVec3(payload.at());
            },
            buf -> new HandAnswerPayload(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readVec3()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

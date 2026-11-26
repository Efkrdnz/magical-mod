package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * One wielder's Telekinesis hand, for everyone who can see them: what it is doing
 * ({@code KinesisHand.Phase} by ordinal, 0 is the end of it), the Hold chosen ({@code KinesisHold} by
 * ordinal, which is how the fingers are set), which of the two hands it is ({@code HandPair} mask), the
 * bodies it holds, and the ground in it if its radius is not zero. Nothing here moves anything; it is
 * what the ghost hands are drawn from.
 */
public record KinesisHandPayload(int caster, int phase, int rung, int hold, int phaseAge, int hands, List<Integer> held, float massRadius,
        Vec3 mass) implements CustomPacketPayload {
    public static final Type<KinesisHandPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "kinesis_hand"));
    /** The most bodies any rung holds. */
    private static final int MAX_HELD = 24;

    public KinesisHandPayload {
        held = List.copyOf(held);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, KinesisHandPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.caster());
                buf.writeByte(payload.phase());
                buf.writeByte(payload.rung());
                buf.writeByte(payload.hold());
                buf.writeVarInt(payload.phaseAge());
                buf.writeByte(payload.hands());
                int n = Math.min(MAX_HELD, payload.held().size());
                buf.writeByte(n);
                for (int i = 0; i < n; i++) {
                    buf.writeVarInt(payload.held().get(i));
                }
                buf.writeFloat(payload.massRadius());
                if (payload.massRadius() > 0.0F) {
                    buf.writeVec3(payload.mass());
                }
            },
            buf -> {
                int caster = buf.readVarInt();
                int phase = buf.readByte();
                int rung = buf.readByte();
                int hold = buf.readByte();
                int age = buf.readVarInt();
                int hands = buf.readByte();
                int n = Math.min(MAX_HELD, buf.readByte());
                List<Integer> held = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    held.add(buf.readVarInt());
                }
                float radius = buf.readFloat();
                Vec3 mass = radius > 0.0F ? buf.readVec3() : Vec3.ZERO;
                return new KinesisHandPayload(caster, phase, rung, hold, age, hands, held, radius, mass);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

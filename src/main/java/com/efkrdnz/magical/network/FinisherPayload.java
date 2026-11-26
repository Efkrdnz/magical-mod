package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * A killing blow has become a finisher: whose hands ({@code HandPair} mask, {@code Grip} by ordinal) have
 * which bodies, told from the left. The client picks the finisher by {@code seed}.
 */
public record FinisherPayload(int wielder, int hands, int grip, int seed, List<Body> bodies) implements CustomPacketPayload {
    /** More than one finisher ever has. */
    private static final int MOST = 64;

    public static final Type<FinisherPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "finisher"));

    /**
     * One of them, at which {@code FinishPlace.Spot} ({@code angle}, {@code distance}) it is held. One that is
     * {@code dead} is dead already and waits for nobody; one that a wire went through says where, and what plane that was.
     */
    public record Body(int victim, float angle, float distance, boolean dead, Optional<Plane> plane) {
        public Body(int victim, float angle, float distance, boolean dead) {
            this(victim, angle, distance, dead, Optional.empty());
        }


        private static final StreamCodec<RegistryFriendlyByteBuf, Body> CODEC = StreamCodec.of(
                (buf, body) -> {
                    buf.writeVarInt(body.victim());
                    buf.writeFloat(body.angle());
                    buf.writeFloat(body.distance());
                    buf.writeBoolean(body.dead());
                    Plane.OPTIONAL.encode(buf, body.plane());
                },
                buf -> new Body(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readBoolean(), Plane.OPTIONAL.decode(buf)));
    }

    /** The point off the body's feet, and neither of them turned with it. */
    public record Plane(Vec3 point, Vec3 normal) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Plane> CODEC = StreamCodec.of(
                (buf, plane) -> {
                    buf.writeVec3(plane.point());
                    buf.writeVec3(plane.normal());
                },
                buf -> new Plane(buf.readVec3(), buf.readVec3()));
        private static final StreamCodec<RegistryFriendlyByteBuf, Optional<Plane>> OPTIONAL = ByteBufCodecs.optional(CODEC);
    }

    private static final StreamCodec<RegistryFriendlyByteBuf, List<Body>> BODIES = Body.CODEC.apply(ByteBufCodecs.list(MOST));

    public static final StreamCodec<RegistryFriendlyByteBuf, FinisherPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                buf.writeByte(payload.hands());
                buf.writeByte(payload.grip());
                buf.writeInt(payload.seed());
                BODIES.encode(buf, payload.bodies());
            },
            buf -> new FinisherPayload(buf.readVarInt(), buf.readByte(), buf.readByte(), buf.readInt(), BODIES.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

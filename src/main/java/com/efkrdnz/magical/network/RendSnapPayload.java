package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** These are somewhere else now, at once: a client slides whatever is moved less than 64 blocks across all that lies between. */
public record RendSnapPayload(List<Snap> snaps) implements CustomPacketPayload {
    public static final Type<RendSnapPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "rend_snap"));
    private static final int MOST = 512;

    public record Snap(int entity, Vec3 at) {}

    public static final StreamCodec<RegistryFriendlyByteBuf, RendSnapPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.snaps().size());
                for (Snap snap : payload.snaps()) {
                    buf.writeVarInt(snap.entity());
                    buf.writeVec3(snap.at());
                }
            },
            buf -> {
                int size = Math.min(MOST, buf.readVarInt());
                List<Snap> snaps = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    snaps.add(new Snap(buf.readVarInt(), buf.readVec3()));
                }
                return new RendSnapPayload(snaps);
            });

    /** To everybody who sees the first of them, which is everybody who sees any. */
    public static void send(Collection<? extends Entity> moved) {
        Entity first = moved.stream().findFirst().orElse(null);
        if (first != null) {
            PacketDistributor.sendToPlayersTrackingEntity(first,
                    new RendSnapPayload(moved.stream().limit(MOST).map(one -> new Snap(one.getId(), one.position())).toList()));
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

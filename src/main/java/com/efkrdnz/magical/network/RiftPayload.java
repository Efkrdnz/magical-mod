package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Every body in a rift in one level, wholesale: an entity id and the entity id of the rift's wielder,
 * which names the plane. A client draws a body only if it is of the world or of its own player's rift.
 */
public record RiftPayload(List<Member> members) implements CustomPacketPayload {
    public static final Type<RiftPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "rift"));
    private static final int MOST = 1024;

    public record Member(int entity, int plane) {}

    public static final StreamCodec<RegistryFriendlyByteBuf, RiftPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(Math.min(MOST, payload.members().size()));
                for (int i = 0; i < Math.min(MOST, payload.members().size()); i++) {
                    buf.writeVarInt(payload.members().get(i).entity());
                    buf.writeVarInt(payload.members().get(i).plane());
                }
            },
            buf -> {
                int size = Math.min(MOST, buf.readVarInt());
                List<Member> members = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    members.add(new Member(buf.readVarInt(), buf.readVarInt()));
                }
                return new RiftPayload(members);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

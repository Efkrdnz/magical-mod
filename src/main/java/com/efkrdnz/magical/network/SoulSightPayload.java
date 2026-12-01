package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Soul Sight, to the one who has it: whether it is open, and every soul in reach with what it weighs
 * (0..1, the same number Weigh comes down by), so the client draws each in its colour through walls.
 */
public record SoulSightPayload(boolean open, List<Soul> souls) implements CustomPacketPayload {
    public static final Type<SoulSightPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "soul_sight"));
    public static final int MOST = 128;

    public record Soul(int entity, float weight) {}

    public static final StreamCodec<RegistryFriendlyByteBuf, SoulSightPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBoolean(payload.open());
                int size = Math.min(MOST, payload.souls().size());
                buf.writeVarInt(size);
                for (int i = 0; i < size; i++) {
                    buf.writeVarInt(payload.souls().get(i).entity());
                    buf.writeByte(Math.round(Math.max(0.0F, Math.min(1.0F, payload.souls().get(i).weight())) * 255.0F));
                }
            },
            buf -> {
                boolean open = buf.readBoolean();
                int size = Math.min(MOST, buf.readVarInt());
                List<Soul> souls = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    souls.add(new Soul(buf.readVarInt(), (buf.readByte() & 0xFF) / 255.0F));
                }
                return new SoulSightPayload(open, souls);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

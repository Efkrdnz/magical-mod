package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** At the table: fill one slot of the battery in this cell of the item in this slot of the inventory. */
public record PourPayload(int slot, int cell) implements CustomPacketPayload {
    public static final Type<PourPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "inscription_pour"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PourPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.slot());
                buf.writeVarInt(payload.cell());
            },
            buf -> new PourPayload(buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<PourPayload> type() {
        return TYPE;
    }
}

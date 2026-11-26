package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** What is in somebody's hands of Swordhand; {@code out} are those whose weapon has been thrown and is not back yet. */
public record SwordhandArmsPayload(int wielder, ItemStack left, ItemStack right, int out, int rung, float size) implements CustomPacketPayload {
    public static final Type<SwordhandArmsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "swordhand_arms"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwordhandArmsPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.wielder());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.left());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.right());
                buf.writeByte(payload.out());
                buf.writeByte(payload.rung());
                buf.writeFloat(payload.size());
            },
            buf -> new SwordhandArmsPayload(buf.readVarInt(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    buf.readByte(), buf.readByte(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

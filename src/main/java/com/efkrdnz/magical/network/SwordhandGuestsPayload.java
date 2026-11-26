package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The swords that stand behind somebody's back and are not theirs. */
public record SwordhandGuestsPayload(int wielder, List<ItemStack> standing) implements CustomPacketPayload {
    public static final Type<SwordhandGuestsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "swordhand_guests"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwordhandGuestsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SwordhandGuestsPayload::wielder,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(8)), SwordhandGuestsPayload::standing,
            SwordhandGuestsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

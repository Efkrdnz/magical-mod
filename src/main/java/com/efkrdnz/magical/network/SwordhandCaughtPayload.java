package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** This wielder has a blade between their palms, and the hand it came from is seen empty for so many ticks. Empty for a bare blow. */
public record SwordhandCaughtPayload(int wielder, int from, ItemStack blade, int ticks) implements CustomPacketPayload {
    /** In place of the ticks: the hand has its weapon again. */
    public static final int GIVEN_BACK = -1;
    public static final Type<SwordhandCaughtPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "swordhand_caught"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwordhandCaughtPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SwordhandCaughtPayload::wielder,
            ByteBufCodecs.VAR_INT, SwordhandCaughtPayload::from,
            ItemStack.OPTIONAL_STREAM_CODEC, SwordhandCaughtPayload::blade,
            ByteBufCodecs.VAR_INT, SwordhandCaughtPayload::ticks,
            SwordhandCaughtPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

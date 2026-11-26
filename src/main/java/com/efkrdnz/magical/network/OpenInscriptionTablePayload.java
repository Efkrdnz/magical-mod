package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: open the Inscription Table, with a preset or a plate laid out on it if one is named, and whether engraving costs. */
public record OpenInscriptionTablePayload(String laid, boolean costs) implements CustomPacketPayload {
    private static final int MAX_LAID = 32;

    public static final Type<OpenInscriptionTablePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "open_inscription_table"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenInscriptionTablePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(MAX_LAID), OpenInscriptionTablePayload::laid,
            ByteBufCodecs.BOOL, OpenInscriptionTablePayload::costs, OpenInscriptionTablePayload::new);

    public OpenInscriptionTablePayload {
        laid = laid.length() > MAX_LAID ? "" : laid;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

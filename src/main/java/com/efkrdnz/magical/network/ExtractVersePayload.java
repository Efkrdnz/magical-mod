package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.incantation.SetIncantationPayloadCaps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * The Grimoire asking for a verse's free copies back as items: one, or all of them. The server
 * recounts what is free ({@code VerseLibraryService.extract}) and gives nothing it cannot spare.
 */
public record ExtractVersePayload(String id, boolean all) implements CustomPacketPayload {

    public static final Type<ExtractVersePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "extract_verse"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ExtractVersePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(SetIncantationPayloadCaps.MAX_ID_LENGTH),
                    ExtractVersePayload::id,
                    ByteBufCodecs.BOOL,
                    ExtractVersePayload::all,
                    ExtractVersePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

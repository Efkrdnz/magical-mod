package com.efkrdnz.magical.network;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.inscription.core.DesignText;
import com.efkrdnz.magical.inscription.examples.ExampleShelf;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: the shipped inscription examples, as their key and share text, on joining and after a reload. */
public record InscriptionExamplesPayload(List<String> keys, List<String> texts) implements CustomPacketPayload {
    /** Well under the megabyte a clientbound custom payload may be. */
    public static final int MAX_BYTES = 768 * 1024;

    public static final Type<InscriptionExamplesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "inscription_examples"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InscriptionExamplesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(ExampleShelf.MAX_KEY).apply(ByteBufCodecs.list(ExampleShelf.MAX)), InscriptionExamplesPayload::keys,
            ByteBufCodecs.stringUtf8(DesignText.MAX_CHARS).apply(ByteBufCodecs.list(ExampleShelf.MAX)), InscriptionExamplesPayload::texts,
            InscriptionExamplesPayload::new);

    public InscriptionExamplesPayload {
        int count = Math.min(Math.min(keys.size(), texts.size()), ExampleShelf.MAX);
        keys = List.copyOf(keys.subList(0, count));
        texts = List.copyOf(texts.subList(0, count));
    }

    /**
     * The shelf as one payload, leaving out whatever would take it past {@link #MAX_BYTES}: a client
     * refuses a custom payload over a megabyte, and a refused one would end every join.
     */
    public static InscriptionExamplesPayload of(List<ExampleShelf.Shelved> shelf) {
        List<String> keys = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        int bytes = 0;
        for (ExampleShelf.Shelved shelved : shelf) {
            int size = utf8(shelved.key()) + utf8(shelved.text()) + 6;
            if (bytes + size > MAX_BYTES) {
                MagicalMod.LOGGER.warn("{} inscription example(s) are too many to send and were left out", shelf.size() - keys.size());
                break;
            }
            bytes += size;
            keys.add(shelved.key());
            texts.add(shelved.text());
        }
        return new InscriptionExamplesPayload(keys, texts);
    }

    static int utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

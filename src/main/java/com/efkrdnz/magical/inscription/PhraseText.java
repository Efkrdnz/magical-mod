package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Phrase;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** A phrase of the core, in the reader's language. */
public final class PhraseText {
    private PhraseText() {
    }

    public static MutableComponent of(Phrase phrase) {
        Object[] args = phrase.args().stream().map(arg -> arg instanceof Phrase inner ? of(inner) : arg).toArray();
        return Component.translatable(phrase.key(), args);
    }
}

package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.inscription.core.RuneFit;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/** What laying a design on a forged weapon did to its runes, in one line, or nothing when it did nothing. */
final class RuneFitWords {
    private static final String KEY = "screen.magical.inscription.";

    private RuneFitWords() {
    }

    static String say(RuneFit fit) {
        if (!fit.changed()) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        if (!fit.leftOut().isEmpty()) {
            parts.add(Component.translatable(KEY + "runes.left_out", names(fit.leftOut())).getString());
        }
        if (!fit.laidAside().isEmpty()) {
            parts.add(Component.translatable(KEY + "runes.laid_aside", names(fit.laidAside())).getString());
        }
        if (!fit.lost().isEmpty()) {
            parts.add(Component.translatable(KEY + "runes.lost", names(fit.lost())).getString());
        }
        return String.join(" ", parts);
    }

    /** Whether what it says is a warning rather than a plain account. */
    static boolean warns(RuneFit fit) {
        return !fit.lost().isEmpty();
    }

    private static String names(List<String> ids) {
        List<String> names = new ArrayList<>();
        for (String id : ids) {
            names.add(Component.translatable("forge.magical.glyph." + id).getString());
        }
        return String.join(", ", names);
    }
}

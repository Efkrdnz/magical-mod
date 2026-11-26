package com.efkrdnz.magical.magic.incantation;

import java.util.ArrayList;
import java.util.List;

/** Breaks a verse's one-line description into tooltip lines; a tooltip does not wrap on its own. */
public final class VerseTooltip {

    /** Characters per tooltip line, about the width of a vanilla enchanted-book tooltip. */
    public static final int WIDTH = 40;

    private VerseTooltip() {
    }

    public static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        if (text == null) {
            return lines;
        }
        StringBuilder line = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (line.length() > 0 && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) {
                line.append(' ');
            }
            line.append(word);
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }
}

package com.efkrdnz.magical.client.screen.inscription;

import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import org.lwjgl.glfw.GLFW;

/** The tools of the table: an empty hand, the thirteen marks and the pen, with the keys that pick them. */
final class TableTools {
    private static final int[] KEYS = {GLFW.GLFW_KEY_GRAVE_ACCENT, GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4,
            GLFW.GLFW_KEY_5, GLFW.GLFW_KEY_6, GLFW.GLFW_KEY_7, GLFW.GLFW_KEY_8, GLFW.GLFW_KEY_9, GLFW.GLFW_KEY_0, GLFW.GLFW_KEY_MINUS,
            GLFW.GLFW_KEY_EQUAL, GLFW.GLFW_KEY_LEFT_BRACKET, GLFW.GLFW_KEY_RIGHT_BRACKET};
    private static final String[] NAMES = {"`", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-", "=", "[", "]"};
    /** The marks the hand can cut: every kind but a rune, which only the forge makes. */
    private static final MarkKind[] PALETTE = java.util.Arrays.stream(MarkKind.values())
            .filter(kind -> kind != MarkKind.RUNE).toArray(MarkKind[]::new);
    /** The pen: marks drawn by hand, after every mark in the palette. */
    static final int PEN = PALETTE.length + 1;

    private TableTools() {
    }

    /** What this tool is: null for the empty hand and the pen. */
    static MarkKind kind(int tool) {
        return tool <= 0 || tool >= PEN ? null : PALETTE[tool - 1];
    }

    static Mark fresh(MarkKind kind, Facing facing) {
        int value = switch (kind) {
            case CONDUIT -> 0;
            case LETTER -> 'A';
            case CAPACITOR, CASTER -> 1;
            default -> kind.least();
        };
        return Mark.of(kind, facing, value);
    }

    /** The mark a tool's picture is. */
    static Mark picture(MarkKind kind) {
        return kind == MarkKind.LETTER ? Mark.letter('R') : kind == MarkKind.INDUCTOR ? Mark.of(kind, Facing.EAST, 2) : fresh(kind, Facing.EAST);
    }

    static int byKey(int key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i] == key) {
                return i;
            }
        }
        return -1;
    }

    static String keyName(int tool) {
        return NAMES[tool];
    }

    static int count() {
        return PEN + 1;
    }
}

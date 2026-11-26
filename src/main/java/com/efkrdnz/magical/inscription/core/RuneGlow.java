package com.efkrdnz.magical.inscription.core;

/**
 * How a forge rune shines on a plate, so that it never reads as one more groove of the table's: each kind of
 * rune burns in a colour of its own (the hilt gold, an element its element, a form steel-blue, a temper ember,
 * a modifier violet, an operator sea-green), the colour drifts round that hue and through a thin film of
 * every hue as time passes, and the drift runs along a line of runes as a wave, cell by cell.
 *
 * <p>Pure, and a function of the rune, the time in ticks and the cell alone, so the table and the item agree
 * and a test can hold every colour bright enough to read on the darkest plate. {@link #still} is the frame a
 * reduced-motion player sees.
 */
public final class RuneGlow {
    /** The least a rune's colour may be lit, as the brightest of its channels, out of 255. */
    public static final int LEAST_BRIGHT = 170;
    /** How far the hue swings either side of its own, as a share of the wheel. */
    static final float SWING = 0.07F;
    /** How much of the passing iridescence is laid over the rune's own colour. */
    static final float FILM = 0.14F;
    /** The least saturation a rune burns at: pale is the table's, not the forge's. */
    static final float LEAST_SATURATION = 0.62F;
    /** The time a still frame is drawn at. */
    public static final double STILL = 0.0D;

    private RuneGlow() {
    }

    /** The rune's own colour, before any shimmer. */
    public static int base(int rune) {
        String id = RuneIndex.id(rune);
        RuneIndex.Kind kind = RuneIndex.kind(rune);
        if (id == null || kind == null) {
            return 0xB8B8C8;
        }
        return switch (kind) {
            case GRADE -> 0xFFD25A;
            case ELEMENT -> element(id);
            case FORM -> 0x8FD0FF;
            case TEMPER -> 0xFFA066;
            case MODIFIER -> 0xD08CFF;
            case OPERATOR -> 0x5CFFC8;
        };
    }

    private static int element(String id) {
        return switch (id) {
            case "fire" -> 0xFF6A2A;
            case "frost" -> 0x8FE3FF;
            case "storm" -> 0x7FE7FF;
            case "void" -> 0xA27BFF;
            case "radiant" -> 0xFFF0A0;
            case "venom" -> 0x9FE85B;
            case "terra" -> 0xE0A45E;
            case "gale" -> 0xC8F7E4;
            case "dark" -> 0xB07CF0;
            case "blood" -> 0xFF4A5E;
            // A fused element is two at once: a hue of its own, from its name.
            default -> hsv(Math.floorMod(id.hashCode(), 360) / 360.0F, 0.6F, 1.0F);
        };
    }

    /** The rune's colour now, in this cell. */
    public static int colour(int rune, double ticks, int cell) {
        float[] hsv = hsv(base(rune));
        double wave = ticks * 0.06D - cell * 0.55D;
        float hue = hsv[0] + SWING * (float) Math.sin(wave) + 0.02F * (float) Math.sin(ticks * 0.013D + cell);
        float value = Math.max(0.85F, hsv[2]) * (0.92F + 0.08F * (float) Math.sin(wave * 1.7D));
        int own = hsv(hue, Math.max(LEAST_SATURATION, Math.min(1.0F, hsv[1] * 1.15F)), value);
        int film = hsv((float) (ticks * 0.004D + cell * 0.09D), 0.8F, 1.0F);
        return lift(mix(own, film, FILM));
    }

    /** How brightly it breathes now, 0.55 to 1: a slow swell, out of step from cell to cell. */
    public static float breath(double ticks, int cell) {
        return 0.55F + 0.45F * (0.5F + 0.5F * (float) Math.sin(ticks * 0.11D + cell * 0.9D));
    }

    /** Where a mote circling the rune is now, as a turn of the cell, 0 to 1. */
    public static float orbit(double ticks, int cell, int mote) {
        double turn = ticks * 0.025D + cell * 0.37D + mote * 0.5D;
        return (float) (turn - Math.floor(turn));
    }

    /** The time a frame is drawn at: the clock, or the still frame. */
    public static double time(double ticks, boolean reducedMotion) {
        return reducedMotion ? STILL : ticks;
    }

    // ---------------------------------------------------------------- colour arithmetic

    /** Raised toward white until its brightest channel is at least {@link #LEAST_BRIGHT}. */
    static int lift(int rgb) {
        int most = Math.max(rgb >> 16 & 0xFF, Math.max(rgb >> 8 & 0xFF, rgb & 0xFF));
        if (most >= LEAST_BRIGHT) {
            return rgb;
        }
        float t = (LEAST_BRIGHT - most) / (float) (255 - most);
        return mix(rgb, 0xFFFFFF, t);
    }

    static int mix(int from, int to, float t) {
        float k = Math.max(0.0F, Math.min(1.0F, t));
        int r = Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * k);
        int g = Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * k);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * k);
        return r << 16 | g << 8 | b;
    }

    static float[] hsv(int rgb) {
        float r = (rgb >> 16 & 0xFF) / 255.0F;
        float g = (rgb >> 8 & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float hue;
        if (delta == 0.0F) {
            hue = 0.0F;
        } else if (max == r) {
            hue = ((g - b) / delta) / 6.0F;
        } else if (max == g) {
            hue = ((b - r) / delta + 2.0F) / 6.0F;
        } else {
            hue = ((r - g) / delta + 4.0F) / 6.0F;
        }
        return new float[] {hue - (float) Math.floor(hue), max == 0.0F ? 0.0F : delta / max, max};
    }

    static int hsv(float hue, float saturation, float value) {
        float h = (hue - (float) Math.floor(hue)) * 6.0F;
        int sector = (int) Math.floor(h) % 6;
        float f = h - (float) Math.floor(h);
        float v = Math.max(0.0F, Math.min(1.0F, value));
        float s = Math.max(0.0F, Math.min(1.0F, saturation));
        float p = v * (1.0F - s);
        float q = v * (1.0F - s * f);
        float t = v * (1.0F - s * (1.0F - f));
        float r;
        float g;
        float b;
        switch (sector) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
    }
}

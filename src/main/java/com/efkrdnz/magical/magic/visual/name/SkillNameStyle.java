package com.efkrdnz.magical.magic.visual.name;

import com.efkrdnz.magical.magic.visual.Palette;

/**
 * How a skill's name is lettered, wherever it is written: plain, or in a colour of its own that
 * may move.
 *
 * <p>Pure on purpose, the same split as {@code Pile} and {@code Weave}: every colour a name can take
 * is a function of the letter, the length and the time, so the whole look is pinned by a unit test
 * and the client only lays it out. Tier 5 names are meant to read as something other than a list
 * entry; a skill that declares nothing is {@link #PLAIN} and every screen draws it exactly as it
 * did before styles existed.
 *
 * @param kind        which of the letterings below
 * @param primary     the main colour, 0xRRGGBB
 * @param secondary   the second colour: the far end of a gradient, the peak of a pulse, the band of
 *                    a sweep, the glitch of a corruption; unused by {@link Kind#SOLID} and {@link
 *                    Kind#CYCLE}
 * @param isBold      every letter bold; truncation measures with it
 * @param periodTicks one turn of the animation, in ticks; unused by the still kinds
 * @param rate        per kind: the hue step between letters of a {@link Kind#CYCLE} (turns), the
 *                    half-width in letters of a {@link Kind#SWEEP}, the share of letters a {@link
 *                    Kind#CORRUPTED} name scrambles at once (never more than {@link
 *                    #MAX_SCRAMBLED_SHARE})
 */
public record SkillNameStyle(Kind kind, int primary, int secondary, boolean isBold, int periodTicks, float rate) {

    public enum Kind {
        /** The site's own colour, exactly as before. */
        PLAIN,
        /** One colour. */
        SOLID,
        /** From {@code primary} at the first letter to {@code secondary} at the last. */
        GRADIENT,
        /** A pale rainbow moving along the name. */
        CYCLE,
        /** The whole name breathing between {@code primary} and {@code secondary}. */
        PULSE,
        /** A band of {@code secondary} running across a {@code primary} name. */
        SWEEP,
        /** A changing minority of letters scrambled and drawn in the glitch colour. */
        CORRUPTED,
        /** Creation's names drift between two spectral impressions. */
        PRIMORDIAL
    }

    /** A corrupted name never scrambles more than this share of its letters: the rest must stay readable. */
    public static final float MAX_SCRAMBLED_SHARE = 1.0F / 3.0F;

    /**
     * Saturation of a {@link Kind#CYCLE} rainbow. Pale on purpose: at full saturation the blue end
     * of the wheel falls under 3:1 on the codex list, and a name that vanishes for a third of its
     * cycle is not a name.
     */
    public static final float CYCLE_SATURATION = 0.3F;

    public static final SkillNameStyle PLAIN = new SkillNameStyle(Kind.PLAIN, 0xFFFFFF, 0xFFFFFF, false, 0, 0.0F);

    public static SkillNameStyle solid(int rgb) {
        return new SkillNameStyle(Kind.SOLID, rgb & 0xFFFFFF, rgb & 0xFFFFFF, false, 0, 0.0F);
    }

    public static SkillNameStyle gradient(int from, int to) {
        return new SkillNameStyle(Kind.GRADIENT, from & 0xFFFFFF, to & 0xFFFFFF, false, 0, 0.0F);
    }

    /** A rainbow that turns once every {@code periodTicks}, {@code hueStep} of a turn between neighbouring letters. */
    public static SkillNameStyle cycle(int periodTicks, float hueStep) {
        return new SkillNameStyle(Kind.CYCLE, hsv(0.0F), hsv(0.5F), false, periodTicks, hueStep);
    }

    public static SkillNameStyle pulse(int base, int peak, int periodTicks) {
        return new SkillNameStyle(Kind.PULSE, base & 0xFFFFFF, peak & 0xFFFFFF, false, periodTicks, 0.0F);
    }

    /** A band {@code halfWidth} letters either side of its centre, crossing the name once every {@code periodTicks}. */
    public static SkillNameStyle sweep(int base, int band, int periodTicks, float halfWidth) {
        return new SkillNameStyle(Kind.SWEEP, base & 0xFFFFFF, band & 0xFFFFFF, false, periodTicks, halfWidth);
    }

    /** {@code share} of the letters scrambled at a time, a new set every {@code periodTicks}. */
    public static SkillNameStyle corrupted(int base, int glitch, int periodTicks, float share) {
        return new SkillNameStyle(Kind.CORRUPTED, base & 0xFFFFFF, glitch & 0xFFFFFF, false, periodTicks,
                Math.max(0.0F, Math.min(MAX_SCRAMBLED_SHARE, share)));
    }

    public static SkillNameStyle primordial(int base, int echo, int period) {
        return new SkillNameStyle(Kind.PRIMORDIAL, base, echo, true, Math.max(40, period), 0.25F);
    }
    public float driftAt(int index, float time, boolean vertical) {
        if (kind != Kind.PRIMORDIAL) return 0;
        double phase = time / Math.max(40, periodTicks) * Math.PI * 2;
        return (float) (Math.sin(phase * (vertical ? 0.73 : 1) + index * 1.7) * (vertical ? 0.8 : 0.65));
    }
    public float echoAt(float time) {
        return kind == Kind.PRIMORDIAL ? 0.18F + 0.16F * (float) Math.pow(Math.sin(time / periodTicks * Math.PI), 2) : 0;
    }

    public SkillNameStyle bold() {
        return new SkillNameStyle(kind, primary, secondary, true, periodTicks, rate);
    }

    public boolean plain() {
        return kind == Kind.PLAIN;
    }

    /** Whether the name changes over time; a still one looks the same in every frame. */
    public boolean animated() {
        return switch (kind) {
            case CYCLE, PULSE, SWEEP, CORRUPTED, PRIMORDIAL -> periodTicks > 0;
            default -> false;
        };
    }

    /**
     * The one colour that stands for the whole name, for where it cannot be lettered: chat and the
     * action bar, which take a colour per component and never move. A cycle's is its first frame;
     * everything else's is its primary, which is a gradient's first letter.
     */
    public int signature() {
        return kind == Kind.CYCLE ? colorAt(0, 1, 0.0F) : primary;
    }

    /**
     * The colour of letter {@code index} of a name {@code count} letters long, at {@code timeTicks}.
     * {@link Kind#PLAIN} has no colour of its own and answers its primary, which no screen draws.
     */
    public int colorAt(int index, int count, float timeTicks) {
        int last = Math.max(1, count - 1);
        float along = count <= 1 ? 0.0F : clamp01(index / (float) last);
        return switch (kind) {
            case PLAIN, SOLID -> primary;
            case GRADIENT -> Palette.mix(primary, secondary, along);
            case CYCLE -> hsv(phase(timeTicks) + index * rate);
            case PULSE -> Palette.mix(primary, secondary, 0.5F - 0.5F * (float) Math.cos(2.0 * Math.PI * phase(timeTicks)));
            case SWEEP -> {
                float width = Math.max(0.5F, rate);
                float centre = phase(timeTicks) * (count + 2.0F * width) - width;
                yield Palette.mix(primary, secondary, clamp01(1.0F - Math.abs(index - centre) / width));
            }
            case PRIMORDIAL -> Palette.mix(primary, secondary,
                    0.35F + 0.3F * (float) Math.sin(timeTicks / Math.max(40, periodTicks) * Math.PI * 2 - index * 0.9));
            case CORRUPTED -> scrambledAt(index, count, timeTicks) ? secondary : primary;
        };
    }

    /**
     * Whether letter {@code index} is scrambled at {@code timeTicks}. Only a {@link Kind#CORRUPTED}
     * name scrambles, and the set changes once a period: the letters with the lowest hash that
     * frame, so the count is exact - {@link #scrambledCount} - and never above a third of the name.
     */
    public boolean scrambledAt(int index, int count, float timeTicks) {
        if (kind != Kind.CORRUPTED || count <= 0 || index < 0 || index >= count) {
            return false;
        }
        int scrambled = scrambledCount(count);
        if (scrambled <= 0) {
            return false;
        }
        long frame = periodTicks <= 0 ? 0L : (long) Math.floor(timeTicks / periodTicks);
        int mine = hash(index, frame);
        int lower = 0;
        for (int other = 0; other < count; other++) {
            int theirs = hash(other, frame);
            if (theirs < mine || (theirs == mine && other < index)) {
                lower++;
            }
        }
        return lower < scrambled;
    }

    /** How many letters of a {@code count}-letter name a corruption scrambles at any one time. */
    public int scrambledCount(int count) {
        if (kind != Kind.CORRUPTED) {
            return 0;
        }
        int cap = (int) Math.floor(count * MAX_SCRAMBLED_SHARE);
        return Math.min(cap, (int) Math.floor(count * rate));
    }

    private float phase(float timeTicks) {
        if (periodTicks <= 0) {
            return 0.0F;
        }
        float turns = timeTicks / periodTicks;
        return turns - (float) Math.floor(turns);
    }

    private static int hash(int index, long frame) {
        long h = frame * 0x9E3779B97F4A7C15L + index * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (int) (h & 0x7FFFFFFF);
    }

    /** A hue at {@link #CYCLE_SATURATION} and full value, {@code hue} in turns. */
    static int hsv(float hue) {
        float h = (hue - (float) Math.floor(hue)) * 6.0F;
        int sector = (int) Math.floor(h) % 6;
        float f = h - (float) Math.floor(h);
        float s = CYCLE_SATURATION;
        float p = 1.0F - s;
        float q = 1.0F - s * f;
        float t = 1.0F - s * (1.0F - f);
        float r;
        float g;
        float b;
        switch (sector) {
            case 0 -> { r = 1.0F; g = t; b = p; }
            case 1 -> { r = q; g = 1.0F; b = p; }
            case 2 -> { r = p; g = 1.0F; b = t; }
            case 3 -> { r = p; g = q; b = 1.0F; }
            case 4 -> { r = t; g = p; b = 1.0F; }
            default -> { r = 1.0F; g = p; b = q; }
        }
        return (Math.round(r * 255.0F) << 16) | (Math.round(g * 255.0F) << 8) | Math.round(b * 255.0F);
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}

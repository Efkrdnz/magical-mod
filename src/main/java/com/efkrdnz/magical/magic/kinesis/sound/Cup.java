package com.efkrdnz.magical.magic.kinesis.sound;

import java.util.Locale;

/** How the hands are cupped round a sound: how wide it goes, how far, and how hard. Pure. */
public enum Cup {
    ROAR(1.9D, 0.6D, 0.7F),
    SHOUT(1.4D, 0.8D, 0.85F),
    VOICE(1.0D, 1.0D, 1.0F),
    CALL(0.6D, 1.35D, 1.3F),
    NEEDLE(0.3D, 1.8D, 1.7F);

    private static final Cup[] VALUES = values();

    private final double spread;
    private final double range;
    private final float share;

    Cup(double spread, double range, float share) {
        this.spread = spread;
        this.range = range;
        this.share = share;
    }

    public double spread() {
        return spread;
    }

    public double range() {
        return range;
    }

    public float share() {
        return share;
    }

    /** Narrower by that many; it does not go round. */
    public Cup step(int notches) {
        return VALUES[Math.max(0, Math.min(VALUES.length - 1, ordinal() + notches))];
    }

    /** Voice for anything that is not one. */
    public static Cup byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : VOICE;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}

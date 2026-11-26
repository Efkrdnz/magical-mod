package com.efkrdnz.magical.magic.kinesis.steel;

import java.util.Locale;

/** What the sword drawn out of a creature does that the creature was. Sent by ordinal: add at the end. Pure. */
public enum DrawnTrait {
    FIRE, UNDEAD, END, POISON, COLD, CREEPER, HEAVY, SLIME, PLAIN,
    /** Not out of a creature: the ground itself. */
    GROUND;

    private static final DrawnTrait[] VALUES = values();

    public static final int LASTS = 1200;
    public static final int LASTS_PLAYER = 200;
    /** Of what is held, what drawing a sword out of it costs it. */
    public static final double SHARE = 0.3D;
    public static final double SHARE_PLAYER = 0.15D;
    public static final double MOST = 60.0D;
    public static final int LIMP = 40;
    /** Over this much health it was a heavy thing. */
    public static final double HEAVY_HEALTH = 80.0D;
    /** How far the cut of the End goes, and how often that of a creeper bursts. */
    public static final double FAR = 24.0D;
    public static final int BURSTS = 4;
    public static final double BURST_REACH = 3.0D;
    /** Blows ground lasts. */
    public static final int BLOWS = 10;

    /** What it lands, of something with so much health. */
    public static double hit(double maxHealth) {
        return 4.0D + 0.8D * Math.sqrt(Math.max(0.0D, maxHealth));
    }

    /** What it costs it. */
    public static double taken(double maxHealth, boolean isPlayer) {
        return Math.min(MOST, maxHealth * (isPlayer ? SHARE_PLAYER : SHARE));
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static DrawnTrait byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : PLAIN;
    }
}

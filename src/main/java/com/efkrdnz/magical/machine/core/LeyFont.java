package com.efkrdnz.magical.machine.core;

/** What a Ley Font draws out of the ground. One well, one font: two near each other draw nothing. */
public final class LeyFont {
    /** How often it draws. */
    public static final int PULSE_TICKS = 10;
    /** What it draws each time in the day, or under a roof. */
    public static final int BASE = 1;
    /** What the open night sky multiplies that by. */
    public static final int NIGHT_SKY = 3;
    /** No other font may stand this near, or neither draws. */
    public static final int CROWD_REACH = 4;

    private LeyFont() {
    }

    public static int drawn(boolean night, boolean openSky, boolean crowded) {
        if (crowded) {
            return 0;
        }
        return night && openSky ? BASE * NIGHT_SKY : BASE;
    }
}

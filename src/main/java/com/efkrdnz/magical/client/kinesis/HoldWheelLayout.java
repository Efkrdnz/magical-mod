package com.efkrdnz.magical.client.kinesis;

/**
 * Where the Hold wheel stands: a ring of icons with three lines of words under it, clear of vanilla's
 * hearts and hotbar. Pure; {@code HoldWheelLayoutTest} pins it.
 */
record HoldWheelLayout(int centreX, int centreY, int radius, int textTop) {
    static final int ICON = 16;
    /** The chosen icon is drawn at twice its size. */
    static final int SELECTED = 32;
    static final int LINE = 11;
    static final int LINES = 3;
    /** What vanilla draws at the bottom of the screen in survival. */
    static final int VANILLA_HUD = 42;
    /** A mouse that has gone less far than this points at nothing. */
    static final double DEAD = 12.0D;
    /** Under an icon: its name. */
    static final int LABEL = 10;
    private static final int GAP = 4 + LABEL;
    private static final double SHARE = 0.24D;
    private static final int SMALLEST = 38;
    private static final int LARGEST = 84;

    static HoldWheelLayout of(int width, int height) {
        int bottom = height - VANILLA_HUD - LINES * LINE;
        int radius = (int) Math.max(SMALLEST, Math.min(LARGEST, Math.min(width, height) * SHARE));
        int half = SELECTED / 2 + GAP;
        radius = Math.min(radius, (bottom - half - SELECTED / 2) / 2);
        int textTop = Math.min(bottom, height / 2 + radius + half);
        return new HoldWheelLayout(width / 2, textTop - radius - half, radius, textTop);
    }

    /** The middle of the {@code i}th of {@code n} icons: the first at the top, then clockwise. */
    int[] spot(int i, int n) {
        double angle = -Math.PI / 2.0D + Math.PI * 2.0D * i / Math.max(1, n);
        return new int[] {centreX + (int) Math.round(Math.cos(angle) * radius), centreY + (int) Math.round(Math.sin(angle) * radius)};
    }

    /** Which of {@code n} icons the mouse, this far from the middle, points at; -1 for none. */
    static int pointed(double dx, double dy, int n) {
        if (n <= 0 || dx * dx + dy * dy < DEAD * DEAD) {
            return -1;
        }
        double turn = (Math.atan2(dy, dx) + Math.PI / 2.0D) / (Math.PI * 2.0D);
        return Math.floorMod((int) Math.round(turn * n), n);
    }
}

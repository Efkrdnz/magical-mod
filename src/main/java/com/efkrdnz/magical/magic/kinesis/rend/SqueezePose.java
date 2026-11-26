package com.efkrdnz.magical.magic.kinesis.rend;

import net.minecraft.world.phys.Vec3;

/**
 * Where a hand is that draws a domain in, off the eye of its wielder: x to their right, y up, z ahead. The
 * two stand palm to palm as far apart as the wall has room, and give at every notch. Pure; {@code SqueezePoseTest} pins it.
 *
 * @param home 1 wholly at its post, 0 wholly here
 */
public record SqueezePose(Vec3 at, Vec3 palm, Vec3 fingers, double scale, double home) {
    /** Ticks from the last notch until the hands are at their posts again. */
    public static final int TICKS = 18;
    private static final float THERE = 3.0F;
    private static final float LEAVES = 11.0F;
    private static final double AHEAD = 1.75D;
    private static final double DOWN = 0.28D;
    private static final double CLOSE = 0.62D;
    private static final double WIDE = 0.95D;
    private static final double GIVES = 0.26D;

    /**
     * @param in    ticks since they left their posts
     * @param since ticks since the last notch
     * @param open  how much of its room the wall has, 0 to 1
     * @param way   -1 drawing in, 1 letting out
     */
    public static SqueezePose of(float in, float since, boolean rightHand, double open, int way) {
        double side = rightHand ? 1.0D : -1.0D;
        double home = Math.max(1.0D - smooth(in / THERE), smooth((since - LEAVES) / (TICKS - LEAVES)));
        double notch = Math.sin(Math.PI * Math.min(1.0D, since / 6.0D)) * Math.exp(-since * 0.12D);
        double strain = Math.max(0.0D, 1.0D - since / LEAVES) * 0.018D;
        double x = CLOSE + WIDE * Math.max(0.0D, Math.min(1.0D, open)) + way * GIVES * notch;
        Vec3 at = new Vec3(side * (x + strain * Math.sin(since * 4.3D)), -DOWN + strain * Math.cos(since * 5.1D), AHEAD);
        // Letting out, it is the backs of the hands that push.
        Vec3 palm = new Vec3(way < 0 ? -side : side * 0.8D, 0.0D, way < 0 ? 0.12D : 0.6D).normalize();
        Vec3 fingers = new Vec3(side * 0.10D, 1.0D, 0.45D).normalize();
        return new SqueezePose(at, palm, fingers, 1.25D, home);
    }

    private static double smooth(double u) {
        double t = Math.max(0.0D, Math.min(1.0D, u));
        return t * t * (3.0D - 2.0D * t);
    }
}

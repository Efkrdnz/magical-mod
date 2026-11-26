package com.efkrdnz.magical.magic.kinesis;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The numbers of the Brawl stance, off the wielder's rung. Pure; {@code BrawlTest} pins it. */
public final class Brawl {
    /** A fall past this many blocks does not hit any harder. */
    public static final double DEEPEST = 12.0D;
    /** Falling this far, both hands at once is a plunge and not a slam. */
    public static final double PLUNGE_FROM = 1.5D;
    /** Ticks between two lunges. */
    public static final int LUNGE_EVERY = 20;
    /** How long a body an uppercut has lifted is the wielder's to take. */
    public static final int LIFTED_TICKS = 30;
    private static final double SWEEP_COS = Math.cos(Math.toRadians(75.0D));

    private static final double[] HAND = {0.8D, 1.1D, 1.7D, 2.6D, 4.2D};
    private static final double[] REACH = {3.4D, 4.0D, 5.0D, 6.6D, 9.0D};
    private static final double[] POWER = {1.0D, 1.4D, 2.0D, 2.8D, 4.0D};
    private static final double[] SHOCK = {2.6D, 3.2D, 4.2D, 5.8D, 8.5D};

    private Brawl() {}

    /** How big a striking hand is drawn, and hits. {@code size} is the tuned size of the skill. */
    public static double hand(int rung, double size) {
        return HAND[rung(rung)] * grown(size);
    }

    /** Blocks from the eye. */
    public static double reach(int rung, double size) {
        return REACH[rung(rung)] * grown(size);
    }

    /** The radius of a shock on the ground. */
    public static double shock(int rung, double size, Strike strike) {
        return SHOCK[rung(rung)] * grown(size) * (strike == Strike.CRASH ? 1.25D : 1.0D);
    }

    /** Half the width of a blow. */
    public static double width(int rung, double size) {
        return 0.3D + 0.42D * hand(rung, size);
    }

    public static float damage(float base, int rung, Strike strike) {
        return (float) (base * POWER[rung(rung)] * strike.power());
    }

    /** What a fall makes of a crash: 1 to 3. */
    public static double crash(double fall) {
        return 1.0D + Math.max(0.0D, Math.min(DEEPEST, fall)) / (DEEPEST / 2.0D);
    }

    /** What is left of a shock this far from its middle. */
    public static double falloff(double distance, double radius) {
        return 1.0D - 0.5D * Math.max(0.0D, Math.min(1.0D, distance / Math.max(0.1D, radius)));
    }

    public static int mana(int price, Strike strike) {
        return Math.max(0, price) * strike.price();
    }

    /** A straight blow from the eye meets this box. */
    public static boolean straight(AABB box, Vec3 eye, Vec3 look, double reach, double width) {
        AABB wide = box.inflate(width);
        return wide.contains(eye) || wide.clip(eye, eye.add(look.scale(Math.max(0.0D, reach - width)))).isPresent();
    }

    /** A sweep meets this box: before the wielder, to either side, about as high as they aim. */
    public static boolean swept(AABB box, Vec3 eye, Vec3 look, double reach, double width) {
        Vec3 near = new Vec3(clamp(eye.x, box.minX, box.maxX), clamp(eye.y, box.minY, box.maxY), clamp(eye.z, box.minZ, box.maxZ));
        Vec3 to = near.subtract(eye);
        double far = Math.hypot(to.x, to.z);
        if (far > reach || Math.abs(to.y - look.y * far) > width + 1.0D) {
            return false;
        }
        Vec3 centre = box.getCenter().subtract(eye);
        double flat = Math.hypot(centre.x, centre.z);
        double ahead = Math.hypot(look.x, look.z);
        return flat < 1.0E-3D || ahead < 1.0E-3D || (centre.x * look.x + centre.z * look.z) / (flat * ahead) >= SWEEP_COS;
    }

    private static double clamp(double v, double low, double high) {
        return Math.max(low, Math.min(high, v));
    }

    private static double grown(double size) {
        return Math.sqrt(clamp(size, 0.25D, 4.0D));
    }

    private static int rung(int rung) {
        return Math.max(0, Math.min(KinesisLadder.RUNGS - 1, rung));
    }
}

package com.efkrdnz.magical.magic.kinesis.steel;

import com.efkrdnz.magical.magic.kinesis.Brawl;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The numbers of the Swordhand stance, off the wielder's rung, and what a swing meets. Pure; {@code SwordhandTest} pins it. */
public final class Swordhand {
    /** A raised pole is thrown if it has been up this long. */
    public static final int RAISED = 6;
    /** Ticks a button is down before a pole is raised. */
    public static final int RAISES = 10;
    /** Ticks to the full draw of a bow, and of a crossbow. */
    public static final int DRAWS = 20;
    public static final int WINDS = 30;
    /** A full draw, before Power and the rung, and what each level of Power adds. */
    public static final double ARROW = 9.0D;
    public static final double POWER = 1.5D;
    /** How far a pole and an arrow go, and how fast, in blocks a tick. */
    public static final double HURLED = 40.0D;
    public static final double HURL_SPEED = 2.6D;
    public static final double SHOT = 64.0D;
    public static final double SHOT_SPEED = 4.5D;
    public static final int PIERCES = 3;
    public static final int LUNGE_EVERY = 20;

    // ---- the Blade catch ----

    /** A blow is caught that comes from within this many degrees of straight ahead. */
    public static final double CATCHES = 60.0D;
    /** How fast what was caught is thrown back, in blocks a tick. */
    public static final double THROWN_BACK = 0.95D;
    /** Ticks a blade that was caught is gone, and a player's, and how long a catch wants at the last rung. */
    public static final int LOST = 400;
    public static final int LOST_PLAYER = 60;

    // ---- the Host ----

    public static final int LEAST = 2;
    public static final double HOST_SIGHT = 32.0D;
    /** Farther than this from its wielder a body is let go of. */
    public static final double HOST_FAR = 48.0D;
    /** Ticks after a swing that they all make it, how often, and what each is worth, in swords. */
    public static final int FOLLOWS = 2;
    public static final int FOLLOWS_EVERY = 10;
    public static final double FOLLOWING = 0.35D;
    /** One in turn. */
    public static final double TURNING = 0.5D;
    /** How long the swords of the Host are. */
    private static final double HOST_BLADE = 1.75D;

    private static final double[] BLADE = {4.0D, 4.6D, 5.3D, 6.1D, 7.0D};
    private static final double[] SWORDS = {1.0D, 1.2D, 1.6D, 2.0D, 2.6D};
    private static final double[] SHOCK = {3.0D, 3.4D, 3.9D, 4.4D, 5.0D};
    private static final double STRAIGHT = 0.6D;
    /** How much of a body's own width a swing need only reach. */
    private static final double SLACK = 0.45D;

    private Swordhand() {}

    private static int rung(int rung) {
        return Math.max(0, Math.min(BLADE.length - 1, rung));
    }

    /** How long a weapon is in the hand, from the grip. */
    public static double blade(int rung, double size) {
        return BLADE[rung(rung)] * Math.sqrt(Math.max(0.1D, size));
    }

    /** Where the hand is when the blade is straight ahead of the wielder, from the eye. */
    public static double grip(double blade) {
        return 1.1D + 0.35D * blade;
    }

    /** Blocks from the eye: to the point of the weapon at the full length of the arm. */
    public static double reach(double blade, Cut cut, WeaponKind kind) {
        return (grip(blade) + blade) * (cut.isStraight() && kind != WeaponKind.POLE ? 1.0D : kind.reach());
    }

    /** What a plain swing is worth, in swords. */
    public static double swords(int rung) {
        return SWORDS[rung(rung)];
    }

    /** What this swing of this weapon is worth, in swords. */
    public static double worth(int rung, Cut cut, WeaponKind kind) {
        return swords(rung) * cut.power() * kind.power();
    }

    public static double hostBlade(int rung) {
        return HOST_BLADE + 0.12D * rung(rung);
    }

    /** Ticks between two catches. */
    public static int catchEvery(int rung, int clock) {
        return rung(rung) >= BLADE.length - 1 ? Math.max(1, clock / 2) : clock;
    }

    /** Whether what is there is before somebody who looks that way, up and down left out of it. */
    public static boolean isBefore(Vec3 from, Vec3 look, Vec3 there) {
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        Vec3 way = new Vec3(there.x - from.x, 0.0D, there.z - from.z);
        double lengths = flat.length() * way.length();
        return lengths < 1.0E-6D || flat.dot(way) / lengths >= Math.cos(Math.toRadians(CATCHES));
    }

    /** The radius of a mace's shock. */
    public static double shock(int rung, double size) {
        return SHOCK[rung(rung)] * Math.sqrt(Math.max(0.1D, size));
    }

    /** How far a bow is drawn after so many ticks, 0 to 1, and what that is worth. */
    public static double drawn(WeaponKind kind, int ticks) {
        return Math.max(0.0D, Math.min(1.0D, ticks / (double) (kind == WeaponKind.CROSSBOW ? WINDS : DRAWS)));
    }

    /** What an arrow lands. */
    public static double arrow(int rung, double drawn, int power) {
        return (ARROW + POWER * Math.max(0, power)) * swords(rung) * Math.max(0.15D, drawn * drawn);
    }

    /** Half of how far round, and half of how far up and down, a swing goes, in degrees. */
    static double wide(Cut cut, WeaponKind kind) {
        return switch (cut) {
            case RISING, CHOP -> Math.max(22.0D, kind.arc() * 0.2D);
            case SWEEP -> Math.max(80.0D, kind.arc() * 0.5D);
            default -> Math.max(30.0D, kind.arc() * 0.5D);
        };
    }

    static double tall(Cut cut) {
        return switch (cut) {
            case RISING, CHOP -> 70.0D;
            case SWEEP -> 26.0D;
            default -> 38.0D;
        };
    }

    /** Whether a swing from this eye meets this box. {@code side} and {@code up} are the wielder's, square to the look. */
    public static boolean meets(AABB box, Vec3 eye, Vec3 side, Vec3 up, Vec3 look, Cut cut, WeaponKind kind, double reach) {
        if (cut.isStraight()) {
            return Brawl.straight(box, eye, look, reach, STRAIGHT);
        }
        Vec3 near = new Vec3(clamp(eye.x, box.minX, box.maxX), clamp(eye.y, box.minY, box.maxY), clamp(eye.z, box.minZ, box.maxZ));
        double far = near.distanceTo(eye);
        if (far > reach) {
            return false;
        }
        Vec3 to = box.getCenter().subtract(eye);
        double out = to.length();
        if (far < 0.35D || out < 1.0E-3D) {
            return true;
        }
        // Too near for an angle to mean much, a wide body is met by its edge.
        double loose = Math.toDegrees(Math.atan2(SLACK * Math.max(box.getXsize(), box.getYsize()), out));
        double ahead = to.dot(look);
        double round = Math.toDegrees(Math.abs(Math.atan2(to.dot(side), ahead)));
        double over = Math.toDegrees(Math.abs(Math.asin(clamp(to.dot(up) / out, -1.0D, 1.0D))));
        return round - loose <= wide(cut, kind) && over - loose <= tall(cut);
    }

    private static double clamp(double value, double least, double most) {
        return Math.max(least, Math.min(most, value));
    }
}

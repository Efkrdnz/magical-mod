package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.about;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import net.minecraft.world.phys.Vec3;

/**
 * Impale and Skewer: what a thrust killed is on the blade, one or a row of them packed toward the hilt. The sword is
 * lifted with them hanging on it, turned half over about its own length, and every one of them bursts at once.
 * Where each sits is asked by the server, which holds it there, and by the client, which draws it there; the
 * rest is the client's. Pure; {@code SkewerTest} pins it.
 */
public final class Skewer {
    /** Ticks: on the blade (as long as a body takes to be brought), hung, and twisted: the climax. */
    public static final double ON = 6.0D;
    public static final double HUNG = 22.0D;
    public static final double TWISTED = 32.0D;
    /** Radians the sword is lifted by, and how much of its turn a body goes with. */
    public static final double LIFT = Math.toRadians(20.0D);
    public static final double FOLLOWS = 0.55D;
    public static final double SWELL = 1.15D;
    /**
     * Blocks from the grip to where the first of them begins: not at the guard, or what is on it is all the
     * wielder sees.
     */
    public static final double HILT = 1.2D;
    /**
     * Where the grip is held, to the side of the hand that thrust and before the eyes, and degrees the blade turns
     * across from there. Not straight out from the eyes: a row on a line through the eye is one body to its wielder,
     * every other one hidden behind the first.
     */
    public static final double GRIP_ASIDE = 0.4D;
    public static final double GRIP_AHEAD = 1.1D;
    public static final double ACROSS = 60.0D;
    /** Blocks between two of them. */
    public static final double GAP = 0.05D;
    /** Radians a body swings on the blade as it hangs. */
    private static final double SWAY = 0.14D;
    private static final double LOWERED = 8.0D;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private final FinishShow show;
    private Vec3 grip;
    private Vec3 way;
    private int side = 1;

    Skewer(FinishShow show) {
        this.show = show;
    }

    /**
     * Where the middle of each of them is, in blocks from the grip along a blade of {@code blade}: from the nearest,
     * packed toward the hilt. Those that are more than the blade are pressed together until they are not.
     */
    public static double[] depths(double[] widths, double blade) {
        double[] depths = new double[widths.length];
        double along = 0.0D;
        for (int i = 0; i < widths.length; i++) {
            double width = Math.max(0.0D, widths[i]);
            depths[i] = along + width * 0.5D;
            along += width + GAP;
        }
        double all = Math.max(0.0D, along - GAP);
        double room = Math.max(0.0D, blade - HILT);
        double squeeze = all > room && all > 0.0D ? room / all : 1.0D;
        for (int i = 0; i < depths.length; i++) {
            depths[i] = HILT + depths[i] * squeeze;
        }
        return depths;
    }

    /** Where a point so far along the blade from the grip is held; {@code side} is 1 for the right hand that thrust. */
    public static FinishPlace.Spot spot(double along, int side) {
        double turn = Math.toRadians(ACROSS);
        double right = side * (GRIP_ASIDE - Math.sin(turn) * along);
        double ahead = GRIP_AHEAD + Math.cos(turn) * along;
        return new FinishPlace.Spot((float) Math.toDegrees(Math.atan2(right, ahead)), (float) Math.hypot(right, ahead));
    }

    /**
     * Radians a body held at {@code spot} is turned by on its stage (as {@link Staging#yaw}) to face back along the
     * blade, toward the hand: so the blade goes in at its chest and out of its back, whichever way it is from the eye.
     */
    public static double facing(FinishPlace.Spot spot, int side) {
        return Math.PI - Math.toRadians(-side * ACROSS - spot.angle());
    }

    /** Radians the sword is lifted by at a tick: up as they hang, and down again after. */
    public static double lift(double t) {
        return LIFT * smooth((t - ON) / 10.0D) * (1.0D - smooth((t - TWISTED - 2.0D) / LOWERED));
    }

    /** Radians the sword has turned about its length; it never turns back. */
    public static double twist(double t) {
        return Math.PI * smooth((t - HUNG) / (TWISTED - HUNG));
    }

    /** How big they are, of themselves, as it turns. */
    public static double swell(double t) {
        return 1.0D + (SWELL - 1.0D) * smooth((t - HUNG) / (TWISTED - HUNG));
    }

    /** Radians a body swings about the blade's cross, as it hangs. */
    public static double sway(double t) {
        if (t <= ON) {
            return 0.0D;
        }
        return SWAY * Math.sin((t - ON) * 0.45D) * smooth((t - ON) / 4.0D) * (1.0D - smooth((t - HUNG + 2.0D) / 4.0D));
    }

    /**
     * Radians the blade has turned about its length, the way that rolls what is on it away from the wielder's eyes
     * and not into them: the other way for the other hand.
     */
    public static double turned(double t, int side) {
        return -side * twist(t);
    }

    /** Where the grip is and the way the blade goes, on this body's stage, at the moment; {@code side} is 1 for the right hand. */
    public void at(Vec3 grip, Vec3 way, int side) {
        this.side = side;
        this.grip = grip;
        this.way = way.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : way.normalize();
    }

    public boolean isPlaced() {
        return grip != null;
    }

    /** Across the blade, level. */
    Vec3 across() {
        Vec3 across = way.cross(UP);
        return across.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : across.normalize();
    }

    /** Where the blade goes through it. */
    Vec3 through() {
        Vec3 middle = show.body.core().getCenter();
        return grip.add(way.scale(middle.subtract(grip).dot(way)));
    }

    /** A point of the body, on the blade at a tick. */
    public Vec3 bend(Vec3 point, double t) {
        if (grip == null) {
            return point;
        }
        Vec3 across = across();
        Vec3 on = through();
        Vec3 p = about(point, on, across, sway(t));
        p = on.add(p.subtract(on).scale(swell(t)));
        p = about(p, grip, way, turned(t, side) * FOLLOWS);
        return about(p, grip, across, lift(t));
    }

    /** The grip, lifted, on the stage. */
    public Vec3 grip() {
        return grip;
    }

    /** Where the blade goes through it, lifted with it. */
    public Vec3 through(double t) {
        return about(through(), grip, across(), lift(t));
    }

    /** The blade's way, lifted, on the stage. */
    public Vec3 blade(double t) {
        return way == null ? new Vec3(0.0D, 0.0D, 1.0D) : about(way, Vec3.ZERO, across(), lift(t));
    }
}

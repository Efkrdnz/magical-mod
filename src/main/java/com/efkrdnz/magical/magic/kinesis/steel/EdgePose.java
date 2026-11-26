package com.efkrdnz.magical.magic.kinesis.steel;

import com.efkrdnz.magical.magic.kinesis.steel.BladePose.Arc;
import com.efkrdnz.magical.magic.kinesis.steel.BladePose.Frame;
import com.efkrdnz.magical.magic.kinesis.steel.BladePose.Key;
import net.minecraft.world.phys.Vec3;

/**
 * The hands of a body that swords finish, in the frame of {@link BladePose}. Sheathe: the swing goes on to its end,
 * what is on the blade is flicked off it, and it goes home, slowly, into the other fist - there is no scabbard.
 * Quarter: both are crossed high, and come down one after the other. Pure; {@code EdgePoseTest} pins it.
 *
 * @param mouth where the blade goes in, null while it does not
 * @param into  and the way it goes
 */
public record EdgePose(BladePose pose, Vec3 mouth, Vec3 into) {
    /** Ticks: the swing is over, the blade is clean, its point is at the mouth, it begins to go in. */
    private static final double SWUNG = 2.4D;
    private static final double STAYS = 6.0D;
    private static final double FLICKED = 8.0D;
    private static final double TURNS = 10.5D;
    public static final double SLIDES = 15.0D;
    /** It stops a thumb short of home, and then it is home. */
    private static final double SHORT = 27.0D;
    private static final double CLICKS = 28.8D;
    public static final double HOME = 30.0D;
    private static final double OUT = 35.0D;
    private static final double DRAWN = 38.5D;
    private static final double OVER = 44.0D;
    private static final double THUMB = 0.14D;
    /** Ticks: the thrust is where the show has it, and it starts home. */
    private static final double POINT_ON = 6.0D;
    private static final double POINT_DOWN = 35.0D;
    /** Of a sword, what is never in: to the far side of its guard. */
    private static final double HILT = 0.4D;
    /** Of both: they are crossed, and stay so until a hand draws back for its cut. */
    private static final double RAISED = 10.0D;
    private static final double BACK = 4.2D;
    /** How far from the small they are at rest, crossed: any more and they are a wall. */
    private static final double CROSS = 0.12D;
    private static final double WINDS = 1.7D;
    private static final double THROUGH = 1.7D;
    private static final double LOW = 33.0D;
    private static final double HIGH = 66.0D;

    /** Where the blade of this hand goes in. */
    public static Vec3 mouth(boolean right) {
        return mouth(right ? 1.0D : -1.0D);
    }

    private static Vec3 mouth(double side) {
        return new Vec3(-side * 0.5D, -0.52D, 1.25D);
    }

    private static Vec3 into(double side) {
        return new Vec3(-side * 0.93D, -0.16D, -0.3D).normalize();
    }

    /** {@code before} is the swing it was struck down with. */
    public static EdgePose sheathe(double t, Cut before, WeaponKind kind, Frame f, boolean right) {
        double side = right ? 1.0D : -1.0D;
        if (t < STAYS) {
            return new EdgePose(swung(t, before, kind, f, right), null, null);
        }
        BladePose last = swung(STAYS, before, kind, f, right);
        Key from = new Key(last.at(), last.blade(), last.edge());
        Key flicked = new Key(new Vec3(side * 1.15D, -0.5D, 1.35D), new Vec3(side * 0.82D, -0.42D, 0.38D).normalize(), new Vec3(0.0D, -1.0D, 0.0D));
        if (t < TURNS) {
            double u = Math.min(1.0D, (t - STAYS) / (FLICKED - STAYS));
            return new EdgePose(BladePose.made(from.toward(flicked, u * u), f, last.weight() + (0.3D - last.weight()) * u, BladePose.FIST, true), null, null);
        }
        double length = BladePose.small(f);
        if (t < SLIDES) {
            double u = BladePose.smooth((t - TURNS) / (SLIDES - TURNS));
            return new EdgePose(BladePose.made(flicked.toward(at(1.0D, length, side), u), f, 0.3D * (1.0D - u), BladePose.FIST, true), null, null);
        }
        double left = left(t);
        Key there = at(left, length, side);
        if (t < DRAWN) {
            return new EdgePose(BladePose.made(there, f, 0.0D, BladePose.FIST, true), mouth(side), into(side));
        }
        double u = BladePose.smooth((t - DRAWN) / (OVER - DRAWN));
        return new EdgePose(BladePose.made(there.toward(BladePose.rest(kind, f, side), u), f, 0.0D, BladePose.FIST, true), null, null);
    }

    /**
     * Impale and Skewer: the thrust is brought to where the blade is, through them, and held there while it is lifted
     * and turned; then it is taken home. {@code at}, {@code blade} and {@code edge} are the sword's, as the show says.
     */
    public static BladePose point(double t, Cut before, WeaponKind kind, Frame f, boolean right, Vec3 at, Vec3 blade, Vec3 edge) {
        BladePose last = swung(Math.min(t, SWUNG), before, kind, f, right);
        Key on = new Key(at, blade, edge);
        if (t < POINT_ON) {
            double u = BladePose.smooth(t / POINT_ON);
            return BladePose.made(new Key(last.at(), last.blade(), last.edge()).toward(on, u), f, last.weight() * (1.0D - u), BladePose.FIST, true);
        }
        if (t < POINT_DOWN) {
            return BladePose.made(on, f, 0.0D, BladePose.FIST, true);
        }
        double u = BladePose.smooth((t - POINT_DOWN) / (OVER - POINT_DOWN));
        return BladePose.made(on.toward(BladePose.rest(kind, f, right ? 1.0D : -1.0D), u), f, 0.0D, BladePose.FIST, true);
    }

    /** How much of the blade is out, of 1. */
    static double left(double t) {
        if (t < SHORT) {
            return 1.0D + (THUMB - 1.0D) * BladePose.smooth((t - SLIDES) / (SHORT - SLIDES));
        }
        if (t < OUT) {
            return THUMB * (1.0D - Math.max(0.0D, Math.min(1.0D, (t - CLICKS) / (HOME - CLICKS))));
        }
        double u = Math.min(1.0D, (t - OUT) / (DRAWN - OUT));
        return u * u;
    }

    private static Key at(double left, double length, double side) {
        return new Key(mouth(side).subtract(into(side).scale(length * (HILT + (1.0D - HILT) * left))), into(side), new Vec3(0.0D, 1.0D, 0.0D));
    }

    private static BladePose swung(double t, Cut before, WeaponKind kind, Frame f, boolean right) {
        if (!before.isSwing() || before == Cut.SLAM) {
            return BladePose.of(Cut.NONE, kind, 0.0D, f, right);
        }
        double lands = before.lands() + (before == Cut.FLURRY ? Cut.AGAIN : 0);
        Frame whole = new Frame(f.home(), f.rest(), f.blade(), f.reach(), before.total(kind, 1.0D), f.mark(), f.drawn());
        return BladePose.of(before, kind, lands + Math.min(t, SWUNG), whole, right);
    }

    /** The other hand, where the blade goes in. */
    public static BladePose fist(double t, Frame f, boolean right) {
        // Told from the hand with the blade, which is on the other side.
        double side = right ? -1.0D : 1.0D;
        Key rest = BladePose.rest(WeaponKind.SWORD, f, -side);
        double met = t < HOME ? 0.0D : 0.05D * Math.exp(-(t - HOME) / 1.5D);
        Key there = new Key(mouth(side).add(into(side).scale(0.06D + met)), into(side).scale(-1.0D), new Vec3(0.0D, 0.6D, 0.8D));
        double u = BladePose.smooth((t - TURNS) / (SLIDES - TURNS)) * (1.0D - BladePose.smooth((t - DRAWN) / (OVER - DRAWN)));
        return BladePose.made(rest.toward(there, u), f, 0.0D, BladePose.FIST, false);
    }

    /** One of two; {@code lands} is when it comes down, in ticks. */
    public static BladePose quarter(double t, double lands, Cut before, WeaponKind kind, Frame f, boolean right) {
        double side = right ? 1.0D : -1.0D;
        Arc arc = new Arc(new Vec3(side * 0.73D, 0.68D, 0.0D).normalize(), HIGH, 0.0D, -86.0D);
        BladePose first = swung(Math.min(t, SWUNG), before, kind, f, right);
        Key back = BladePose.at(arc, HIGH, f, side);
        // One a little before the other, so that they cross and do not meet.
        Key high = new Key(new Vec3(side * 0.6D, -0.5D, 1.8D + side * 0.05D), new Vec3(-side * 0.56D, 0.82D, 0.12D).normalize(), new Vec3(side * 0.16D, -0.1D, 0.98D).normalize());
        Key low = BladePose.at(arc, arc.to(), f, side);
        if (t < RAISED) {
            double u = BladePose.smooth((t - SWUNG) / (RAISED - SWUNG));
            return BladePose.made(new Key(first.at(), first.blade(), first.edge()).toward(high, u), f, first.weight() + (CROSS - first.weight()) * u, BladePose.FIST, true);
        }
        if (t < lands - BACK) {
            double shake = 0.02D * Math.sin(t * 5.3D + side) * BladePose.smooth((t - RAISED) / 4.0D);
            return BladePose.made(new Key(high.at().add(shake, -shake * 0.6D, 0.0D), high.blade(), high.edge()), f, CROSS, BladePose.FIST, true);
        }
        if (t < lands - WINDS) {
            double u = BladePose.smooth((t - lands + BACK) / (BACK - WINDS));
            return BladePose.made(high.toward(back, u), f, CROSS + (1.0D - CROSS) * u, BladePose.FIST, true);
        }
        if (t < lands) {
            double u = (t - lands + WINDS) / WINDS;
            return BladePose.made(BladePose.at(arc, HIGH * (1.0D - u * u), f, side), f, 1.0D, BladePose.FIST, true);
        }
        if (t < lands + THROUGH) {
            double u = (t - lands) / THROUGH;
            return BladePose.made(BladePose.at(arc, arc.to() * u * (2.0D - u), f, side), f, 1.0D, BladePose.FIST, true);
        }
        double u = BladePose.smooth((t - LOW) / (OVER - LOW));
        return BladePose.made(low.toward(BladePose.rest(kind, f, side), u), f, 1.0D - u, BladePose.FIST, true);
    }
}

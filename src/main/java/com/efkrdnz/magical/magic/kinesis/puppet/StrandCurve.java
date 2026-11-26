package com.efkrdnz.magical.magic.kinesis.puppet;

import net.minecraft.world.phys.Vec3;

/** The shape a string has in the air. Pure; {@code StrandCurveTest} pins it. */
public final class StrandCurve {
    private static final double DIES = 0.16D;
    private static final double RUNS = 2.4D;
    private static final double TURNS = 3.0D;
    private static final int HALVINGS = 18;

    private StrandCurve() {}

    /** How far down the middle of one hangs, that is this long between ends this far apart. */
    public static double sag(double span, double length) {
        if (length <= span || length < 1.0E-6D) {
            return 0.0D;
        }
        double least = 0.0D;
        double most = 0.5D * length;
        for (int i = 0; i < HALVINGS; i++) {
            double middle = (least + most) * 0.5D;
            if (along(span, middle) < length) {
                least = middle;
            } else {
                most = middle;
            }
        }
        return (least + most) * 0.5D;
    }

    /** How long an arc is that hangs so far down between ends so far apart. */
    private static double along(double span, double sag) {
        double steep = 4.0D * sag / Math.max(span, 1.0E-6D);
        if (steep < 1.0E-4D) {
            return span;
        }
        double root = Math.sqrt(1.0D + steep * steep);
        return span * 0.5D * (root + Math.log(steep + root) / steep);
    }

    /** So many points of it from one end to the other, hanging. */
    public static Vec3[] hung(Vec3 from, Vec3 to, double length, int points) {
        Vec3 way = to.subtract(from);
        Vec3 bow = bow(way).scale(sag(way.length(), length));
        Vec3[] at = new Vec3[points];
        for (int i = 0; i < points; i++) {
            double u = i / (points - 1.0D);
            at[i] = from.add(way.scale(u)).add(bow.scale(4.0D * u * (1.0D - u)));
        }
        return at;
    }

    /** Down, and for one that runs up and down, aside. */
    private static Vec3 bow(Vec3 way) {
        Vec3 down = new Vec3(0.0D, -1.0D, 0.0D);
        if (way.lengthSqr() < 1.0E-8D) {
            return down;
        }
        Vec3 along = way.normalize();
        double steep = Math.abs(along.y);
        Vec3 aside = steep > 0.999D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(along.z, 0.0D, -along.x).normalize();
        return down.lerp(aside, steep * steep * steep).normalize();
    }

    /** A wave on it, so long after it was plucked by so much: how far aside of itself it is there. It is nothing at either end. */
    public static double plucked(double u, double age, double hard) {
        if (age < 0.0D) {
            return 0.0D;
        }
        return hard * Math.exp(-age * DIES) * Math.sin(Math.PI * TURNS * u - age * RUNS) * Math.sin(Math.PI * u);
    }

    /** What is left on one end of one that has been cut: drawn back to it, and curling up. {@code t} from 0 to 1. */
    public static Vec3[] curled(Vec3 from, Vec3 toward, double t, int points) {
        Vec3 way = toward.subtract(from);
        double whole = way.length();
        Vec3 along = whole < 1.0E-6D ? new Vec3(0.0D, -1.0D, 0.0D) : way.scale(1.0D / whole);
        Vec3 a = bow(way);
        Vec3 b = along.cross(a);
        double back = (1.0D - t) * (1.0D - t);
        double wide = Math.min(0.5D, whole * 0.12D) * Math.sin(Math.PI * Math.min(1.0D, t * 0.9D + 0.1D));
        Vec3[] at = new Vec3[points];
        for (int i = 0; i < points; i++) {
            double u = i / (points - 1.0D);
            double turn = u * 11.0D + t * 7.0D;
            at[i] = from.add(along.scale(whole * back * u)).add(a.scale(wide * u * (Math.cos(turn) - t))).add(b.scale(wide * u * Math.sin(turn)));
        }
        return at;
    }
}

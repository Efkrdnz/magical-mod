package com.efkrdnz.magical.magic.kinesis.steel;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One blade of every sword, on its way down: where it is, what is in the plane it falls through, and the cut it leaves
 * in the land. Pure; {@code LongCutTest} pins it.
 *
 * @param feet   where its wielder stands
 * @param way    the way it falls, level
 * @param dip    the way it lies when it is down, in radians above level
 * @param length from the grip to the point
 * @param charge 0 to 1
 * @param hangs  ticks it hangs before it falls
 */
public record LongCut(Vec3 feet, Vec3 way, double dip, double length, double charge, int hangs) {
    /** Ticks to all of it, to where it falls of itself, and a second's worth of its price. */
    public static final int FULL = 100;
    public static final int FALLS_AT = 160;
    /** Over this much of it, it hangs, and can be countered. */
    public static final double WARNS = 0.25D;
    public static final int HANGS = 10;
    private static final int RAISES = 3;
    public static final int FALL = 8;
    /** Ticks the cut in the land runs out along it, and those the blade lies there. */
    public static final int RUNS = 12;
    public static final int LIES = 14;
    /** Ticks the picture is cut for. */
    public static final int PARTED = 16;
    /** No block nearer than this, so that its wielder stands on something. */
    public static final double FROM = 4.0D;
    public static final int CAP = 2600;
    /** How far over the blade, where it lies, the land is still cut. */
    public static final int OVER = 24;
    /** What the ground may be and be cut. */
    public static final float HARDEST = 5.0F;
    /** The hands it leaves are tired for so long. */
    public static final int RESTS = 200;

    private static final double SHORT = 2.5D;
    private static final double SHORT_A_SWORD = 0.45D;
    private static final double LONG = 40.0D;
    private static final double LONG_A_SWORD = 5.0D;
    private static final double RAISED = Math.toRadians(104.0D);
    private static final double STEEPEST = Math.toRadians(30.0D);
    private static final double HIGHEST = Math.toRadians(14.0D);
    private static final double GRIP_UP = 2.4D;
    private static final double GRIP_DOWN = 0.85D;
    private static final double GRIP_RAISED = 1.15D;
    private static final double GRIP_OUT = 1.5D;
    private static final double STEP = 0.7D;
    private static final double SLACK = 1.5D;

    public static LongCut of(Vec3 feet, Vec3 look, double length, double charge) {
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        Vec3 way = flat.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        double up = Math.asin(Math.max(-1.0D, Math.min(1.0D, look.y)));
        return new LongCut(feet, way, Math.max(-STEEPEST, Math.min(HIGHEST, up)), length, charge, charge > WARNS ? HANGS : RAISES);
    }

    public static double charge(double ticks) {
        return Math.max(0.0D, Math.min(1.0D, ticks / FULL));
    }

    /** How long it is after so much of it, of so many swords. */
    public static double length(double charge, int swords) {
        double least = SHORT + SHORT_A_SWORD * swords;
        return least + (LONG + LONG_A_SWORD * swords - least) * charge;
    }

    /** From its edge to its back. */
    public static double width(double charge) {
        return 0.5D + 4.5D * Math.max(0.0D, Math.min(1.0D, charge));
    }

    /** What it lands, of the last blow of One Blade. */
    public double force() {
        return 0.5D + charge;
    }

    public int lands() {
        return hangs + FALL;
    }

    public int over() {
        return lands() + LIES;
    }

    /** How far it is above level after so many ticks, in radians. */
    public double angle(double t) {
        double u = Math.max(0.0D, Math.min(1.0D, (t - hangs) / FALL));
        return RAISED + (dip - RAISED) * Math.pow(u, 2.2D);
    }

    public Vec3 grip(double t) {
        double u = Math.max(0.0D, Math.min(1.0D, (t - hangs) / FALL));
        return feet.add(way.scale(GRIP_RAISED + (GRIP_OUT - GRIP_RAISED) * u)).add(0.0D, GRIP_UP + (GRIP_DOWN - GRIP_UP) * u, 0.0D);
    }

    /** The way its point is, and the way its edge is. */
    public Vec3 blade(double t) {
        double a = angle(t);
        return way.scale(Math.cos(a)).add(0.0D, Math.sin(a), 0.0D);
    }

    public Vec3 edge(double t) {
        double a = angle(t);
        return way.scale(Math.sin(a)).add(0.0D, -Math.cos(a), 0.0D);
    }

    public Vec3 side() {
        return new Vec3(-way.z, 0.0D, way.x);
    }

    /** How far to its right something is. */
    public double across(Vec3 at) {
        return at.subtract(feet).dot(side());
    }

    public double along(Vec3 at) {
        return (at.x - feet.x) * way.x + (at.z - feet.z) * way.z;
    }

    /** How wide to either side of its plane it strikes. */
    public double reaches() {
        return 0.5D + 0.22D * width(charge);
    }

    /** Whether it has come down on this between these two ticks. */
    public boolean meets(AABB box, double before, double now) {
        Vec3 centre = box.getCenter();
        double half = Math.max(box.getXsize(), box.getZsize()) * 0.5D;
        Vec3 grip = grip(lands());
        double along = along(centre);
        if (Math.abs(across(centre)) > reaches() + half || along < -half || along > length + GRIP_OUT + half) {
            return false;
        }
        double out = Math.max(0.4D, along - GRIP_OUT * 0.5D);
        double top = Math.atan2(box.maxY - grip.y, out);
        double bottom = Math.atan2(box.minY - grip.y, out);
        double low = angle(now);
        if (now >= lands()) {
            // It goes into the ground.
            low -= Math.atan2(depth(along) + SLACK, out);
        }
        return top >= low && bottom <= angle(before) + 0.05D;
    }

    // ---- the land ----

    /** How far under the surface it goes, this far along. */
    public double depth(double along) {
        double u = Math.max(0.0D, Math.min(1.0D, along / Math.max(1.0D, length)));
        return (2.0D + 5.0D * charge) * (1.0D - 0.75D * u);
    }

    /** How many blocks wide: 1 to 3. */
    public int wide() {
        return 1 + (int) Math.round(2.0D * charge);
    }

    /** How high its lower side lies, this far along, over nothing at all. */
    public double line(double along) {
        return feet.y + Math.max(0.0D, along) * Math.tan(dip);
    }

    /** How far along it has been cut by this tick. */
    public double cutTo(double t) {
        double u = Math.max(0.0D, Math.min(1.0D, (t - lands()) / RUNS));
        return t < lands() ? 0.0D : FROM + (length - FROM) * u;
    }

    /** One column of the cut: the block it is in, seen from above, and how far along it is. */
    public record Column(int x, int z, double along) {}

    /** Those from so far along to so far, nearest first, each once. */
    public List<Column> columns(double from, double to) {
        List<Column> columns = new ArrayList<>();
        Vec3 side = side();
        int wide = wide();
        for (int i = (int) Math.ceil(Math.max(FROM, from) / STEP); i * STEP < to && i * STEP <= length; i++) {
            double along = i * STEP;
            for (int j = 0; j < wide; j++) {
                Vec3 at = feet.add(way.scale(along)).add(side.scale(j - (wide - 1) * 0.5D));
                Column column = new Column((int) Math.floor(at.x), (int) Math.floor(at.z), along);
                if (columns.stream().skip(Math.max(0, columns.size() - 4L * wide)).noneMatch(each -> each.x == column.x && each.z == column.z)) {
                    columns.add(column);
                }
            }
        }
        return columns;
    }
}

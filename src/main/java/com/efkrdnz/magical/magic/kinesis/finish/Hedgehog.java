package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.easeOut;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The swords that go into a body one by one, from every side, and come out of it all at once. Those of several
 * bodies take turns. Pure; {@code HedgehogTest} pins it.
 */
public final class Hedgehog {
    private static final double GOLDEN = Math.PI * (3.0D - Math.sqrt(5.0D));
    /** Ticks: one comes, and goes in, and all of them are out. */
    private static final double COMES = 6.0D;
    private static final double GOES_IN = 1.5D;
    private static final double OUT = 3.0D;
    private static final double GONE = 9.0D;
    /** Of the work, over which they go in. */
    private static final double ALL_IN = 0.82D;
    /** Of a sword, how deep it is in. */
    private static final double DEEP = 0.4D;
    private static final double JOLT = 0.12D;
    private static final double JOLTED = 2.2D;

    /**
     * One sword of it, on its body's stage.
     *
     * @param at     its grip
     * @param blade  the way its point is
     * @param length how much of it there is, of 1
     * @param weight how far it is from where it stands: 0 there, 1 here
     */
    public record Pin(Vec3 at, Vec3 blade, double length, double weight) {}

    private final FinishShow show;
    private final AABB core;
    private int count = 1;
    private int all = 1;
    private double reach = 1.4D;

    Hedgehog(FinishShow show) {
        this.show = show;
        this.core = show.body.core();
    }

    /** How many are for this body, of how many in all, and how long they are. */
    void armed(int count, int all, double length) {
        this.count = Math.max(1, count);
        this.all = Math.max(this.count, all);
        // Not so long that the body is nothing beside it.
        this.reach = Math.min(length, Math.max(1.3D, 1.1D * Math.max(core.getYsize(), core.getXsize())));
    }

    /** When one is in, in ticks. */
    double in(int index) {
        double share = (show.among.at() + index * show.among.count() + 1.0D) / Math.max(all, show.among.count());
        return show.grab() + ALL_IN * share * (show.grip.climax() - show.grab());
    }

    double[] beats() {
        double[] beats = new double[count];
        for (int i = 0; i < count; i++) {
            beats[i] = (in(i) - show.grab()) / (show.grip.climax() - show.grab());
        }
        return beats;
    }

    /** Into the body, from where a sword is: from above more than from under, and never from straight before its wielder. */
    public Vec3 way(int index) {
        double y = 0.85D - 1.25D * (index + 0.5D) / count;
        double flat = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
        double round = index * GOLDEN + 0.5D + show.among.at();
        return new Vec3(Math.sin(round) * flat, y, Math.cos(round) * flat).scale(-1.0D).normalize();
    }

    /** Where in the body it ends. */
    private Vec3 heart(int index) {
        double round = index * GOLDEN * 1.7D;
        Vec3 middle = core.getCenter();
        return middle.add(Math.sin(round) * core.getXsize() * 0.14D, (count < 2 ? 0.0D : (index % 3 - 1) * 0.2D) * core.getYsize(), Math.cos(round) * core.getZsize() * 0.14D);
    }

    /** How far outside of its heart a body ends, that way. */
    private double skin(Vec3 way) {
        double x = core.getXsize() * 0.5D / Math.max(1.0E-3D, Math.abs(way.x));
        double y = core.getYsize() * 0.5D / Math.max(1.0E-3D, Math.abs(way.y));
        double z = core.getZsize() * 0.5D / Math.max(1.0E-3D, Math.abs(way.z));
        return Math.min(x, Math.min(y, z));
    }

    public Pin pin(int index, double t) {
        Vec3 way = way(index);
        double skin = skin(way);
        // From the heart back to the grip: in, and where it hangs before it.
        double inside = skin + reach * (1.0D - DEEP);
        double hangs = skin + reach * 1.25D;
        double at = in(index);
        double back = hangs + 1.6D * (1.0D - smooth((t - (at - COMES)) / (COMES - GOES_IN)));
        double go = (t - (at - GOES_IN)) / GOES_IN;
        // Drawn back a little before it goes.
        back += 0.18D * reach * smooth((t - (at - GOES_IN - 2.0D)) / 2.0D);
        double far = go <= 0.0D ? back : Together.rush(back, inside, Math.min(1.0D, go));
        double since = show.after(t);
        double length = smooth((t - (at - COMES)) / 3.0D);
        double weight = smooth((t - (at - COMES)) / (COMES - GOES_IN - 1.0D));
        if (since > 0.0D) {
            far = inside + (hangs * 1.6D - inside) * easeOut(since / OUT);
            weight = 1.0D - smooth((since - OUT) / GONE);
            length = 1.0D - smooth((since - OUT - 1.0D) / (GONE - OUT - 1.0D));
        }
        return new Pin(heart(index).subtract(way.scale(far)).add(jolt(t)), way, Math.max(0.0D, length), weight);
    }

    /** Where one goes in. */
    public Vec3 mouth(int index, double t) {
        return heart(index).subtract(way(index).scale(skin(way(index)))).add(jolt(t));
    }

    /** How long they are by then. */
    public double reach() {
        return reach;
    }

    /** What those that have gone in have shoved it by. */
    Vec3 jolt(double t) {
        Vec3 by = Vec3.ZERO;
        for (int i = 0; i < count; i++) {
            double since = t - in(i);
            if (since >= 0.0D) {
                by = by.add(way(i).scale(JOLT * Math.exp(-since / JOLTED) * Math.sin(Math.min(Math.PI * 0.5D, since * 1.4D))));
            }
        }
        return by;
    }
}

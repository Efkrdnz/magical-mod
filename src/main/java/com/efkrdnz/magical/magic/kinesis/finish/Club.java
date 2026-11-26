package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.about;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The last of several bodies is taken by the legs and swung round the wielder through all the others, each
 * of which goes as it is met, and is then thrown after them.
 */
final class Club extends Together {
    private static final Vec3 SIDE = new Vec3(1.0D, 0.0D, 0.0D);
    /** Radians it is drawn back first, and goes on past the last of them. */
    private static final double BACK = 0.22D;
    private static final double PAST = 0.55D;
    /** Ticks from the climax. */
    private static final double FROM = -1.5D;
    private static final double TO = 6.0D;
    private static final double FASTER = 1.3D;
    private static final double FLIES = 0.95D;

    private final boolean isClub;

    Club(FinishShow show) {
        super(show);
        this.isClub = among.isLast();
    }

    /** How far round it has been swung from where it was, to the left. */
    double swung(double t) {
        double since = t - show.grip.climax();
        double back = -BACK * smooth(show.work(t) / 0.7D);
        if (since <= FROM) {
            return back;
        }
        double u = Math.min(1.0D, (since - FROM) / (TO - FROM));
        return back + (among.sweep() + PAST - back) * Math.pow(u, FASTER);
    }

    @Override
    double released(int piece) {
        if (isClub) {
            return TO;
        }
        double u = Math.pow((among.swept() + BACK) / (among.sweep() + PAST + BACK), 1.0D / FASTER);
        return Math.max(0.0D, FROM + (TO - FROM) * u);
    }

    @Override
    double leave() {
        return TO + 1.0D;
    }

    @Override
    Vec3 thrown() {
        Vec3 left = left(show);
        Vec3 away = ahead(show);
        return (isClub ? left.scale(0.8D).add(away.scale(0.5D)).add(0.0D, 0.3D, 0.0D)
                : left.scale(0.62D).add(away.scale(0.55D)).add(0.0D, 0.42D, 0.0D)).normalize().scale(FLIES);
    }

    @Override
    Vec3 bend(Vec3 point, boolean isHead, double t) {
        return isClub ? carried(point, t) : point;
    }

    /** Head outward, and round the wielder. */
    private Vec3 carried(Vec3 point, double t) {
        return about(tilted(point, t), show.viewer, FinishShow.UP, swung(t));
    }

    private Vec3 tilted(Vec3 point, double t) {
        double over = Math.PI * 0.5D * smooth(show.work(t) / 0.5D);
        return about(point, centre, show.isTall ? SIDE : FinishShow.UP, over);
    }

    @Override
    FinishHands.Hand hand(boolean isRight, double t, Vec3 home, double homeSize) {
        if (!isRight || !isClub) {
            return null;
        }
        AABB whole = body.whole();
        AABB core = body.core();
        double size = Math.max(0.5D, Math.min(2.0D, show.isTall ? core.getXsize() * 1.6D : core.getZsize() * 1.6D));
        Vec3 at = show.isTall ? new Vec3(centre.x + size * 0.2D, whole.minY + whole.getYsize() * 0.2D, core.minZ - size * 0.12D)
                : new Vec3(core.maxX - core.getXsize() * 0.15D, core.maxY + size * 0.1D, centre.z - size * 0.16D);
        Vec3 palm = show.isTall ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(0.0D, -1.0D, 0.0D);
        Vec3 fingers = show.isTall ? new Vec3(-1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 0.0D, 1.0D);
        double shut = smooth(t / show.grab()) * (1.0D - smooth((show.after(t) - TO) / 1.5D));
        Vec3 to = carried(at, t);
        return new FinishHands.Hand(to, carried(at.add(palm), t).subtract(to), carried(at.add(fingers), t).subtract(to), size,
                Fingers.curl(0.08F + 0.5F * (float) shut));
    }
}

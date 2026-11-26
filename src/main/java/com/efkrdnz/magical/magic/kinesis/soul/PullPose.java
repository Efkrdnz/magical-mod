package com.efkrdnz.magical.magic.kinesis.soul;

import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import net.minecraft.world.phys.Vec3;

/**
 * Where a hand is that takes a soul: it draws back open, flies at the chest, sinks in to the wrist, closes,
 * tugs against what will not come, and then comes away with it. Places are the caller's own; the pose only
 * goes between them. Pure; {@code PullPoseTest} pins it.
 *
 * @param home 1 wholly at its post, 0 wholly in this
 * @param arm  0 to 1, how much of the arm behind it is seen
 */
public record PullPose(Vec3 at, Vec3 palm, Vec3 fingers, Fingers joints, double scale, double home, double arm) {
    /** The tick the fingers are in. */
    public static final float IN = 5.0F;
    /** And the one the soul starts to come. */
    public static final float CLOSED = 9.0F;
    /** Ticks it takes to come all the way. */
    public static final float COMES = 11.0F;
    private static final float DRAWN = 1.8F;
    private static final float HOMING = 10.0F;
    private static final double BIG = 1.5D;
    private static final double DEEP = 0.3D;
    private static final double BACK = 0.5D;

    private static final Fingers GRIP = new Fingers(1.15F, 1.2F, 1.15F, 1.2F, 0.3F, 0.8F, 0.8F);
    private static final Fingers OPEN = Fingers.curl(0.06F);

    /** On its way, and in: {@code t} ticks since the button. */
    public static PullPose reach(float t, Vec3 post, Vec3 chest, double rest) {
        Vec3 way = way(post, chest);
        double big = rest * BIG;
        Vec3 drawn = post.subtract(way.scale(BACK));
        Vec3 in = chest.subtract(way.scale((0.5D - DEEP) * big));
        if (t < DRAWN) {
            double u = smooth(t / DRAWN);
            return new PullPose(post.lerp(drawn, u), way, up(way), Fingers.CLAWED, rest + (big - rest) * u, 1.0D - u, u);
        }
        if (t < IN) {
            double u = (t - DRAWN) / (IN - DRAWN);
            return new PullPose(drawn.lerp(in, u * u), way, up(way), Fingers.CLAWED, big, 0.0D, 1.0D);
        }
        double u = smooth((t - IN) / (CLOSED - IN));
        double tug = 0.07D * Math.sin(t * 3.1D) * u;
        return new PullPose(in.subtract(way.scale(tug + 0.12D * u)), way, up(way), Fingers.CLAWED.toward(GRIP, u), big, 0.0D, 1.0D);
    }

    /** There was nothing there to take: out, shut on air, and home. */
    public static PullPose miss(float t, Vec3 post, Vec3 far, double rest) {
        Vec3 way = way(post, far);
        double big = rest * BIG;
        if (t < IN) {
            double u = smooth(t / IN);
            return new PullPose(post.lerp(far, u), way, up(way), Fingers.CLAWED, rest + (big - rest) * u, 1.0D - u, u);
        }
        double shut = smooth((t - IN) / 2.0F);
        double u = smooth((t - IN - 2.0F) / 5.0F);
        return new PullPose(far.lerp(post, u), way, up(way), Fingers.CLAWED.toward(GRIP, shut), big + (rest - big) * u, u, 1.0D - u);
    }

    /** Holding a soul whose chest is there. */
    public static PullPose hold(float t, Vec3 post, Vec3 chest, double strain, double rest) {
        Vec3 way = way(post, chest);
        double big = rest * BIG;
        double shake = strain * 0.06D;
        Vec3 at = chest.subtract(way.scale(0.34D * big)).add(shake * Math.sin(t * 4.3D), shake * Math.cos(t * 5.1D), shake * Math.sin(t * 3.7D));
        return new PullPose(at, way, up(way), GRIP, big, 0.0D, 1.0D);
    }

    /** Let go of there, {@code t} ticks ago. */
    public static PullPose letGo(float t, Vec3 post, Vec3 from, double rest) {
        Vec3 way = way(post, from);
        double open = smooth(t / 2.5F);
        double u = smooth((t - 2.0F) / HOMING);
        double big = rest * BIG;
        return new PullPose(from.subtract(way.scale(0.34D * big)).lerp(post, u), way, up(way), GRIP.toward(OPEN, open),
                big + (rest - big) * u, u, 1.0D - u);
    }

    /** Whether a hand that let go so long ago is at its post again. */
    public static boolean isHome(float t) {
        return t >= HOMING + 2.0F;
    }

    private static Vec3 way(Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        return way.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : way.normalize();
    }

    private static Vec3 up(Vec3 way) {
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D).subtract(way.scale(way.y));
        return up.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : up.normalize();
    }

    private static double smooth(double t) {
        double u = Math.max(0.0D, Math.min(1.0D, t));
        return u * u * (3.0D - 2.0D * u);
    }
}

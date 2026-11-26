package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.about;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bodies, or one, drawn to one point with no hand on them and kneaded there into a ball, each the side of it that it came from. */
final class Mash extends Together {
    private static final double[] BEATS = {0.42D, 0.7D};
    private static final double LEAST = 0.22D;
    private static final double PACKED = 0.64D;
    private static final double FAR = 1.7D;
    /** Of the ball, how far from the middle of it a body is. */
    private static final double SEAT = 0.4D;
    private static final double TURNS = 1.7D;

    private final double radius;
    private final double reach;

    Mash(FinishShow show) {
        super(show);
        this.radius = Math.max(LEAST, PACKED * Math.cbrt(Math.max(among.bulk(), Among.volume(body.core()))));
        AABB whole = body.whole();
        this.reach = Math.max(0.2D, 0.5D * Math.sqrt(whole.getXsize() * whole.getXsize() + whole.getYsize() * whole.getYsize() + whole.getZsize() * whole.getZsize()));
    }

    /** Of the ball, at a moment. */
    double radius(double t) {
        return radius * (1.0D - 0.14D * smooth(show.after(t) / 1.5D));
    }

    /** How much of a ball it is. */
    double packed(double t) {
        double u = show.work(t);
        return 0.42D * smooth((u - 0.2D) / 0.22D) + 0.3D * smooth((u - 0.55D) / 0.15D) + 0.28D * smooth((u - 0.82D) / 0.18D);
    }

    /** Pressed, and giving back. */
    double pressed(double t) {
        double all = 0.0D;
        for (double beat : BEATS) {
            double since = (show.work(t) - beat) / 0.12D;
            all += since < 0.0D ? Math.exp(-since * since * 2.0D) : Math.exp(-since * 1.2D) * Math.cos(since * 2.2D);
        }
        return all + 0.8D * smooth((show.work(t) - 0.85D) / 0.15D) * Math.exp(-show.after(t) * 0.8D);
    }

    @Override
    Vec3 heart(double t) {
        return show.meet.lerp(near(FAR + radius * 1.6D), drawn(t));
    }

    private double drawn(double t) {
        return smooth(show.work(t) / 0.42D);
    }

    @Override
    double[] beats() {
        return BEATS.clone();
    }

    @Override
    double released(int piece) {
        return show.grip == Grip.ONE ? 4.0D : 5.5D;
    }

    @Override
    double leave() {
        return show.grip == Grip.ONE ? 5.0D : 7.0D;
    }

    @Override
    Vec3 bend(Vec3 point, boolean isHead, double t) {
        Vec3 off = centre.subtract(show.meet);
        double far = off.length();
        Vec3 seat = far < 0.05D ? Vec3.ZERO : off.scale(1.0D / far);
        double drawn = drawn(t);
        double packed = packed(t);
        double radius = radius(t);
        Vec3 d = point.subtract(centre);
        Vec3 turned = about(d, Vec3.ZERO, FinishShow.UP, (among.at() % 2 == 0 ? TURNS : -TURNS) * packed);
        Vec3 rigid = off.scale(1.0D - drawn).add(seat.scale(radius * SEAT * drawn)).add(turned);
        Vec3 ball = seat.scale(radius * SEAT).add(rounded(turned, radius));
        if (ball.length() > radius) {
            ball = ball.normalize().scale(radius);
        }
        Vec3 to = rigid.lerp(ball, packed);
        Vec3 across = left(show);
        double pressed = pressed(t) * drawn;
        double along = to.dot(across);
        Vec3 rest = to.subtract(across.scale(along));
        return heart(t).add(across.scale(along * (1.0D - 0.26D * pressed))).add(rest.scale(1.0D + 0.12D * pressed));
    }

    /** What is in the middle of a body is pushed out, or the ball would be a skin of fingers. */
    private Vec3 rounded(Vec3 d, double radius) {
        double far = d.length();
        return far < 1.0E-6D ? d : d.scale(radius * Math.sqrt(Math.min(1.0D, far / reach)) / far);
    }

    /** Two palms before the wielder that close on nothing, or a hand that does. */
    @Override
    FinishHands.Hand hand(boolean isRight, double t, Vec3 home, double homeSize) {
        double up = 0.42D + 0.12D * smooth(show.work(t));
        double press = 0.25D * packed(t) + 0.12D * pressed(t);
        if (show.grip == Grip.ONE) {
            float shut = 0.05F + 0.95F * (float) Math.min(1.0D, 0.85D * packed(t) + 0.15D * Math.max(0.0D, pressed(t)));
            Vec3 at = home.add(-0.15D, up, 0.35D);
            return new FinishHands.Hand(at, new Vec3(0.55D, 0.1D, 0.83D).normalize(), FinishShow.UP, homeSize * 1.2D, Fingers.curl(shut));
        }
        double side = isRight ? -1.0D : 1.0D;
        Vec3 at = home.add(side * (0.3D - press), up, 0.45D);
        Vec3 palm = new Vec3(-side, 0.0D, 0.25D).normalize();
        Vec3 fingers = new Vec3(0.0D, 0.85D, 0.5D).normalize();
        Fingers joints = Fingers.curl(0.12F).toward(Fingers.CLAWED, smooth(show.work(t) / 0.4D)).toward(Fingers.curl(0.55F), 0.8D * packed(t));
        return new FinishHands.Hand(at, palm, fingers, homeSize * 1.15D, joints);
    }
}

package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.about;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import net.minecraft.world.phys.Vec3;

/** Bodies laid on one another like logs and pressed flat: between two palms, or by one against nothing. */
final class Stack extends Together {
    private static final double[] BEATS = {0.55D, 0.78D};
    private static final double FLAT = 0.1D;
    private static final double SPREAD = 0.6D;
    private static final double FAR = 2.1D;
    private static final Vec3 FRONT = new Vec3(0.0D, 0.0D, 1.0D);

    private final double tall;

    Stack(FinishShow show) {
        super(show);
        this.tall = Math.max(Among.thick(body), among.stack());
    }

    @Override
    Vec3 heart(double t) {
        return show.meet.lerp(near(FAR + among.wide() * 0.5D), smooth(show.work(t) / 0.4D));
    }

    @Override
    double[] beats() {
        return BEATS.clone();
    }

    @Override
    double released(int piece) {
        return show.grip == Grip.ONE ? 4.5D : 6.5D;
    }

    @Override
    double leave() {
        return show.grip == Grip.ONE ? 5.0D : 7.0D;
    }

    /** How much of its height the stack still has. */
    double pressed(double t) {
        double u = show.work(t);
        if (u < 0.42D) {
            return 1.0D;
        }
        if (u < BEATS[0]) {
            return rush(1.0D, 0.6D, (u - 0.42D) / (BEATS[0] - 0.42D));
        }
        if (u < 0.65D) {
            return mix(0.6D, 0.7D, (u - BEATS[0]) / 0.1D);
        }
        if (u < BEATS[1]) {
            return rush(0.7D, 0.34D, (u - 0.65D) / (BEATS[1] - 0.65D));
        }
        if (u < 0.87D) {
            return mix(0.34D, 0.44D, (u - BEATS[1]) / 0.09D);
        }
        return rush(0.44D, FLAT, (u - 0.87D) / 0.13D);
    }

    /** What stays where it is as the rest is pressed. */
    private double fixed() {
        return show.grip == Grip.ONE ? show.meet.y - tall * 0.5D : show.meet.y;
    }

    @Override
    Vec3 bend(Vec3 point, boolean isHead, double t) {
        double laid = smooth(show.work(t) / 0.32D);
        double quarter = Math.PI * 0.5D * (among.at() % 2 == 0 ? 1.0D : -1.0D);
        Vec3 lying = show.isTall ? about(point, centre, FRONT, quarter * laid) : point;
        double high = show.meet.y - tall * 0.5D + among.below() + Among.thick(body) * 0.5D;
        Vec3 heart = heart(t);
        Vec3 to = lying.add(new Vec3(heart.x, high, heart.z).subtract(centre).scale(smooth(show.work(t) / 0.4D)));
        double pressed = pressed(t);
        double wide = 1.0D + SPREAD * (1.0D - pressed);
        double y = fixed() + (to.y - fixed()) * pressed;
        return pressed >= 1.0D ? to : new Vec3(heart.x + (to.x - heart.x) * wide, y, heart.z + (to.z - heart.z) * wide);
    }

    @Override
    FinishHands.Hand hand(boolean isRight, double t, Vec3 home, double homeSize) {
        if (!isRight && show.grip != Grip.ONE) {
            return palm(-1.0D, t);
        }
        return palm(1.0D, t);
    }

    /** A palm above it, or beneath. */
    private FinishHands.Hand palm(double above, double t) {
        double size = Math.max(0.8D, Math.min(3.2D, among.wide() * 1.35D));
        double edge = show.meet.y + above * tall * 0.5D;
        double clear = 0.5D * (1.0D - smooth(show.work(t) / 0.42D));
        double y = fixed() + (edge - fixed()) * pressed(t) + above * (0.1D * size + clear);
        Vec3 at = new Vec3(heart(t).x, y, heart(t).z).subtract(ahead(show).scale(size * 0.16D));
        return new FinishHands.Hand(at, new Vec3(0.0D, -above, 0.0D), ahead(show), size, Fingers.curl(0.04F));
    }
}

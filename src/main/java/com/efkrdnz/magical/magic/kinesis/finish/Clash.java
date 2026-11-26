package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.about;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Two bodies, one in each hand: drawn apart, smashed together, drawn apart again, and smashed together and
 * crushed into one another. Or only their heads are, with the rest of them hanging from the hands.
 */
final class Clash extends Together {
    private static final double[] BEATS = {0.5D, 0.82D};
    /** Where the heads meet, over the middle of the bodies. */
    private static final double HEADS = 0.45D;
    private static final double SWING = 0.9D;
    /** How much of what meets is left of it, along the way it came. */
    private static final double CRUSHED = 0.52D;

    private final boolean isHeads;
    /** The middle of what meets the other, and half of it across. */
    private final Vec3 middle;
    private final double half;

    Clash(FinishShow show) {
        super(show);
        this.isHeads = show.finisher == Finisher.KNOCK;
        AABB what = isHeads && body.hasHead() ? body.head() : body.core();
        this.middle = what.getCenter();
        this.half = Math.max(0.1D, what.getXsize() * 0.5D);
    }

    @Override
    double[] beats() {
        return BEATS.clone();
    }

    @Override
    double released(int piece) {
        return isHeads ? piece == 1 ? 0.0D : 6.0D : 5.0D;
    }

    @Override
    double leave() {
        return 7.0D;
    }

    private Vec3 meet() {
        return isHeads ? show.meet.add(0.0D, HEADS, 0.0D) : show.meet;
    }

    /** How far its middle is from where they meet, along {@link #side}. */
    double off(double t) {
        double u = show.work(t);
        double own = Math.max(half, middle.subtract(meet()).dot(side()));
        double ready = Math.max(own, half + 0.85D);
        double crushed = half * CRUSHED;
        if (u < 0.34D) {
            return mix(own, ready, u / 0.34D);
        }
        if (u < BEATS[0]) {
            return rush(ready, half * 0.92D, (u - 0.34D) / (BEATS[0] - 0.34D));
        }
        if (u < 0.68D) {
            return mix(half * 0.92D, half + 0.6D, (u - BEATS[0]) / (0.68D - BEATS[0]));
        }
        if (u < BEATS[1]) {
            return rush(half + 0.6D, half * 0.8D, (u - 0.68D) / (BEATS[1] - 0.68D));
        }
        double tremble = u < 1.0D ? Math.sin(t * 4.3D) * 0.02D * half : 0.0D;
        return mix(half * 0.8D, crushed, (u - BEATS[1]) / (1.0D - BEATS[1])) + tremble;
    }

    /** How much of its length it still has, along {@link #side}. */
    private double squash(double t) {
        return Math.max(CRUSHED, Math.min(1.0D, off(t) / half));
    }

    private Vec3 placed(double t) {
        Vec3 to = meet().add(side().scale(off(t)));
        return middle.lerp(to, smooth(show.work(t) / 0.3D));
    }

    @Override
    Vec3 bend(Vec3 point, boolean isHead, double t) {
        Vec3 at = placed(t);
        if (isHeads && !isHead) {
            Vec3 neck = show.ownNeck();
            double faster = off(t) - off(t - 1.0D);
            double lag = Math.max(-0.8D, Math.min(0.8D, -faster * SWING)) + Math.sin(t * 0.5D) * 0.07D * show.work(t);
            return about(point, neck, side().cross(FinishShow.UP), lag).add(at.subtract(middle));
        }
        return crushed(point.subtract(middle), t).add(at);
    }

    private Vec3 crushed(Vec3 d, double t) {
        Vec3 side = side();
        double squash = squash(t);
        double gone = smooth((show.work(t) - BEATS[1]) / (1.0D - BEATS[1]));
        // Each is ground round the other way, so that what is left is of both and not one in the other's place.
        double grind = isHeads ? 0.0D : gone * 0.62D + Math.sin((show.work(t) - BEATS[1]) * 34.0D) * 0.16D * gone;
        Vec3 turned = about(d, Vec3.ZERO, side, grind);
        double along = turned.dot(side);
        Vec3 rest = turned.subtract(side.scale(along));
        double bulge = Math.max(0.0D, 1.0D - squash) * (isHeads ? 0.32D : 0.55D);
        return side.scale(along * squash).add(rest.x * (1.0D + bulge), rest.y * (1.0D - bulge * 0.4D * gone), rest.z * (1.0D + bulge));
    }

    /** A palm behind it, driving it at the other. */
    @Override
    FinishHands.Hand hand(boolean isRight, double t, Vec3 home, double homeSize) {
        Vec3 side = side();
        AABB what = isHeads ? body.head() : body.torso();
        double size = isHeads ? Math.max(0.4D, Math.max(what.getYsize(), what.getZsize()) * 1.6D)
                : Math.max(0.5D, Math.min(2.6D, Math.max(body.core().getYsize() * 1.05D, what.getZsize() * 1.6D)));
        double behind = half * squash(t) + 0.1D * size;
        Vec3 at = placed(t).add(side.scale(behind)).subtract(ahead(show).scale(size * 0.16D));
        double open = show.after(t) - released(0);
        float shut = (float) (smooth(t / show.grab()) * (1.0D - smooth(open / 2.0D)));
        return new FinishHands.Hand(at, side.scale(-1.0D), ahead(show), size, Fingers.curl(0.1F + 0.36F * shut + 0.14F * (float) (1.0D - squash(t)) * shut));
    }
}

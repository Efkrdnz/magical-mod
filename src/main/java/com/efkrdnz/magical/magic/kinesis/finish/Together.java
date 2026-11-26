package com.efkrdnz.magical.magic.kinesis.finish;

import net.minecraft.world.phys.Vec3;

/**
 * Bodies that die of one another, or into one another: each is on a stage of its own and only the place
 * they meet is common to them, so whatever one does is said of that. Pure; {@code TogetherTest} pins it.
 */
abstract class Together {
    private static final double[] NO_BEATS = {};

    final FinishShow show;
    final Anatomy body;
    final Among among;
    final Vec3 centre;

    Together(FinishShow show) {
        this.show = show;
        this.body = show.body;
        this.among = show.among;
        this.centre = body.core().getCenter();
    }

    /** Null for a finisher that is each body's own. */
    static Together of(FinishShow show) {
        return switch (show.finisher) {
            case CLASH, KNOCK -> new Clash(show);
            case MASH -> new Mash(show);
            case STACK -> new Stack(show);
            case CLUB -> new Club(show);
            default -> null;
        };
    }

    abstract Vec3 bend(Vec3 point, boolean isHead, double t);

    abstract FinishHands.Hand hand(boolean isRight, double t, Vec3 home, double homeSize);

    /** Ticks after the climax that a piece is held. */
    abstract double released(int piece);

    /** Ticks after the climax that the hands are at it. */
    double leave() {
        return 8.0D;
    }

    /** What it is let go with, in blocks a tick. */
    Vec3 thrown() {
        return Vec3.ZERO;
    }

    /** When something is struck before the climax, as shares of the work. */
    double[] beats() {
        return NO_BEATS;
    }

    /** Where they are brought to, at a moment. */
    Vec3 heart(double t) {
        return show.meet;
    }

    /** Before the wielder, no further than {@code far} from their eyes. */
    Vec3 near(double far) {
        Vec3 off = show.meet.subtract(show.viewer);
        double now = Math.sqrt(off.x * off.x + off.z * off.z);
        return now <= far ? show.meet : show.meet.subtract(ahead(show).scale(now - far));
    }

    /** From the wielder to where they meet, level. */
    static Vec3 ahead(FinishShow show) {
        return level(show.meet.subtract(show.viewer), new Vec3(0.0D, 0.0D, 1.0D));
    }

    /** The wielder's left. */
    static Vec3 left(FinishShow show) {
        return FinishShow.UP.cross(ahead(show));
    }

    /** From where they meet to this one, level. */
    Vec3 side() {
        return level(centre.subtract(show.meet), left(show).scale(among.at() == 0 ? 1.0D : -1.0D));
    }

    static Vec3 level(Vec3 way, Vec3 otherwise) {
        Vec3 flat = new Vec3(way.x, 0.0D, way.z);
        return flat.lengthSqr() < 1.0E-4D ? otherwise : flat.normalize();
    }

    static double mix(double from, double to, double u) {
        return from + (to - from) * FinishShow.smooth(u);
    }

    /** Faster and faster. */
    static double rush(double from, double to, double u) {
        double v = Math.max(0.0D, Math.min(1.0D, u));
        return from + (to - from) * v * v;
    }
}

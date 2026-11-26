package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.about;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Limb;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A body that comes apart with no hand on it: lifted off its feet, spread, and its limbs and head taken off
 * it, one after another by two open palms or all at once by a snap. Piece 0 is the trunk, 1 the head and
 * the rest the limbs, in the order of {@link Anatomy#limbs}. One that has neither goes to bits. Pure;
 * {@code TornTest} pins it.
 */
final class Torn {
    /** Ticks from one limb to the next, and from the first to the head at the most. */
    private static final double STEP = 1.6D;
    private static final double ALL = 7.0D;
    /** For one hand, which has not so long. */
    private static final double SHORT = 4.0D;
    /** Ticks a piece is drawn on from where it was before it is thrown. */
    private static final double FLIES = 2.0D;
    private static final double LIFT = 0.3D;
    private static final double LEAST_LIFT = 0.25D;
    private static final double MOST_LIFT = 0.9D;
    /** Jerked up on strings: this high, a limb this long after the last, and turned over by so much of the work. */
    private static final double STRUNG_LIFT = 1.4D;
    private static final double STRUNG_STEP = 3.0D;
    private static final double TURNED_BY = 0.75D;
    private static final Vec3 DOWN = new Vec3(0.0D, -1.0D, 0.0D);
    /** What it is turned over about: the way the wielder looks at it, so they see it go. */
    private static final Vec3 OVER = new Vec3(0.0D, 0.0D, 1.0D);

    private final FinishShow show;
    private final Anatomy body;
    private final boolean isSudden;
    private final boolean isStrung;
    /** Null for one that is not whirled. */
    private final Whirl whirl;

    Torn(FinishShow show) {
        this.show = show;
        this.body = show.body;
        this.isSudden = show.finisher == Finisher.CLICK;
        this.isStrung = show.finisher == Finisher.UNSTRUNG;
        this.whirl = show.finisher == Finisher.WHIRL ? new Whirl(show) : null;
    }

    /** How far round it has been whirled. */
    double whirled(double t) {
        return whirl == null ? 0.0D : whirl.round(t);
    }

    private Vec3 carried(Vec3 point, double t) {
        if (isStrung) {
            return about(point, body.core().getCenter().add(0.0D, lift(t), 0.0D), OVER, turned(t));
        }
        return whirl == null ? point : whirl.place(point, t);
    }

    /** How far over a strung body has been turned: half a turn, so it hangs head down. */
    double turned(double t) {
        return isStrung ? Math.PI * smooth(Math.min(1.0D, show.work(t) / TURNED_BY)) : 0.0D;
    }

    /** {@link #way(int)} as it is at a moment. */
    Vec3 way(int piece, double t) {
        if (isStrung) {
            return about(way(piece), Vec3.ZERO, OVER, turned(t));
        }
        return whirl == null ? way(piece) : whirl.way(way(piece), t);
    }

    /** What a piece is let go with at a moment, a tick. */
    Vec3 thrown(int piece, double t) {
        Vec3 own = piece == 0 ? Vec3.ZERO : way(piece, t).scale(speed());
        return whirl == null ? own : own.scale(0.5D).add(whirl.speed(stemmed(piece, t), t).scale(0.8D));
    }

    int pieces() {
        return 2 + body.limbs().size();
    }

    /** A head that is the whole of a body is its trunk. */
    int piece(boolean isHead, int limb) {
        return isHead && body.hasHead() ? 1 : limb >= 0 ? 2 + limb : 0;
    }

    /** Whether there is such a piece. */
    boolean has(int piece) {
        return piece == 0 || (piece == 1 ? body.hasHead() : piece < pieces());
    }

    /** When a piece comes off, in ticks: the head last. */
    double popped(int piece) {
        if (isSudden || piece == 0) {
            return show.grip.climax();
        }
        int limbs = body.limbs().size();
        if (isStrung) {
            return show.grip.climax() + STRUNG_STEP * (piece == 1 ? limbs : piece - 2);
        }
        double step = Math.min(STEP, (show.grip == Grip.ONE ? SHORT : ALL) / Math.max(1, limbs));
        return show.grip.climax() + step * (piece == 1 ? limbs : piece - 2);
    }

    double released(int piece) {
        if (body.isBare()) {
            return show.grip.climax();
        }
        if (piece > 0) {
            return popped(piece) + (isSudden || whirl != null ? 0.0D : FLIES);
        }
        double last = popped(body.hasHead() ? 1 : pieces() - 1);
        return last + (whirl != null ? 1.2D : isSudden ? 3.0D : 2.5D);
    }

    /** Out of the trunk and along a piece: across the stage rather than at whoever is watching. */
    Vec3 way(int piece) {
        if (piece == 0) {
            return FinishShow.UP;
        }
        Vec3 middle = body.torso().getCenter();
        if (isStrung) {
            // Turned over, down along the body is up the strings: the limbs go up them, and the head drops.
            if (piece == 1) {
                return FinishShow.UP;
            }
            Vec3 d = body.limbs().get(piece - 2).joint().subtract(middle);
            return unit(new Vec3(d.x * 0.6D, -1.0D, d.z * 0.3D), DOWN);
        }
        if (piece == 1) {
            if (!body.hasHead()) {
                return FinishShow.UP;
            }
            Vec3 d = body.head().getCenter().subtract(middle);
            return unit(new Vec3(d.x, Math.max(0.0D, d.y) + 0.3D * d.length(), d.z * 0.25D), FinishShow.UP);
        }
        Limb limb = body.limbs().get(piece - 2);
        Vec3 d = limb.joint().subtract(middle);
        return unit(new Vec3(d.x * 1.5D, d.y, d.z * 0.3D), unit(limb.middle().subtract(limb.joint()), FinishShow.UP));
    }

    /** Where the head meets the trunk. */
    Vec3 neck() {
        AABB head = body.head();
        Vec3 from = body.torso().getCenter();
        return new Vec3(Math.max(head.minX, Math.min(head.maxX, from.x)), Math.max(head.minY, Math.min(head.maxY, from.y)),
                Math.max(head.minZ, Math.min(head.maxZ, from.z)));
    }

    private Vec3 joint(int piece) {
        return piece == 1 && body.hasHead() ? neck() : piece >= 2 ? body.limbs().get(piece - 2).joint() : body.torso().getCenter();
    }

    /** The end of a piece that was in the trunk. */
    Vec3 root(int piece, double t) {
        return carried(stemmed(piece, t).add(way(piece).scale(off(piece, t))), t);
    }

    /** And where it was in it. */
    Vec3 stump(int piece, double t) {
        return carried(stemmed(piece, t), t);
    }

    private Vec3 stemmed(int piece, double t) {
        return joint(piece).add(0.0D, lift(t), 0.0D);
    }

    /** The middle of it. */
    Vec3 middle(double t) {
        return carried(body.core().getCenter().add(0.0D, lift(t), 0.0D), t);
    }

    /** How far off the ground it has been brought. */
    double lift(double t) {
        if (isStrung) {
            return STRUNG_LIFT * smooth(Math.min(1.0D, show.work(t) * 1.6D)) + Math.sin(t * 0.7D) * 0.04D * show.work(t);
        }
        double high = Math.max(LEAST_LIFT, Math.min(MOST_LIFT, body.whole().getYsize() * LIFT));
        return high * smooth(show.work(t) * 1.25D) + Math.sin(t * 0.45D) * 0.025D * show.work(t);
    }

    /** Blocks a tick a piece is thrown at. */
    double speed() {
        double size = Math.max(body.core().getXsize(), Math.max(body.core().getYsize(), body.core().getZsize()));
        return (isSudden ? 0.46D : isStrung ? 0.38D : 0.3D) * (0.75D + 0.25D * Math.min(2.0D, size));
    }

    private double length(int piece) {
        if (piece >= 2) {
            return body.limbs().get(piece - 2).length();
        }
        return body.hasHead() ? body.head().getYsize() : 0.3D;
    }

    /** How far a piece is out of the trunk. */
    private double off(int piece, double t) {
        if (piece == 0) {
            return 0.0D;
        }
        double u = show.work(t);
        double length = Math.min(0.8D, Math.max(0.2D, length(piece)));
        double tremble = u < 1.0D ? Math.sin(t * 4.1D + piece * 2.3D) * 0.02D * length * u : 0.0D;
        double drawn = isSudden ? 0.0D : 0.12D * length * u * u;
        return drawn + tremble + speed() * Math.max(0.0D, t - popped(piece));
    }

    /** How far a limb has been spread: all the way to the way it will go, or half way. */
    private double spread(double t) {
        return smooth(show.work(t) * 1.15D) * (isSudden ? 0.55D : isStrung ? 0.4D : 1.0D);
    }

    Vec3 bend(Vec3 point, int limb, boolean isHead, double t) {
        int piece = piece(isHead, limb);
        Vec3 to = piece >= 2 ? splayed(point, piece, t) : point;
        return carried(to.add(way(piece).scale(off(piece, t))).add(0.0D, lift(t), 0.0D), t);
    }

    private Vec3 splayed(Vec3 point, int piece, double t) {
        Limb limb = body.limbs().get(piece - 2);
        Vec3 along = unit(limb.middle().subtract(limb.joint()), FinishShow.UP);
        Vec3 way = way(piece);
        Vec3 axis = along.cross(way);
        if (axis.lengthSqr() < 1.0E-6D) {
            return point;
        }
        double angle = Math.acos(Math.max(-1.0D, Math.min(1.0D, along.dot(way))));
        return about(point, limb.joint(), axis.normalize(), angle * spread(t));
    }

    /** How far to either side it reaches when it is spread. */
    double reach() {
        AABB whole = body.whole();
        double reach = Math.max(whole.maxX, -whole.minX);
        for (int i = 0; i < body.limbs().size(); i++) {
            Limb limb = body.limbs().get(i);
            reach = Math.max(reach, Math.abs(limb.joint().x + way(2 + i).x * limb.length() * 1.2D));
        }
        return reach;
    }

    private static Vec3 unit(Vec3 v, Vec3 otherwise) {
        return v.lengthSqr() < 1.0E-6D ? otherwise : v.normalize();
    }
}

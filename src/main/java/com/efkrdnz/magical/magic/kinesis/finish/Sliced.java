package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.easeOut;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Build;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A body cut by swords. One cut, which nothing shows until the sword is home, and then its upper half slides off
 * along it; or two that cross, and four quarters. Every plane looks along the stage, so whoever made it sees a
 * line. Or where a wire went ({@link Severed}), whichever way that was; or a web of them, which is four cuts at once and
 * nine pieces, the plane's normal then being the way the web went and the motion its push. Pure; {@code SlicedTest} pins it.
 */
final class Sliced {
    /** Radians a cut is from level: of one that stands, and of a long one across its back. */
    private static final double SLOPE = 0.6D;
    private static final double SLOPE_LONG = 1.12D;
    private static final double CROSSED = 0.82D;
    /** How wide a cut stands open before it parts, in blocks. */
    private static final double HAIR = 0.004D;
    private static final double OPENS = 0.02D;
    /** When two that cross are made, of the work. */
    static final double FIRST = 0.58D;
    static final double SECOND = 0.75D;
    /** Ticks a half slides, and what it begins with and gains, in widths of it a tick. */
    private static final double SLIDES = 11.0D;
    private static final double STARTS = 0.012D;
    private static final double GAINS = 0.0055D;
    private static final double STANDS = 15.0D;
    /** And one a wire has cut. */
    private static final double SLIPS = 7.0D;
    /** Under this, of its normal's height, a plane is too steep for anything to lie on. */
    private static final double STEEP = 0.38D;
    private static final double FALLS = 2.0D;
    private static final double PARTS = 0.045D;
    /** Ticks quarters are driven apart before they are let go, and how far, of the body. */
    private static final double FLIES = 4.0D;
    private static final double APART = 0.3D;

    private final FinishShow show;
    private final List<Slice> cuts;
    private final Vec3 middle;
    private final double size;
    /** A tick, as it was when a wire went through it. */
    private final Vec3 motion;
    /** Nothing lies on anything: its halves are beside one another. */
    private final boolean isSteep;

    Sliced(FinishShow show, Severed severed) {
        this.show = show;
        AABB core = show.body.core();
        this.size = Math.max(core.getXsize(), core.getYsize());
        this.motion = severed == null ? Vec3.ZERO : severed.motion();
        if (show.finisher == Finisher.DICE) {
            // The web went the way the plane's normal says, and its lines cut along it: two each way, a third apart.
            this.isSteep = false;
            this.middle = core.getCenter();
            Vec3 forward = severed == null ? new Vec3(0.0D, 0.0D, 1.0D) : severed.plane().normal();
            Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
            right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
            Vec3 up = right.cross(forward).normalize();
            double across = extent(core, right) / 6.0D;
            double high = extent(core, up) / 6.0D;
            this.cuts = List.of(Slice.through(middle.add(right.scale(across)), right), Slice.through(middle.subtract(right.scale(across)), right.scale(-1.0D)),
                    Slice.through(middle.add(up.scale(high)), up), Slice.through(middle.subtract(up.scale(high)), up.scale(-1.0D)));
            return;
        }
        if (severed != null) {
            Slice cut = severed.within(core);
            this.middle = core.getCenter().subtract(cut.normal().scale(cut.past(core.getCenter())));
            this.cuts = List.of(cut);
            this.isSteep = cut.normal().y < STEEP;
            return;
        }
        this.isSteep = false;
        boolean isCrossed = show.finisher == Finisher.QUARTER;
        this.middle = isCrossed ? core.getCenter() : show.body.torso().getCenter();
        double lean = show.among.at() % 2 == 0 ? 1.0D : -1.0D;
        this.cuts = isCrossed ? List.of(at(CROSSED), at(-CROSSED)) : List.of(at(lean * (show.body.build() == Build.TALL ? SLOPE : SLOPE_LONG)));
    }

    /** How far a box goes along a way. */
    private static double extent(AABB box, Vec3 way) {
        return Math.abs(way.x) * box.getXsize() + Math.abs(way.y) * box.getYsize() + Math.abs(way.z) * box.getZsize();
    }

    private boolean isDiced() {
        return show.finisher == Finisher.DICE;
    }

    private Slice at(double angle) {
        return Slice.through(middle, new Vec3(-Math.sin(angle), Math.cos(angle), 0.0D));
    }

    List<Slice> cuts() {
        return cuts;
    }

    int pieces() {
        return 1 << cuts.size();
    }

    /** What a piece is on the side of. */
    List<Slice> sides(int piece) {
        return java.util.stream.IntStream.range(0, cuts.size()).mapToObj(i -> (piece & 1 << i) != 0 ? cuts.get(i) : cuts.get(i).other()).toList();
    }

    int piece(Vec3 point) {
        int piece = 0;
        for (int i = 0; i < cuts.size(); i++) {
            piece |= cuts.get(i).past(point) >= 0.0D ? 1 << i : 0;
        }
        return piece;
    }

    /** When each cut of two is made, of the work. */
    double[] beats() {
        return cuts.size() == 2 ? new double[] {FIRST, SECOND} : new double[0];
    }

    /** Which way the upper half goes. */
    Vec3 down() {
        Vec3 n = cuts.getFirst().normal();
        Vec3 along = new Vec3(n.x * n.y, n.y * n.y - 1.0D, n.z * n.y);
        return along.lengthSqr() < 1.0E-8D ? new Vec3(1.0D, 0.0D, 0.0D) : along.normalize();
    }

    /** Out of the middle, the way a quarter lies. */
    Vec3 out(int piece) {
        Vec3 way = Vec3.ZERO;
        for (Slice side : sides(piece)) {
            way = way.add(side.normal());
        }
        // The middle of nine is on the far side of nothing.
        return way.lengthSqr() < 1.0E-8D ? Vec3.ZERO : way.normalize();
    }

    /** A point well inside of a piece: what is judged by it is of that piece. */
    Vec3 seat(int piece) {
        return middle.add(out(piece));
    }

    /** Along a cut, in so many points. */
    List<Vec3> seam(int cut, int points) {
        Vec3 n = cuts.get(cut).normal();
        Vec3 across = n.cross(new Vec3(0.0D, 0.0D, 1.0D));
        Vec3 along = (across.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : across.normalize()).scale(wide() * 0.7D);
        return java.util.stream.IntStream.range(0, points).mapToObj(i -> middle.add(along.scale(points < 2 ? 0.0D : 2.0D * i / (points - 1.0D) - 1.0D))).toList();
    }

    private boolean isSevered() {
        return show.grip == Grip.WIRE;
    }

    private boolean isUnder(int piece) {
        return isDiced() ? (piece & 8) != 0 : piece == 0;
    }

    double released(int piece) {
        if (cuts.size() > 1) {
            return isUnder(piece) ? FLIES + 7.0D : FLIES + (out(piece).y > 0.5D ? 1.5D : 0.0D);
        }
        if (isSteep) {
            return FALLS;
        }
        return isUnder(piece) ? STANDS : isSevered() ? SLIPS : SLIDES;
    }

    double leave() {
        return 6.0D;
    }

    private double wide() {
        return Math.max(0.4D, Math.min(2.2D, show.body.build() == Build.TALL ? show.body.torso().getXsize() : show.body.torso().getYsize()));
    }

    /** How far the upper half has slid, and how fast it does. */
    private double slid(double since) {
        return wide() * (STARTS * since + GAINS * since * since);
    }

    private double sliding(double since) {
        return wide() * (STARTS + 2.0D * GAINS * since);
    }

    /** How far open a cut stands. */
    private double gap(int cut, double t) {
        double u = show.work(t);
        double from = isDiced() ? 0.0D : cuts.size() > 1 ? cut == 0 ? FIRST : SECOND : 0.0D;
        // Once it knows, what is above sits down on what is under it, and slides.
        double open = cuts.size() > 1 ? 1.0D : Math.max(0.0D, 1.0D - show.after(t));
        return u <= from ? 0.0D : open * (HAIR + OPENS * smooth((u - from) / (1.0D - from)));
    }

    private Vec3 moved(int piece, double t) {
        double since = show.after(t);
        Vec3 by = Vec3.ZERO;
        List<Slice> sides = sides(piece);
        for (int i = 0; i < sides.size(); i++) {
            by = by.add(sides.get(i).normal().scale(gap(i, t) * 0.5D));
        }
        if (since <= 0.0D) {
            return by;
        }
        if (cuts.size() > 1) {
            double far = isUnder(piece) ? 0.0D : size * APART * easeOut(since / FLIES);
            return by.add(out(piece).scale(far)).add(isUnder(piece) ? Vec3.ZERO : motion.scale(since));
        }
        if (isSteep) {
            return by.add(out(piece).scale(PARTS * since)).add(motion.scale(since));
        }
        return isUnder(piece) ? by : by.add(down().scale(slid(since))).add(motion.scale(since));
    }

    /** What a piece is let go with, a tick. */
    Vec3 thrown(int piece, double t) {
        if (isSteep) {
            return out(piece).scale(PARTS).add(motion);
        }
        if (isUnder(piece)) {
            return Vec3.ZERO;
        }
        return cuts.size() > 1 ? out(piece).scale(0.05D + 0.03D * size).add(0.0D, 0.05D, 0.0D).add(motion) : down().scale(sliding(show.after(t))).add(motion);
    }

    Vec3 bend(Vec3 point, Vec3 anchor, double t) {
        return point.add(moved(piece(anchor), t));
    }

    /** The middle of the cut, as a piece has it. */
    Vec3 wound(int piece, double t) {
        return middle.add(moved(piece, t));
    }
}

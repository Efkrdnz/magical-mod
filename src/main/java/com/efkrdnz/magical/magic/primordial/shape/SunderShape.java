package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;

/**
 * Sunder, the first parting, as a function of place and time alone: where the cut runs, when the
 * chasm reaches each column, which ground tears loose as a piece, and where each piece stands at
 * every tick. The law, the renderer, the client's mover and the plan of edits all read this, so the
 * slab a client draws is the slab the server carries bodies on.
 *
 * <p>Places are in the cut's own frame: {@code s} along the cut, {@code a} across it, positive away
 * from the caster (the far side). The cut runs across the caster's gaze through the aim.
 *
 * <ul>
 *   <li><b>Line</b> (no perk): one cut {@code 2R} long; the far side, {@code R} along by {@code R/2}
 *       deep, rises {@link #RISE_HEIGHT}, hangs, and falls back one block lower.</li>
 *   <li><b>Ring</b>: the cut is a circle of {@link #RING_RADIUS} round the aim; the disc inside rises.</li>
 *   <li><b>Cross</b>: two cuts at right angles; the four quarters lift {@link #LIFT_GAP} apart and fall in
 *       the same order.</li>
 *   <li><b>Severance</b>: as Line, but the far side sinks {@link #SINK_DEPTH} and stays there.</li>
 * </ul>
 */
public final class SunderShape implements MovingGround {
    /** Half the chasm's width. */
    public static final double WIDTH = 3.0D;
    /** How far below the aim a piece's raw underside is. */
    public static final int THICK = 14;
    /** A piece takes at most this much of what stands above the aim. */
    public static final int CAP_UP = 40;
    /** How far below the aim the chasm opens. */
    public static final int CHASM_DEPTH = 40;
    /** The seam's descent from the sky to the ground. */
    public static final int SEAM_TICKS = 20;
    /** The chasm splitting from the middle of the cut to its ends. */
    public static final int OPEN_TICKS = 30;
    /**
     * How long before its lift a client copies a piece to draw it: time to bake a slab of a hundred
     * thousand blocks before {@link #PRELIFT} starts taking it out from under the drawing. The first
     * slab is copied during the omen.
     */
    public static final int LEAD = 150;
    /**
     * Ticks before its lift a slab's ground starts being taken out, which for the first slab is well
     * inside the omen. A slab is up to a quarter of a million blocks and the chasm beside it a hundred
     * thousand more; taken in the six ticks of the lift itself, a server fell a hundred ticks behind and
     * the slab rose with the real ground still standing under it.
     */
    public static final int PRELIFT = 110;
    public static final int LIFT_GAP = 40;
    /** Ticks over which a lifting piece's blocks are taken out from under its drawing. */
    public static final int REMOVE_SPREAD = 6;
    public static final int RISE = 60;
    public static final int FALL = 20;
    public static final int SINK = 40;
    public static final double RISE_HEIGHT = 40.0D;
    public static final double SINK_DEPTH = 32.0D;
    public static final double RING_RADIUS = 30.0D;
    /** A drawn piece's first jolt: off the ground at once, so its faces never fight the blocks still under it. */
    public static final double JOLT = 0.4D;

    public enum Layout { LINE, RING, CROSS }

    private final double radius;
    private final int duration;
    private final Layout layout;
    private final boolean severance;
    private final double ux;
    private final double uz;
    private final double fx;
    private final double fz;

    private SunderShape(double radius, int duration, Layout layout, boolean severance, double yaw) {
        this.radius = Math.max(16.0D, radius);
        this.duration = Math.max(200, duration);
        this.layout = layout;
        this.severance = severance;
        // Minecraft's facing for a yaw is (-sin, cos); the cut runs square to it.
        this.fx = -Math.sin(yaw);
        this.fz = Math.cos(yaw);
        this.ux = Math.cos(yaw);
        this.uz = Math.sin(yaw);
    }

    public static SunderShape of(String perk, double radius, int duration, double yaw) {
        Layout layout = "ring".equals(perk) ? Layout.RING : "cross".equals(perk) ? Layout.CROSS : Layout.LINE;
        return new SunderShape(radius, duration, layout, "severance".equals(perk), yaw);
    }

    public Layout layout() { return layout; }
    public boolean severance() { return severance; }
    public double radius() { return radius; }
    /** Half the cut's length. */
    public double half() { return radius; }
    /** Half a quarter's or a slab's length along the cut, and a slab's depth. */
    private double span() { return radius * 0.5D; }

    @Override
    public int pieces() {
        return layout == Layout.CROSS ? 4 : 1;
    }

    // ---- the frame ------------------------------------------------------------------------------

    /** Along the cut, for an offset from the aim. */
    public double s(double dx, double dz) { return dx * ux + dz * uz; }
    /** Across the cut, away from the caster, for an offset from the aim. */
    public double a(double dx, double dz) { return dx * fx + dz * fz; }
    public double x(double s, double a) { return s * ux + a * fx; }
    public double z(double s, double a) { return s * uz + a * fz; }
    public double ux() { return ux; }
    public double uz() { return uz; }
    public double fx() { return fx; }
    public double fz() { return fz; }

    /** How far every part of the cast reaches from the aim, horizontally. */
    @Override
    public double extent() {
        return switch (layout) {
            case RING -> RING_RADIUS + WIDTH + 2.0D;
            case LINE, CROSS -> Math.hypot(half(), WIDTH + span()) + 2.0D;
        };
    }

    // ---- the cut --------------------------------------------------------------------------------

    /** Whether a column is inside the chasm. */
    public boolean chasm(double s, double a) {
        return chasmDistance(s, a) <= 0.0D;
    }

    /** How far a column stands outside the chasm's wall; negative inside it, infinite beyond its ends. */
    public double chasmDistance(double s, double a) {
        return switch (layout) {
            case LINE -> Math.abs(s) <= half() ? Math.abs(a) - WIDTH : Double.POSITIVE_INFINITY;
            case RING -> Math.abs(Math.hypot(s, a) - RING_RADIUS) - WIDTH;
            case CROSS -> Math.min(Math.abs(s) <= half() ? Math.abs(a) - WIDTH : Double.POSITIVE_INFINITY,
                    Math.abs(a) <= half() ? Math.abs(s) - WIDTH : Double.POSITIVE_INFINITY);
        };
    }

    /** How far along the cut, from where it first bites, a column is: 0 at the middle, 1 at the ends. */
    public double along(double s, double a) {
        return switch (layout) {
            case LINE -> Math.min(1.0D, Math.abs(s) / half());
            case RING -> {
                // The circle splits at the point nearest the caster and opens round both ways.
                double angle = Math.atan2(s, -a);
                yield Math.min(1.0D, Math.abs(angle) / Math.PI);
            }
            case CROSS -> Math.min(1.0D, Math.min(Math.abs(a) <= WIDTH ? Math.abs(s) : Double.MAX_VALUE,
                    Math.abs(s) <= WIDTH ? Math.abs(a) : Double.MAX_VALUE) / half());
        };
    }

    /** The tick the chasm opens at a column: the seam lands, then it splits outward from the middle. */
    public int chasmDue(double s, double a) {
        double k = along(s, a);
        return SEAM_TICKS + (int) Math.round(OPEN_TICKS * k);
    }

    /** How far the split has run along the cut at {@code t}, 0..1. */
    public double opened(double t) {
        return clamp((t - SEAM_TICKS) / OPEN_TICKS);
    }

    // ---- the pieces -----------------------------------------------------------------------------

    /** The piece a column belongs to, or -1. */
    public int piece(double s, double a) {
        if (chasmDistance(s, a) <= 0.0D) {
            return -1;
        }
        return switch (layout) {
            case LINE -> a > WIDTH && a <= WIDTH + span() && Math.abs(s) <= span() ? 0 : -1;
            case RING -> Math.hypot(s, a) < RING_RADIUS - WIDTH ? 0 : -1;
            case CROSS -> {
                if (Math.abs(s) <= WIDTH || Math.abs(a) <= WIDTH || Math.abs(s) > span() || Math.abs(a) > span()) {
                    yield -1;
                }
                // Far right, far left, near left, near right: round the cross.
                yield a > 0.0D ? (s > 0.0D ? 0 : 1) : (s < 0.0D ? 2 : 3);
            }
        };
    }

    /** Along the cut, the middle of a piece. */
    public double centreS(int piece) {
        return layout == Layout.CROSS ? (piece == 0 || piece == 3 ? 1 : -1) * (WIDTH + span()) * 0.5D : 0.0D;
    }

    /** Across the cut, the middle of a piece. */
    public double centreA(int piece) {
        return switch (layout) {
            case LINE -> WIDTH + span() * 0.5D;
            case RING -> 0.0D;
            case CROSS -> (piece < 2 ? 1 : -1) * (WIDTH + span()) * 0.5D;
        };
    }

    /** How far a piece's farthest column is from its middle. */
    @Override
    public double pieceReach() {
        return switch (layout) {
            case LINE -> Math.hypot(span(), span() * 0.5D);
            case RING -> RING_RADIUS;
            case CROSS -> Math.hypot(span(), span()) * 0.5D;
        };
    }

    /** A point on a piece's rim, {@code u} 0..1 of the way round it, as {@code {s, a}}. */
    public double[] rim(int piece, double u) {
        if (layout == Layout.RING) {
            double angle = u * Math.PI * 2.0D;
            double r = RING_RADIUS - WIDTH - 0.5D;
            return new double[] {Math.cos(angle) * r, Math.sin(angle) * r};
        }
        double s0 = layout == Layout.CROSS ? (centreS(piece) > 0.0D ? WIDTH : -span()) : -span();
        double s1 = layout == Layout.CROSS ? (centreS(piece) > 0.0D ? span() : -WIDTH) : span();
        double a0 = layout == Layout.CROSS && centreA(piece) < 0.0D ? -span() : WIDTH;
        double a1 = layout == Layout.CROSS ? (centreA(piece) < 0.0D ? -WIDTH : span()) : WIDTH + span();
        double w = s1 - s0;
        double h = a1 - a0;
        double walk = (u - Math.floor(u)) * 2.0D * (w + h);
        if (walk < w) return new double[] {s0 + walk, a0};
        walk -= w;
        if (walk < h) return new double[] {s1, a0 + walk};
        walk -= h;
        if (walk < w) return new double[] {s1 - walk, a1};
        return new double[] {s0, a1 - (walk - w)};
    }

    /**
     * How long a raised piece hangs: a quarter of the duration, 150 ticks at the default 600. It was
     * the duration less 200, which held a slab in the sky for twenty seconds at the default and read as
     * the spell stalling; Duration and Speed tuning still stretch and shrink it.
     */
    public int hang() {
        return Math.max(60, duration / 4);
    }

    @Override
    public int liftAt(int piece) {
        return SEAM_TICKS + OPEN_TICKS + 10 + piece * LIFT_GAP;
    }

    /** The tick a piece comes down for good: its crash, or the end of its sinking. */
    @Override
    public int landAt(int piece) {
        return severance ? liftAt(piece) + SINK : liftAt(piece) + RISE + hang() + FALL;
    }

    /** How far down from where it stood a piece is written back. */
    public int drop() {
        return severance ? (int) SINK_DEPTH : 1;
    }

    @Override
    public boolean airborne(int piece, double t) {
        return t >= liftAt(piece) && t < landAt(piece);
    }

    /** The law's length: the last piece down, and a breath after. */
    public int length() {
        return landAt(pieces() - 1) + 40;
    }

    /** How far up (or down) a piece's middle is at {@code t}. */
    @Override
    public double dy(int piece, double t) {
        int lift = liftAt(piece);
        if (t < lift) {
            return 0.0D;
        }
        double since = t - lift;
        if (severance) {
            double k = clamp(since / SINK);
            return -(JOLT + (SINK_DEPTH - JOLT) * k * k);
        }
        if (since < RISE) {
            double k = since / RISE;
            double out = 1.0D - (1.0D - k) * (1.0D - k) * (1.0D - k);
            return JOLT + (RISE_HEIGHT - JOLT) * out;
        }
        double hung = since - RISE;
        if (hung < hang()) {
            return RISE_HEIGHT + 0.5D * Math.sin(hung * 0.06D) * hangEnvelope(hung);
        }
        double k = clamp((hung - hang()) / FALL);
        return RISE_HEIGHT - (RISE_HEIGHT + drop()) * k * k;
    }

    /** How fast a piece's middle is moving up at {@code t}, blocks a tick. */
    @Override
    public double velocity(int piece, double t) {
        return dy(piece, t + 1.0D) - dy(piece, t);
    }

    /** Its lean away from the cut, as the rise of the ground per block across. */
    public double tiltA(int piece, double t) {
        return sway(piece, t) * (0.018D + 0.012D * Math.sin(t * 0.045D + piece));
    }

    /** Its roll along the cut, as the rise of the ground per block along. */
    public double tiltS(int piece, double t) {
        return sway(piece, t) * 0.012D * Math.sin(t * 0.031D + 1.3D + piece);
    }

    /** How far a piece is lifted at a place on it, given in the cut's frame, its lean and roll included. */
    public double rise(int piece, double s, double a, double t) {
        return dy(piece, t) + tiltA(piece, t) * (a - centreA(piece)) + tiltS(piece, t) * (s - centreS(piece));
    }

    /** 0 on the ground, 1 through the hang: the lean comes on as it rises and goes as it falls. */
    private double sway(int piece, double t) {
        if (severance || !airborne(piece, t)) {
            return 0.0D;
        }
        double since = t - liftAt(piece);
        if (since < RISE) {
            return smooth(since / RISE);
        }
        double hung = since - RISE;
        return hung < hang() ? 1.0D - smooth((hung - (hang() - 40.0D)) / 40.0D) : 0.0D;
    }

    /** The bob fades in after the rise and out before the fall, so the fall starts from rest. */
    private double hangEnvelope(double hung) {
        return smooth(hung / 40.0D) * (1.0D - smooth((hung - (hang() - 40.0D)) / 40.0D));
    }

    // ---- the plan -------------------------------------------------------------------------------

    // ---- as moving ground --------------------------------------------------------------------------

    public static int custom(int what, int piece) {
        return MovingGround.custom(what, piece);
    }

    public static int what(int arg) {
        return MovingGround.what(arg);
    }

    public static int pieceOf(int arg) {
        return MovingGround.pieceOf(arg);
    }

    @Override
    public int pieceAt(double dx, double dz) {
        return piece(s(dx, dz), a(dx, dz));
    }

    @Override
    public int landing(int piece) {
        return -drop();
    }

    @Override
    public int lead() {
        return LEAD;
    }

    @Override
    public int prelift() {
        return PRELIFT;
    }

    @Override
    public double tiltX(int piece, double t) {
        return tiltA(piece, t) * fx + tiltS(piece, t) * ux;
    }

    @Override
    public double tiltZ(int piece, double t) {
        return tiltA(piece, t) * fz + tiltS(piece, t) * uz;
    }

    @Override
    public double centreX(int piece) {
        return x(centreS(piece), centreA(piece));
    }

    @Override
    public double centreZ(int piece) {
        return z(centreS(piece), centreA(piece));
    }

    /** The highest block of a column a piece takes, or the chasm opens through. */
    @Override
    public int topOf(Heights heights, int x, int z, int oy) {
        return Math.min(heights.top(x, z) - 1, oy + CAP_UP);
    }

    @Override
    public int bottomOf(int top, int oy, double dx, double dz) {
        return oy - THICK;
    }

    /**
     * Every cell round the aim {@code (ox, oy, oz)}: the chasm's cells, the molten lining of its walls,
     * every block of every piece taken up as it lifts and put back as it lands. Geometric only, from
     * the heights read before; built off the server thread.
     */
    public PrimordialEdits plan(Heights heights, int ox, int oy, int oz, int floor, int lining, int cap) {
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        int reach = (int) Math.ceil(extent());
        int bottom = oy - THICK;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double s = s(dx, dz);
                double a = a(dx, dz);
                int x = ox + dx;
                int z = oz + dz;
                int top = topOf(heights, x, z, oy);
                double distance = chasmDistance(s, a);
                if (distance <= 0.0D) {
                    int due = chasmDue(s, a);
                    for (int y = top; y >= floor; y--) {
                        edits.add(BlockPos.asLong(x, y, z), due, PrimordialCell.erase());
                    }
                    continue;
                }
                int piece = piece(s, a);
                if (piece >= 0) {
                    planColumn(edits, piece, dx, dz, x, z, bottom, top);
                } else if (distance <= 1.5D) {
                    int due = chasmDue(s, a) + 2;
                    for (int y = Math.min(top, oy); y >= floor; y--) {
                        edits.add(BlockPos.asLong(x, y, z), due, PrimordialCell.of(PrimordialCell.SOLIDIFY, lining));
                    }
                }
            }
        }
        return edits.build();
    }

    private static double clamp(double v) {
        return v < 0.0D ? 0.0D : v > 1.0D ? 1.0D : v;
    }

    private static double smooth(double v) {
        double c = clamp(v);
        return c * c * (3.0D - 2.0D * c);
    }
}

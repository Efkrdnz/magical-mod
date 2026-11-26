package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.apex.ApexNoise;
import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Genesis's mountain (and its Spire) as a function of place and time: how tall the land stands over
 * each column when it is finished, how much of that it has reached at a tick, what rock it is made of
 * at each height, and when its slopes turn green. The law, the renderer, the client that carries its
 * own player and the screen all read this. Offsets are blocks from the aim; times are ticks since the
 * law began.
 *
 * <p>Every column rises at once toward its own height, eased (fast early, slow at the top), so the
 * mountain at any moment is the finished one squashed down: it comes up as one body and never sweeps
 * from one side to the other. Block {@code k} of a column of {@code n} is due the tick the eased
 * height passes {@code k + 1}, so the top of a column is never above the surface {@link #surface}
 * says, and a body carried on that surface is never inside rock.
 *
 * <p>The finished mountain is a ridged main peak with four lesser ones round it on a lobed footprint;
 * it is blended into the ground it rises from ({@link #target}), filling a valley up to the aim's height
 * at the middle and following the ground at its foot. When it has risen, a contour of light runs down
 * from the peak and the slopes it passes turn to grass and moss ({@link #regrowAt}); the snow above
 * the snowline and anything steep stay rock.
 */
public final class GenesisShape {
    public enum Form { MOUNTAIN, SPIRE }

    /** What a planned cell lays; the law turns each into a block. Rock first, then the regrowth. */
    public static final int DEEPSLATE = 0;
    public static final int COBBLED_DEEPSLATE = 1;
    public static final int TUFF = 2;
    public static final int ANDESITE = 3;
    public static final int STONE = 4;
    public static final int CALCITE = 5;
    public static final int SNOW = 6;
    public static final int BASALT = 7;
    public static final int OBSIDIAN = 8;
    public static final int BLACKSTONE = 9;
    public static final int GRASS = 10;
    public static final int MOSS = 11;
    public static final int DIRT = 12;
    public static final int PLANT = 13;
    public static final int FLOWER = 14;
    /** What stood above the finished mountain - trunks, leaves - swept away as it finishes. */
    public static final int CLEAR = 15;
    /** Ground standing over the Spire's swept field, cut away to the aim's height. */
    public static final int CUT = 16;
    /** The great spire at the middle of the Spire's needle field, however wide the field. */
    public static final double SPIRE_RADIUS = 9.0D;

    /** Ticks the contour of light takes to run from the peak to the foot. */
    public static final int REGROW_TICKS = 120;
    /** How long the Spire takes to climb, whatever the law's duration. */
    public static final int SPIRE_TICKS = 160;
    /** Ticks the law lingers once the land is finished. */
    public static final int SETTLE = 40;
    /** The share of the peak above which the mountain is snow. */
    public static final double SNOWLINE = 0.75D;
    /** A slope this steep (blocks of rise between neighbours) stays rock. */
    public static final int STEEP = 2;
    private static final double MAIN_WIDTH = 0.3D;
    private static final double EASE = 2.0D;
    private static final int PEAKS = 4;
    private static final int LOBES = 7;
    private static final int GULLIES = 11;
    private static final int REGROW_JITTER = 6;

    private final Form form;
    private final double radius;
    private final double peak;
    private final int rise;
    private final long seed;
    private final double[] peakX = new double[PEAKS];
    private final double[] peakZ = new double[PEAKS];
    private final double[] peakH = new double[PEAKS];
    private final double[] peakW = new double[PEAKS];

    private GenesisShape(Form form, double radius, double peak, int rise, long seed) {
        this.form = form;
        this.radius = Math.max(4.0D, radius);
        this.peak = Math.max(8.0D, peak);
        this.rise = Math.max(40, rise);
        this.seed = seed;
        double turn = ApexNoise.roll(1, 2, 3, seed) * Math.PI * 2.0D;
        for (int i = 0; i < PEAKS; i++) {
            double angle = turn + Math.PI * 2.0D * (i + 0.2D + 0.6D * ApexNoise.roll(i, 0, 7, seed)) / PEAKS;
            double out = 0.34D + 0.26D * ApexNoise.roll(i, 1, 7, seed);
            peakX[i] = Math.cos(angle) * out;
            peakZ[i] = Math.sin(angle) * out;
            peakH[i] = 0.55D + 0.3D * ApexNoise.roll(i, 2, 7, seed);
            peakW[i] = 0.12D + 0.06D * ApexNoise.roll(i, 3, 7, seed);
        }
    }

    /** The Spire is its own form; every other perk that raises a mountain raises the plain one. */
    public static GenesisShape of(String perk, double radius, double height, int duration, double angle) {
        long seed = Double.doubleToLongBits(angle) * 0x9E3779B97F4A7C15L ^ 0x6E7E515L;
        if ("spire".equals(perk)) {
            return new GenesisShape(Form.SPIRE, SPIRE_RADIUS, height, SPIRE_TICKS, seed);
        }
        return new GenesisShape(Form.MOUNTAIN, radius, height, duration, seed);
    }

    public Form form() { return form; }
    public double radius() { return radius; }
    public double peak() { return peak; }
    /** Ticks the land takes to rise. */
    public int rise() { return rise; }
    public long seed() { return seed; }

    public int length() {
        return rise + (form == Form.MOUNTAIN ? REGROW_TICKS : 0) + SETTLE;
    }

    /** How far the footprint reaches from the aim at its widest. */
    public double extent() {
        return radius * 1.19D + 1.0D;
    }

    /** How far out the foot is along a bearing (radians), in blocks. */
    public double foot(double bearing) {
        return radius * lobe(bearing);
    }

    private double lobe(double bearing) {
        if (form == Form.SPIRE) {
            return 0.9D + 0.2D * ApexNoise.value((bearing / (Math.PI * 2.0D) + 0.5D) * LOBES, 0.5D, seed ^ 3L, LOBES);
        }
        return 0.82D + 0.36D * ApexNoise.value((bearing / (Math.PI * 2.0D) + 0.5D) * LOBES, 0.5D, seed ^ 3L, LOBES);
    }

    /** The finished land's height over the aim at a column, as a share of the peak: 1 at the middle, 0 past the foot. */
    public double shape(double dx, double dz) {
        double r = Math.hypot(dx, dz) / radius;
        double rr = r / lobe(Math.atan2(dz, dx));
        if (rr >= 1.0D) {
            return 0.0D;
        }
        if (form == Form.SPIRE) {
            return Math.pow(1.0D - rr, 1.5D);
        }
        double envelope = Math.pow(1.0D - rr * rr, 1.2D);
        double main = Math.exp(-r * r / (2.0D * MAIN_WIDTH * MAIN_WIDTH));
        double lesser = 0.0D;
        for (int i = 0; i < PEAKS; i++) {
            double ox = dx / radius - peakX[i];
            double oz = dz / radius - peakZ[i];
            lesser = Math.max(lesser, peakH[i] * Math.exp(-(ox * ox + oz * oz) / (2.0D * peakW[i] * peakW[i])));
        }
        double ridge = 1.0D - Math.abs(2.0D * ApexNoise.value(dx / 11.0D, dz / 11.0D, seed ^ 1L, 0) - 1.0D);
        double fine = ApexNoise.value(dx / 4.5D, dz / 4.5D, seed ^ 2L, 0) - 0.5D;
        // Spurs and gullies running down the flanks from the peak, so the slopes are never a smooth cone.
        double spur = ApexNoise.streak((int) Math.round(dx), (int) Math.round(dz), seed ^ 10L, GULLIES, radius * 0.22D) - 0.5D;
        double flank = Math.min(1.0D, Math.max(0.0D, (r - 0.12D) / 0.35D));
        double raw = envelope * (0.42D + 0.58D * Math.max(main, lesser)) + envelope * (1.0D - main) * (0.16D * ridge + 0.05D * fine)
                + envelope * flank * 0.24D * spur;
        return raw < 0.0D ? 0.0D : Math.min(1.0D, raw);
    }

    /** The finished land's height over the aim at a column, in blocks. */
    public double height(double dx, double dz) {
        return peak * shape(dx, dz);
    }

    /** How much the land follows the aim's height rather than its own ground: 1 at the middle, 0 at the foot. */
    public double blend(double dx, double dz) {
        double rr = Math.hypot(dx, dz) / radius / lobe(Math.atan2(dz, dx));
        return rr >= 1.0D ? 0.0D : 1.0D - rr * rr;
    }

    /**
     * The first free block over a finished column whose ground is {@code base} (the first free block
     * over it now) with the aim at {@code oy}; {@code base} itself where nothing rises.
     */
    public int target(int base, int oy, double dx, double dz) {
        double h = height(dx, dz);
        if (h <= 0.0D) {
            return base;
        }
        return base + Math.max(0, (int) Math.round(blend(dx, dz) * (oy - base) + h));
    }

    /** How much of its height the land has reached at {@code t}, eased: 0 before the law, 1 once risen. */
    public double grown(double t) {
        double u = t <= 0.0D ? 0.0D : t >= rise ? 1.0D : t / rise;
        return 1.0D - Math.pow(1.0D - u, EASE);
    }

    /** The surface a body stands on over a column at {@code t}: its ground, raised by the share risen. */
    public double surface(int base, int target, double t) {
        return base + (target - base) * grown(t);
    }

    /** The tick block {@code k} (0 the lowest) of a column {@code n} blocks tall is laid. */
    public int due(int k, int n) {
        double v = Math.min(1.0D, (k + 1.0D) / n);
        return (int) Math.ceil(rise * (1.0D - Math.pow(1.0D - v, 1.0D / EASE)));
    }

    /** Where the contour of light stands at {@code t}, as a share of the peak; NaN when it is not running. */
    public double contour(double t) {
        if (form != Form.MOUNTAIN || t < rise || t > rise + REGROW_TICKS) {
            return Double.NaN;
        }
        return 1.0D - (t - rise) / REGROW_TICKS;
    }

    /** The tick the contour passes a column top standing {@code share} of the peak over the aim. */
    public int regrowAt(double share) {
        double s = share < 0.0D ? 0.0D : Math.min(1.0D, share);
        return rise + (int) Math.round(REGROW_TICKS * (1.0D - s));
    }

    /** The snowline at a column, as a share of the peak: wavy, never straight. */
    public double snowline(int x, int z) {
        return SNOWLINE + 0.06D * (ApexNoise.value(x / 9.0D, z / 9.0D, seed ^ 4L, 0) - 0.5D);
    }

    /** The rock laid at a block: in bands by height, the bands warped so they never run level for long. */
    public int stratum(int x, int y, int z, int oy) {
        double warp = ApexNoise.value(x / 13.0D + y * 0.05D, z / 13.0D, seed ^ 5L, 0) - 0.5D;
        double share = (y - oy) / peak + 0.07D * warp;
        double roll = ApexNoise.roll(x, y, z, seed);
        if (form == Form.SPIRE) {
            if (share > 0.92D) {
                return OBSIDIAN;
            }
            double streak = ApexNoise.value((Math.atan2(z - 0.5D, x - 0.5D) / (Math.PI * 2.0D) + 0.5D) * 12.0D, y / 30.0D, seed ^ 6L, 12);
            return streak > 0.58D ? BASALT : roll < 0.12D ? BLACKSTONE : DEEPSLATE;
        }
        if (share < 0.16D) {
            return roll < 0.1D ? COBBLED_DEEPSLATE : DEEPSLATE;
        }
        if (share < 0.40D) {
            return Math.floorMod(Math.floorDiv(y + (int) Math.round(warp * 6.0D), 4), 2) == 0 ? TUFF : ANDESITE;
        }
        if (share < snowline(x, z)) {
            return Math.floorMod(y + (int) Math.round(warp * 4.0D), 9) == 0 ? CALCITE : STONE;
        }
        return SNOW;
    }

    /**
     * The first free block over a column's real ground: trunks, leaves, plants, snow and water skipped, so a
     * mountain rises from the soil under a forest and not from the top of its trees. The server and each
     * client read their own world with this, so both agree on where the land starts.
     */
    public static int ground(BlockGetter level, int x, int z, int surface, int floor) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, surface - 1, z);
        while (at.getY() > floor) {
            BlockState state = level.getBlockState(at);
            // Water and lava are not ground: the land rises from the bed under them and displaces them.
            if (!state.isAir() && !state.canBeReplaced() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)
                    && state.getFluidState().isEmpty()) {
                return at.getY() + 1;
            }
            at.move(0, -1, 0);
        }
        return floor + 1;
    }

    /**
     * Every block of the risen land, in the order it is laid, then (for the mountain) the trees left over
     * it swept away and its gentle slopes regrown as the contour passes. {@code ground} is the first free
     * block over each column's soil, {@code surface} over everything standing on it. Geometric only.
     */
    public PrimordialEdits plan(MovingGround.Heights ground, MovingGround.Heights surface, int ox, int oy, int oz, int cap) {
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        int r = (int) Math.ceil(extent());
        int size = r * 2 + 1;
        int[] bases = new int[size * size];
        int[] targets = new int[size * size];
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int i = (dx + r) * size + dz + r;
                bases[i] = ground.top(ox + dx, oz + dz);
                targets[i] = target(bases[i], oy, dx, dz);
            }
        }
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int i = (dx + r) * size + dz + r;
                int base = bases[i];
                int n = targets[i] - base;
                if (n <= 0) {
                    continue;
                }
                int x = ox + dx;
                int z = oz + dz;
                for (int k = 0; k < n; k++) {
                    int y = base + k;
                    edits.add(BlockPos.asLong(x, y, z), due(k, n), PrimordialCell.of(PrimordialCell.CUSTOM, stratum(x, y, z, oy)));
                }
                int above = surface.top(x, z);
                for (int y = above - 1; y >= targets[i]; y--) {
                    edits.add(BlockPos.asLong(x, y, z), rise + (above - 1 - y) / 2, PrimordialCell.of(PrimordialCell.CUSTOM, CLEAR));
                }
                if (form == Form.MOUNTAIN) {
                    regrow(edits, x, z, oy, targets[i], n, slope(targets, i, size, dx, dz, r));
                }
            }
        }
        return edits.build();
    }

    /** The steepest rise from a column to any of its four neighbours. */
    private static int slope(int[] targets, int i, int size, int dx, int dz, int r) {
        int steepest = 0;
        int here = targets[i];
        if (dx > -r) steepest = Math.max(steepest, Math.abs(here - targets[i - size]));
        if (dx < r) steepest = Math.max(steepest, Math.abs(here - targets[i + size]));
        if (dz > -r) steepest = Math.max(steepest, Math.abs(here - targets[i - 1]));
        if (dz < r) steepest = Math.max(steepest, Math.abs(here - targets[i + 1]));
        return steepest;
    }

    /** A gentle column below the snowline turns green when the contour reaches its top; a few grow a plant. */
    private void regrow(PrimordialEdits.Builder edits, int x, int z, int oy, int target, int n, int steepest) {
        int top = target - 1;
        double share = (top - oy) / peak;
        if (steepest > STEEP || share >= snowline(x, z) - 0.02D) {
            return;
        }
        int due = regrowAt(share) + (int) (ApexNoise.roll(x, 0, z, seed ^ 7L) * (REGROW_JITTER + 1));
        // A stepped column shows its sides, which on grass are dirt: moss is green all round, so the steps go to moss.
        boolean moss = steepest > 0 || ApexNoise.value(x / 6.0D, z / 6.0D, seed ^ 8L, 0) > 0.62D;
        edits.add(BlockPos.asLong(x, top, z), due, PrimordialCell.of(PrimordialCell.CUSTOM, moss ? MOSS : GRASS));
        if (n >= 2 && !moss) {
            edits.add(BlockPos.asLong(x, top - 1, z), due, PrimordialCell.of(PrimordialCell.CUSTOM, DIRT));
        }
        double roll = ApexNoise.roll(x, 1, z, seed ^ 9L);
        if (!moss && roll < 0.3D) {
            edits.add(BlockPos.asLong(x, target, z), due + 3, PrimordialCell.of(PrimordialCell.CUSTOM, roll < 0.035D ? FLOWER : PLANT));
        }
    }
}

package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;

/**
 * The ground a Deep changes, as planned cells. Geometric only - positions, due ticks, payloads - so it
 * is built off the server thread; what each cell does to what stands there is DeepLaw's
 * ({@link #STRIP}, {@link #STRIP_DEEP}, {@link #TEAR}, {@link #WET} on surface columns).
 *
 * <ul>
 *   <li><b>The sea's scour</b>, front-ordered from the rim inward as the waterline passes: two passes
 *       strip the loose surface and one wets what is left; the heart is spared, and a mound of what was
 *       carried there is laid over it as the last of the water goes.</li>
 *   <li><b>The Brine Wall's</b>, outward with the crest: it tears what stands on the ground away and
 *       wets the ground behind it.</li>
 *   <li><b>Undertow's</b>: every open channel dug out from its surface down to {@link
 *       DeepShape#CHANNEL_DEPTH} under the aim, its middle first, two blocks a tick.</li>
 * </ul>
 */
public final class DeepPlan {
    /** Custom column args, as DeepLaw reads them. */
    public static final int STRIP = 0;
    public static final int TEAR = 1;
    public static final int WET = 2;
    /** The second strip, which takes soil only where the patch runs high: gullies, not a lowered plain. */
    public static final int STRIP_DEEP = 3;
    public static final int STRIP_PASSES = 2;
    public static final int TEAR_PASSES = 5;
    public static final int JITTER = 8;
    /** How tall the mound at the heart stands at its middle. */
    public static final int MOUND = 4;
    private static final int DIG_PER_TICK = 2;

    private DeepPlan() {}

    public static PrimordialEdits plan(DeepShape shape, MovingGround.Heights heights, int cx, int cy, int cz,
            int sand, int gravel, int cap) {
        return switch (shape.mode()) {
            case SEA, STILL -> scour(shape, heights, cx, cz, sand, gravel, cap);
            case WALL -> wall(shape, cx, cz, cap);
            case UNDERTOW -> undertow(shape, heights, cx, cy, cz, cap);
        };
    }

    private static PrimordialEdits scour(DeepShape shape, MovingGround.Heights heights, int cx, int cz,
            int sand, int gravel, int cap) {
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        int r = (int) Math.ceil(shape.radius());
        double r2 = shape.radius() * shape.radius();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d2 = dx * (double) dx + dz * (double) dz;
                if (d2 > r2) {
                    continue;
                }
                double d = Math.sqrt(d2);
                int x = cx + dx;
                int z = cz + dz;
                int due = shape.drainDue(d);
                if (d >= DeepShape.BASIN) {
                    long column = BlockPos.asLong(x, 0, z);
                    for (int pass = 0; pass < STRIP_PASSES; pass++) {
                        edits.add(column, due + pass * DeepShape.SCOUR_GAP + jitter(x, z, pass),
                                PrimordialCell.of(PrimordialCell.COLUMN, pass == 0 ? STRIP : STRIP_DEEP));
                    }
                    edits.add(column, due + STRIP_PASSES * DeepShape.SCOUR_GAP + jitter(x, z, 7),
                            PrimordialCell.of(PrimordialCell.COLUMN, WET));
                    continue;
                }
                int top = heights.top(x, z);
                int tall = mound(d);
                for (int layer = 0; layer < tall; layer++) {
                    int block = layer == tall - 1 || jitter(x, z, layer) % 3 != 0 ? sand : gravel;
                    edits.add(BlockPos.asLong(x, top + layer, z), due + layer, PrimordialCell.of(PrimordialCell.PLACE, block));
                }
            }
        }
        return edits.build();
    }

    private static PrimordialEdits wall(DeepShape shape, int cx, int cz, int cap) {
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        int r = (int) Math.ceil(shape.radius());
        double r2 = shape.radius() * shape.radius();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d2 = dx * (double) dx + dz * (double) dz;
                if (d2 > r2) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                int due = shape.wallDue(Math.sqrt(d2));
                long column = BlockPos.asLong(x, 0, z);
                for (int pass = 0; pass < TEAR_PASSES; pass++) {
                    edits.add(column, due + pass * 2 + jitter(x, z, pass) / 2, PrimordialCell.of(PrimordialCell.COLUMN, TEAR));
                }
                edits.add(column, due + TEAR_PASSES * 2 + JITTER, PrimordialCell.of(PrimordialCell.COLUMN, WET));
            }
        }
        return edits.build();
    }

    private static PrimordialEdits undertow(DeepShape shape, MovingGround.Heights heights, int cx, int cy, int cz, int cap) {
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        DeepChannels channels = shape.channels();
        int r = (int) Math.ceil(shape.radius());
        int floor = cy - DeepShape.CHANNEL_DEPTH;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int due = channels.due(dx, dz, shape.length());
                if (due < 0) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                int top = heights.top(x, z) - 1;
                for (int y = top; y >= floor; y--) {
                    edits.add(BlockPos.asLong(x, y, z), due + (top - y) / DIG_PER_TICK, PrimordialCell.erase());
                }
            }
        }
        return edits.build();
    }

    /** How many blocks the mound at the heart stands at {@code d}. */
    public static int mound(double d) {
        double s = d / DeepShape.BASIN;
        return s >= 1.0D ? 0 : (int) Math.round(MOUND * (1.0D - s * s));
    }

    /**
     * Smooth value noise over block columns, 0..1, {@code scale} blocks a cell: where the water leaves
     * mud, where it scours deep. Patches and puddles rather than a per-block roll, which reads as a
     * checkerboard.
     */
    public static double patch(int x, int z, double scale, int salt) {
        double px = x / scale;
        double pz = z / scale;
        int ix = (int) Math.floor(px);
        int iz = (int) Math.floor(pz);
        double fx = px - ix;
        double fz = pz - iz;
        double ux = fx * fx * (3.0D - 2.0D * fx);
        double uz = fz * fz * (3.0D - 2.0D * fz);
        double a = cell(ix, iz, salt);
        double b = cell(ix + 1, iz, salt);
        double c = cell(ix, iz + 1, salt);
        double d = cell(ix + 1, iz + 1, salt);
        double near = a + (b - a) * ux;
        double far = c + (d - c) * ux;
        return near + (far - near) * uz;
    }

    private static double cell(int x, int z, int salt) {
        int h = x * 0x27D4EB2D ^ z * 0x165667B1 ^ salt * 0x5BD1E995;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 65535.0D;
    }

    /** A column's fray for one pass: 0..{@link #JITTER}, the same every time. */
    public static int jitter(int x, int z, int pass) {
        int h = x * 0x27D4EB2D ^ z * 0x165667B1 ^ (pass + 11) * 0x5BD1E995;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return (h & 0x7FFFFFFF) % (JITTER + 1);
    }
}

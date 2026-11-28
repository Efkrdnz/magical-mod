package com.efkrdnz.magical.magic.blast;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which blocks a blast breaks, pure, and worked out a slice at a time so a crater of any size never
 * stalls a tick.
 *
 * <p>The crater is a <b>field</b>, not a fan of rays. A cell breaks when what is left of the blast
 * where it stands, {@code destruction * (1 - distance / lobed radius)}, beats what the cell asks,
 * vanilla's own {@code (resistance + 0.3) * 0.3}: so destruction is in vanilla's units (TNT is 4),
 * stone gives way only near the middle of a weak blast, and obsidian never does. The radius is a
 * smooth function of direction ({@link #lobe}), so neighbouring cells agree and the crater is a
 * ragged bowl; below the centre distance is stretched ({@link #BOWL_DEPTH}), so it is wider than it
 * is deep. A {@link Field#sphere() sphere} is not stretched: what a collapse swallows is round.
 *
 * <p>It is walked one column at a time, nearest column first, up from the centre's row and then
 * down from it; a direction stops at the first cell that holds, so a slab of bedrock or a vein of
 * obsidian shields what lies beyond it along the column. Cost is the cells looked at, about
 * {@code 2.2 r^3}, paid out over as many ticks as the budget says - where the ray planner this
 * replaced paid {@code r^3} ray steps all in the one tick of the bang.
 */
public final class BlastCrater {
    /** No crater reaches further than this, however strong. */
    public static final float MAX_REACH = 40.0F;
    /** Below the centre, distance counts this much more: a bowl, not a ball. */
    static final float BOWL_DEPTH = 1.25F;
    /** A crater reaches this far above the centre, as a share of its reach: blasts dig, they do not lift roofs off. */
    static final float ABOVE = 0.8F;
    private static final ConcurrentHashMap<Integer, int[]> COLUMNS = new ConcurrentHashMap<>();

    /** What the world says about a cell. */
    public interface Ground {
        /** Blast resistance; negative for air or anything a blast passes freely; infinite for what it may never break. */
        float resistance(int x, int y, int z);
    }

    /** What is done with a cell that gives way; false if it did not break after all (a protection said no). */
    public interface Sink {
        boolean take(int x, int y, int z);
    }

    /** A cell to break. */
    public record Cell(int x, int y, int z) {}

    private BlastCrater() {}

    /** The bowl a destruction cuts in soft ground, before its lobes: TNT's 4 gives about three and a half blocks. */
    static float bowl(float destruction) {
        return 0.75F * destruction + 0.5F;
    }

    /** The furthest any cell of the crater can be from the centre: its outer bound. */
    public static float reach(float destruction) {
        if (destruction <= 0.0F) {
            return 0.0F;
        }
        return Math.min(MAX_REACH, bowl(destruction) * 1.2F);
    }

    /**
     * A smooth function of direction, 0..1: three hashed waves over the sphere, so it varies a few
     * times round a crater and never from one cell to the next.
     */
    static float lobe(int seed, double dx, double dy, double dz) {
        return new Lobe(seed).at(dx, dy, dz);
    }

    /**
     * {@link #lobe}'s three waves worked out once: every cell of a crater asks the same seed, and the
     * fifteen hashes and two trigonometric calls a wave costs to set up are paid once a crater rather
     * than once a cell, leaving three cosines a cell.
     */
    static final class Lobe {
        private final double[] ax = new double[3];
        private final double[] ay = new double[3];
        private final double[] az = new double[3];
        private final double[] frequency = new double[3];
        private final double[] phase = new double[3];
        private static final double[] WEIGHT = {1.0D, 0.5D, 1.0D / 3.0D};
        private static final double WEIGHTS = 1.0D + 0.5D + 1.0D / 3.0D;

        Lobe(int seed) {
            for (int n = 0; n < 3; n++) {
                float a = unit(seed, n, 71, 3) * (float) (Math.PI * 2.0D);
                float y = unit(seed, n, 73, 5) * 2.0F - 1.0F;
                double flat = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
                ax[n] = Math.cos(a) * flat;
                ay[n] = y;
                az[n] = Math.sin(a) * flat;
                frequency[n] = 2.5D + 2.0D * unit(seed, n, 79, 7);
                phase[n] = unit(seed, n, 83, 11) * Math.PI * 2.0D;
            }
        }

        float at(double dx, double dy, double dz) {
            double sum = 0.0D;
            for (int n = 0; n < 3; n++) {
                double along = dx * ax[n] + dy * ay[n] + dz * az[n];
                sum += WEIGHT[n] * Math.cos(frequency[n] * along + phase[n]);
            }
            return (float) (0.5D + 0.5D * sum / WEIGHTS);
        }
    }

    /** Every column within {@code reach}, as x, z pairs, nearest first; shared by every crater of that reach. */
    static int[] columns(int reach) {
        return COLUMNS.computeIfAbsent(reach, r -> {
            List<int[]> list = new ArrayList<>();
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + z * z <= r * r) {
                        list.add(new int[] {x, z});
                    }
                }
            }
            list.sort((a, b) -> Integer.compare(a[0] * a[0] + a[1] * a[1], b[0] * b[0] + b[1] * b[1]));
            int[] out = new int[list.size() * 2];
            for (int i = 0; i < list.size(); i++) {
                out[i * 2] = list.get(i)[0];
                out[i * 2 + 1] = list.get(i)[1];
            }
            return out;
        });
    }

    public static Field field(double cx, double cy, double cz, float destruction, int seed, boolean sphere) {
        return new Field(cx, cy, cz, destruction, seed, sphere);
    }

    /** The whole crater at once, nearest column first: for tests and small blasts. */
    public static List<Cell> plan(double cx, double cy, double cz, float destruction, int seed, Ground ground) {
        List<Cell> out = new ArrayList<>();
        if (destruction <= 0.0F) {
            return out;
        }
        Field field = field(cx, cy, cz, destruction, seed, false);
        while (!field.done()) {
            field.advance(Integer.MAX_VALUE, Integer.MAX_VALUE, ground, (x, y, z) -> out.add(new Cell(x, y, z)));
        }
        return out;
    }

    /** One crater being cut: where it is up to, and the rule for every cell. */
    public static final class Field {
        private final double cx;
        private final double cy;
        private final double cz;
        private final float destruction;
        private final boolean sphere;
        private final float bowl;
        private final int[] columns;
        private final Lobe lobe;
        private final int up;
        private final int down;
        private final int outward;
        private int next;

        private Field(double cx, double cy, double cz, float destruction, int seed, boolean sphere) {
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            this.destruction = Math.max(0.0F, destruction);
            this.sphere = sphere;
            this.bowl = bowl(this.destruction);
            this.columns = this.destruction <= 0.0F ? new int[0] : columns((int) Math.ceil(reach(this.destruction)));
            this.lobe = new Lobe(seed);
            float reach = reach(this.destruction);
            this.outward = (int) Math.ceil(reach);
            this.up = (int) Math.ceil(sphere ? reach : reach * ABOVE);
            this.down = (int) Math.ceil(reach / (sphere ? 1.0F : BOWL_DEPTH));
        }

        /** The box every cell this crater can touch lies in, as min x, y, z then max x, y, z. */
        public int[] bounds() {
            int ox = floor(cx);
            int oy = floor(cy);
            int oz = floor(cz);
            return new int[] {ox - outward, oy - down, oz - outward, ox + outward, oy + up, oz + outward};
        }

        public boolean sphere() {
            return sphere;
        }

        public boolean done() {
            return next * 2 >= columns.length;
        }

        /** Columns walked so far, out of all of them. */
        public float progress() {
            return columns.length == 0 ? 1.0F : Math.min(1.0F, next * 2.0F / columns.length);
        }

        /**
         * Walks whole columns until either budget is spent: {@code looks} cells looked at, {@code takes}
         * cells handed to the sink. Returns the cells looked at. A column is never left half walked.
         */
        public int advance(int looks, int takes, Ground ground, Sink sink) {
            int looked = 0;
            int taken = 0;
            int ox = floor(cx);
            int oy = floor(cy);
            int oz = floor(cz);
            while (!done() && looked < looks && taken < takes) {
                int dx = columns[next * 2];
                int dz = columns[next * 2 + 1];
                next++;
                for (int dir = 1; dir >= -1; dir -= 2) {
                    int limit = dir > 0 ? up : down;
                    for (int step = dir > 0 ? 0 : 1; step <= limit; step++) {
                        int dy = step * dir;
                        int x = ox + dx;
                        int y = oy + dy;
                        int z = oz + dz;
                        looked++;
                        float resistance = ground.resistance(x, y, z);
                        if (Float.isInfinite(resistance)) {
                            break;
                        }
                        if (resistance < 0.0F) {
                            if (beyond(x, y, z)) {
                                break;
                            }
                            continue;
                        }
                        if (!gives(x, y, z, resistance)) {
                            break;
                        }
                        if (sink.take(x, y, z)) {
                            taken++;
                        }
                    }
                }
            }
            return looked;
        }

        /** What is left of the blast at this cell, against what it asks. */
        boolean gives(int x, int y, int z, float resistance) {
            float left = strength(x, y, z);
            return left > (resistance + 0.3F) * 0.3F;
        }

        /** Whether this cell lies past the crater's edge in every way: a column walked this far up or down is done. */
        private boolean beyond(int x, int y, int z) {
            return strength(x, y, z) <= 0.0F;
        }

        float strength(int x, int y, int z) {
            double dx = x + 0.5D - cx;
            double dy = y + 0.5D - cy;
            double dz = z + 0.5D - cz;
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 1.0E-6D) {
                return destruction;
            }
            float shape = lobe.at(dx / length, dy / length, dz / length);
            double reachHere = bowl * (0.8F + 0.4F * shape);
            double stretched = dy < 0.0D && !sphere ? -dy * BOWL_DEPTH : dy;
            double distance = Math.sqrt(dx * dx + stretched * stretched + dz * dz);
            return (float) (destruction * (1.0D - distance / reachHere));
        }
    }

    private static int floor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    /** A hash of four ints, 0..1: the same blast always cuts the same crater. */
    public static float unit(int seed, int i, int j, int k) {
        int h = seed * 0x27D4EB2D ^ i * 0x165667B1 ^ j * 0x61C88647 ^ k * 0x9E3779B9;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return (h >>> 8) / (float) (1 << 24);
    }
}

package com.efkrdnz.magical.tower.floor.firmament;

import static com.efkrdnz.magical.tower.floor.firmament.Noise.lerp;
import static com.efkrdnz.magical.tower.floor.firmament.Noise.smooth;

import com.efkrdnz.magical.tower.floor.Hash;
import com.efkrdnz.magical.tower.floor.firmament.Fragments.Ground;
import com.efkrdnz.magical.tower.floor.firmament.Rivers.Probe;
import com.efkrdnz.magical.tower.floor.firmament.Rivers.River;
import com.efkrdnz.magical.tower.floor.firmament.Shards.Shard;
import com.efkrdnz.magical.tower.floor.firmament.Tethers.Tether;
import java.util.List;

/**
 * The Torn Firmament as "what is at x, y, z", one column at a time. A column is built in layers:
 * the sea of light, the Heart, the island (its stone, river, turf, flora and hanging vines), then
 * the tethers and shards that cross it, then the upfall. There is no Minecraft here.
 */
public final class FirmamentTerrain {
    public static final FirmamentTerrain WORLD = new FirmamentTerrain(Firmament.SEED);

    /** A face of the land this near a void is a wall, where the glowing strata show. */
    private static final double WALL = 2.6;
    private static final long SALT_HILL = 71;
    private static final long SALT_RIDGE = 72;
    private static final long SALT_TERRACE = 73;
    private static final long SALT_THICK = 74;
    private static final long SALT_SPIKE = 75;
    private static final long SALT_BAND = 76;
    private static final long SALT_SEAM = 77;
    private static final long SALT_FLORA = 78;
    private static final long SALT_VINE = 79;
    private static final long SALT_TURF = 80;

    private final long seed;
    private final Noise noise;
    private final Tear tear;
    private final Fragments fragments;
    private final Shards shards;
    private final Tethers tethers;
    private final Rivers rivers;

    /** An island's column: the ground it stands on, its top and underside, and its strata plane. */
    public record Land(Ground ground, int top, int bottom, double plane, boolean spike) {}

    /** The shards, tethers and rivers that may reach one chunk. */
    public record Features(List<Shard> shards, List<Tether> tethers, List<River> rivers) {}

    public FirmamentTerrain(long seed) {
        this.seed = seed;
        this.noise = new Noise(seed);
        this.tear = new Tear(noise);
        this.fragments = new Fragments(seed, noise, tear);
        this.shards = new Shards(seed, noise, tear);
        this.tethers = new Tethers(seed, noise, tear, fragments, this);
        this.rivers = new Rivers(seed, fragments, this);
    }

    public Tear tear() {
        return tear;
    }

    public Fragments fragments() {
        return fragments;
    }

    public Shards shards() {
        return shards;
    }

    public Rivers rivers() {
        return rivers;
    }

    public Features features(int minX, int minZ) {
        int x = minX & ~15;
        int z = minZ & ~15;
        return new Features(shards.near(x, z), tethers.near(x, z), rivers.near(x, z));
    }

    public Zone zone(int x, int y, int z) {
        return Zone.of(tear.breakage(x, z), tear.riftDistance(x, z), y);
    }

    /** The island under (x, z), before any river is cut into it, or null over the void. */
    public Land land(int x, int z) {
        Ground ground = fragments.at(x + 0.5, z + 0.5);
        if (!ground.land()) {
            return null;
        }
        double breakage = ground.breakage();
        double plane = ground.body().plane(x + 0.5, z + 0.5);
        double ridge = Math.max(0, noise.ridged(x / 850.0, z / 850.0, SALT_RIDGE) - 0.35) / 0.65;
        double hills = (22 * noise.fbm(x / 190.0, z / 190.0, 3, SALT_HILL) + 75 * ridge * ridge * ridge)
                * lerp(smooth(0, 0.6, breakage), 1.0, 0.45);
        double drop = 0;
        if (ground.rim() > 0) {
            // The rift's rim steps down toward the chasm in terraces.
            double raw = 260 * ground.rim() + 10 * noise.grad(x / 40.0, z / 40.0, SALT_TERRACE);
            drop = Math.floor(Math.max(0, raw) / 24) * 24;
        }
        int top = (int) Math.round(plane + hills - drop);
        double coast = Math.max(0, Math.min(ground.coast(), 400));
        double deepest = lerp(smooth(0.1, 0.9, breakage), 430, 150);
        double profile = Math.sqrt(Math.min(1, coast / 95));
        double thick = Math.max(16 + 0.55 * coast, deepest * profile);
        thick *= 0.78 + 0.44 * noise.unit(x / 46.0, z / 46.0, 2, SALT_THICK);
        double spikeNoise = noise.ridged(x / 31.0, z / 31.0, SALT_SPIKE);
        boolean spike = false;
        if (spikeNoise > 0.8) {
            double k = (spikeNoise - 0.8) / 0.2;
            thick += 110 * k * k * profile;
            spike = k > 0.55;
        }
        if (ground.rim() > 0) {
            // The rim's walls fall sheer, almost to the sea, from well back of the lip.
            thick = lerp(smooth(0.0, 0.55, ground.rim()), thick, top - (Firmament.LOWEST_LAND + 10));
        }
        int bottom = Math.max(Firmament.LOWEST_LAND, (int) Math.round(top - thick));
        return new Land(ground, top, Math.min(bottom, top), plane, spike);
    }

    public void column(int x, int z, Column out) {
        column(x, z, features(x, z), out);
    }

    public void column(int x, int z, Features features, Column out) {
        for (int y = Firmament.SEA_BOTTOM; y <= Firmament.SEA_TOP; y++) {
            out.set(y, Mat.RIFT_LIGHT);
        }
        tear.heart(x, z, out);
        River upfall = null;
        Land land = land(x, z);
        if (land != null) {
            upfall = island(x, z, land, features.rivers(), out);
        } else {
            upfall = upfallOver(x, z, features.rivers());
        }
        for (Tether tether : features.tethers()) {
            tethers.column(tether, x, z, out);
        }
        for (Shard shard : features.shards()) {
            shards.column(shard, x, z, out);
        }
        if (upfall != null) {
            int base = upfall.level() - 2;
            for (int y = base; y <= upfall.level(); y++) {
                out.set(y, Mat.UPFALL);
            }
            for (int y = upfall.level() + 1; y <= upfall.upfallTop(); y++) {
                out.fillAir(y, Mat.UPFALL);
            }
        }
    }

    private static River upfallOver(int x, int z, List<River> rivers) {
        for (River river : rivers) {
            Probe probe = Rivers.probe(river, x + 0.5, z + 0.5);
            if (probe != null && probe.inUpfall()) {
                return river;
            }
        }
        return null;
    }

    /** Writes the island's column and returns the river whose upfall rises from it, if any. */
    private River island(int x, int z, Land land, List<River> nearby, Column out) {
        int surface = land.top();
        int water = Integer.MIN_VALUE;
        River upfall = null;
        for (River river : nearby) {
            Probe probe = Rivers.probe(river, x + 0.5, z + 0.5);
            if (probe == null) {
                continue;
            }
            if (probe.inUpfall()) {
                upfall = river;
            }
            if (probe.inChannel() || probe.inUpfall()) {
                water = Math.max(water, river.level());
                surface = Math.min(surface, river.level() - 3);
            } else {
                int bank = (int) Math.round(river.level() + 1 + (probe.distance() - probe.halfWidth()) * 1.3);
                surface = Math.min(surface, bank);
            }
        }
        surface = Math.max(surface, land.bottom());
        boolean wall = land.ground().edge() < WALL;
        double band = 9 * noise.grad(x / 70.0, z / 70.0, SALT_BAND);
        boolean wet = water != Integer.MIN_VALUE;
        for (int y = land.bottom(); y <= surface; y++) {
            out.set(y, y == surface && !wet ? turf(x, z, land) : stone(x, y, z, land, band, wall));
        }
        if (land.spike()) {
            int tip = 2 + (int) (5 * Hash.unit(seed, x, z, SALT_SPIKE));
            for (int y = land.bottom(); y < land.bottom() + tip && y < surface; y++) {
                out.set(y, Mat.RIFT_CRYSTAL);
            }
        }
        if (wet) {
            for (int y = water - 2; y <= water; y++) {
                out.set(y, Mat.WATER);
            }
        } else {
            flora(x, z, surface, land, out);
        }
        if (land.ground().coast() > 4 && Hash.unit(seed, x, z, SALT_VINE) < 0.06) {
            int vine = 2 + (int) (14 * Hash.unit(seed, x, z, SALT_VINE + 1));
            for (int y = land.bottom() - 1; y >= land.bottom() - vine && y > Firmament.LOWEST_LAND; y--) {
                out.set(y, Mat.VEIL_VINE);
            }
        }
        return upfall;
    }

    private Mat turf(int x, int z, Land land) {
        double breakage = land.ground().breakage();
        if (breakage > 0.82 && Hash.unit(seed, x, z, SALT_TURF) < (breakage - 0.82) * 3) {
            return Mat.CALCITE;
        }
        return Mat.STARMOSS;
    }

    /**
     * The stone at depth. Strata are laid in bands measured from the island's own plane, so a
     * tilted island shows tilted strata, and two halves of one torn crust show the same bands
     * across the gap between them.
     */
    private Mat stone(int x, int y, int z, Land land, double band, boolean wall) {
        int depth = land.top() - y;
        double local = y - land.plane() + band;
        boolean deep = local < -140;
        if (wall) {
            if (Math.floorMod((int) Math.floor(local), 26) < 4) {
                return deep ? Mat.VEINED_DEEPSLATE : Mat.VEINED_STONE;
            }
            if (Hash.unit(seed, x * 31L + z, y, SALT_SEAM) < 0.22) {
                return Mat.SEAM_STONE;
            }
        }
        if (y - land.bottom() < 3) {
            return Hash.unit(seed, x * 31L + z, y, SALT_SEAM + 1) < 0.5 ? Mat.COBBLED_DEEPSLATE : Mat.DEEPSLATE;
        }
        if (depth <= 3) {
            return Mat.CALCITE;
        }
        double r = Hash.unit(seed, Math.floorDiv((int) Math.floor(local), 13), 0, SALT_BAND);
        if (r < 0.025) {
            return Mat.AMETHYST;
        }
        if (deep) {
            return r < 0.55 ? Mat.DEEPSLATE : r < 0.75 ? Mat.SMOOTH_BASALT : r < 0.9 ? Mat.TUFF : Mat.COBBLED_DEEPSLATE;
        }
        return r < 0.32 ? Mat.CALCITE : r < 0.62 ? Mat.TUFF : r < 0.78 ? Mat.DRIPSTONE : r < 0.92 ? Mat.SMOOTH_BASALT : Mat.DEEPSLATE;
    }

    private void flora(int x, int z, int surface, Land land, Column out) {
        if (out.get(surface) != Mat.STARMOSS) {
            return;
        }
        double h = Hash.unit(seed, x, z, SALT_FLORA);
        double breakage = land.ground().breakage();
        if ((breakage > 0.55 || land.ground().edge() < 6) && h > 0.965) {
            out.set(surface + 1, Mat.CRYSTAL_SHRUB);
        } else if (breakage < 0.85 && noise.unit(x / 38.0, z / 38.0, 2, SALT_FLORA) > 0.62 && h < 0.22) {
            out.set(surface + 1, Mat.FROND_LOWER);
            out.set(surface + 2, Mat.FROND_UPPER);
        } else if (h < 0.30) {
            out.set(surface + 1, Mat.GLIMMER_GRASS);
        }
    }

    /** The highest standing block of the finished column at (x, z), or {@code MIN_Y - 1} over the open sea. */
    public int surface(int x, int z) {
        Column column = new Column();
        column(x, z, column);
        for (int y = column.top(); y > Firmament.SEA_TOP; y--) {
            if (column.get(y).solid()) {
                return y;
            }
        }
        return Firmament.MIN_Y - 1;
    }
}

package com.efkrdnz.magical.tower.site;

import java.util.Arrays;

/**
 * The overworld tower as a body you can be in: where its inside is, where its walls are, and where
 * its door is, measured once from the blueprint's own blocks so a rebuilt tower is measured afresh.
 * Pure: coordinates are relative to the box's lowest corner, a cell's centre at {@code index + 0.5}.
 *
 * <p>The tower is a tapering hollow shell. Each layer is measured along {@link #RAYS} rays from the
 * axis: the first solid block met coming in from outside is the wall's outer face, the first air
 * after it (no more than {@link #WALL_SCAN} in) its inner face, and the layer keeps the median of
 * each over the rays that met a wall, so a window or a pillar moves neither. A point is
 * {@link Zone#INSIDE} within the inner face, {@link Zone#WALL} between the faces and a little past
 * the outer one (a window ledge, the steps at the foot), and {@link Zone#GATE} in the doorway: the
 * opening through the wall on the bearing from the axis to the spawn, as wide and as tall as it is.
 */
public final class TowerShape {
    /** One ray every two degrees. */
    static final int RAYS = 180;
    /** How far in from the outer face a wall may run; anything deeper is a floor, not the wall. */
    static final double WALL_SCAN = 8.0D;
    /** How far past the outer face still counts as on the tower: ledges, sills, the steps at the foot. */
    static final double WALL_MARGIN = 1.5D;
    /** The layer the doorway is measured on: above a threshold step, below any arch. */
    static final int DOOR_LAYER = 3;

    /** Whether a cell of the blueprint is anything but air. */
    public interface Grid {
        boolean solid(int x, int y, int z);
    }

    public enum Zone { OUTSIDE, WALL, GATE, INSIDE }

    private final double centreX;
    private final double centreZ;
    private final int height;
    private final float[] inner;
    private final float[] outer;
    private final double gateBearing;
    private final double gateHalfAngle;
    private final int gateTop;

    private TowerShape(double centreX, double centreZ, int height, float[] inner, float[] outer,
            double gateBearing, double gateHalfAngle, int gateTop) {
        this.centreX = centreX;
        this.centreZ = centreZ;
        this.height = height;
        this.inner = inner;
        this.outer = outer;
        this.gateBearing = gateBearing;
        this.gateHalfAngle = gateHalfAngle;
        this.gateTop = gateTop;
    }

    /**
     * Measures a tower of {@code width x height x depth} whose door faces the spawn at
     * {@code (spawnX, spawnZ)}. Layer 0 is the floor and has no wall; a layer no ray finds a wall on
     * has no inside.
     */
    public static TowerShape measure(Grid grid, int width, int height, int depth, double spawnX, double spawnZ) {
        double cx = width / 2.0D;
        double cz = depth / 2.0D;
        float[] inner = new float[height];
        float[] outer = new float[height];
        Arrays.fill(inner, -1.0F);
        Arrays.fill(outer, -1.0F);
        double reach = Math.max(width, depth) / 2.0D + 2.0D;
        double[] ins = new double[RAYS];
        double[] outs = new double[RAYS];
        for (int y = 1; y < height; y++) {
            int hits = 0;
            for (int ray = 0; ray < RAYS; ray++) {
                double angle = 2.0D * Math.PI * ray / RAYS;
                double dx = Math.cos(angle);
                double dz = Math.sin(angle);
                double face = firstSolid(grid, width, depth, cx, cz, dx, dz, y, reach);
                if (face < 0.0D) {
                    continue;
                }
                double r = face;
                while (r > 0.0D && face - r < WALL_SCAN && solidAt(grid, width, depth, cx + dx * r, y, cz + dz * r)) {
                    r -= 0.5D;
                }
                outs[hits] = face;
                ins[hits] = Math.max(0.0D, r);
                hits++;
            }
            if (hits > 0) {
                outer[y] = (float) median(outs, hits);
                inner[y] = (float) median(ins, hits);
            }
        }
        double bearing = Math.atan2(spawnZ - cz, spawnX - cx);
        int layer = Math.min(DOOR_LAYER, height - 1);
        double mid = (inner[layer] + outer[layer]) / 2.0D;
        double gateHalf = 0.0D;
        int top = 0;
        double ox = cx + Math.cos(bearing) * mid;
        double oz = cz + Math.sin(bearing) * mid;
        if (inner[layer] >= 0.0F && !solidAt(grid, width, depth, ox, layer, oz)) {
            double px = -Math.sin(bearing);
            double pz = Math.cos(bearing);
            double halfWidth = 0.0D;
            while (halfWidth < mid && !solidAt(grid, width, depth, ox + px * (halfWidth + 1.0D), layer, oz + pz * (halfWidth + 1.0D))
                    && !solidAt(grid, width, depth, ox - px * (halfWidth + 1.0D), layer, oz - pz * (halfWidth + 1.0D))) {
                halfWidth += 1.0D;
            }
            gateHalf = (halfWidth + 1.0D) / mid;
            top = 1;
            while (top + 1 < height && inner[top + 1] >= 0.0F && !solidAt(grid, width, depth, ox, top + 1, oz)) {
                top++;
            }
        }
        return new TowerShape(cx, cz, height, inner, outer, bearing, gateHalf, top);
    }

    private static double firstSolid(Grid grid, int width, int depth, double cx, double cz, double dx, double dz, int y, double reach) {
        for (double r = reach; r > 0.0D; r -= 0.5D) {
            if (solidAt(grid, width, depth, cx + dx * r, y, cz + dz * r)) {
                return r;
            }
        }
        return -1.0D;
    }

    private static boolean solidAt(Grid grid, int width, int depth, double x, int y, double z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        return ix >= 0 && iz >= 0 && ix < width && iz < depth && grid.solid(ix, y, iz);
    }

    private static double median(double[] values, int count) {
        double[] sorted = Arrays.copyOf(values, count);
        Arrays.sort(sorted);
        return sorted[count / 2];
    }

    /** Where a point is, relative to the box's lowest corner; {@code y} is the feet. */
    public Zone zone(double x, double y, double z) {
        int layer = (int) Math.floor(y);
        if (layer < 1 || layer >= height || outer[layer] < 0.0F) {
            return Zone.OUTSIDE;
        }
        double dx = x - centreX;
        double dz = z - centreZ;
        double r = Math.sqrt(dx * dx + dz * dz);
        if (r > outer[layer] + WALL_MARGIN) {
            return Zone.OUTSIDE;
        }
        if (inGate(layer, dx, dz, r)) {
            return Zone.GATE;
        }
        return r < inner[layer] ? Zone.INSIDE : Zone.WALL;
    }

    private boolean inGate(int layer, double dx, double dz, double r) {
        if (gateTop == 0 || layer > gateTop || r < inner[layer] - WALL_MARGIN) {
            return false;
        }
        double off = Math.atan2(dz, dx) - gateBearing;
        off = Math.atan2(Math.sin(off), Math.cos(off));
        return Math.abs(off) <= gateHalfAngle;
    }

    /** Whether the straight path between two points passes through the doorway: a fast mover may cross it inside one tick. */
    public boolean crossesGate(double x0, double y0, double z0, double x1, double y1, double z1) {
        double length = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        int steps = Math.max(1, (int) Math.ceil(length / 0.25D));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            if (zone(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t) == Zone.GATE) {
                return true;
            }
        }
        return false;
    }

    /** Whether a doorway faces the spawn: with none, nothing can be let in. */
    public boolean hasGate() {
        return gateTop > 0;
    }

    /** The doorway, for the log: its top layer and its width in blocks through the middle of the wall. */
    public String describeGate() {
        if (!hasGate()) {
            return "no doorway faces the spawn";
        }
        int layer = Math.min(DOOR_LAYER, height - 1);
        double mid = (inner[layer] + outer[layer]) / 2.0D;
        return String.format("doorway on layers 1..%d, %.0f blocks wide", gateTop, 2.0D * gateHalfAngle * mid - 1.0D);
    }
}

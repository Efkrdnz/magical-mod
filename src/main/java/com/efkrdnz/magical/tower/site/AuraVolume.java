package com.efkrdnz.magical.tower.site;

import com.efkrdnz.magical.entity.TowerAuraShape;

/**
 * The space the overworld tower's aura encloses: a solid of revolution about a vertical axis through
 * {@code (x, z)}, from the anchor at {@code y} up {@code height} blocks, its radius bending from
 * {@code bottom} to {@code top} exactly as the shell is drawn ({@link TowerAuraShape}). Magic that
 * touches it is dispelled, so the question is only ever "is this point in it" and "where does this
 * segment first enter it". Pure: no level, no entity.
 */
public record AuraVolume(double x, double y, double z, float bottom, float top, float height) {
    /** How finely a segment is walked before the crossing is narrowed down. */
    static final double STEP = 0.5D;
    /** Halvings that narrow a crossing from one step to a sixty-fourth of one. */
    private static final int REFINE = 6;

    /** The same volume moved by a whole offset: the blueprint's aura set down at the tower's corner. */
    public AuraVolume moved(double dx, double dy, double dz) {
        return new AuraVolume(x + dx, y + dy, z + dz, bottom, top, height);
    }

    /** The shell's radius at height {@code py}; the ends are flat, so outside them it is the end's. */
    public double radiusAt(double py) {
        return TowerAuraShape.radiusAt(bottom, top, (float) ((py - y) / height));
    }

    /** Whether a point lies within {@code pad} of the volume (a body's half width, for a body). */
    public boolean contains(double px, double py, double pz, double pad) {
        if (py < y - pad || py > y + height + pad) {
            return false;
        }
        double r = radiusAt(py) + pad;
        double dx = px - x;
        double dz = pz - z;
        return dx * dx + dz * dz <= r * r;
    }

    /**
     * How far along the segment from {@code (fx, fy, fz)} to {@code (tx, ty, tz)} it first enters the
     * volume, as a fraction 0..1, or -1 if it never does. A segment that starts inside enters at 0.
     */
    public double entry(double fx, double fy, double fz, double tx, double ty, double tz) {
        if (contains(fx, fy, fz, 0.0D)) {
            return 0.0D;
        }
        if (missesTheBounds(fx, fy, fz, tx, ty, tz)) {
            return -1.0D;
        }
        double length = Math.sqrt((tx - fx) * (tx - fx) + (ty - fy) * (ty - fy) + (tz - fz) * (tz - fz));
        int steps = Math.max(1, (int) Math.ceil(length / STEP));
        double outside = 0.0D;
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            if (containsAt(t, fx, fy, fz, tx, ty, tz)) {
                double inside = t;
                for (int k = 0; k < REFINE; k++) {
                    double mid = (outside + inside) * 0.5D;
                    if (containsAt(mid, fx, fy, fz, tx, ty, tz)) {
                        inside = mid;
                    } else {
                        outside = mid;
                    }
                }
                return inside;
            }
            outside = t;
        }
        return -1.0D;
    }

    private boolean containsAt(double t, double fx, double fy, double fz, double tx, double ty, double tz) {
        return contains(fx + (tx - fx) * t, fy + (ty - fy) * t, fz + (tz - fz) * t, 0.0D);
    }

    /** A segment whose box never meets the volume's box cannot enter it: most beams in the world. */
    private boolean missesTheBounds(double fx, double fy, double fz, double tx, double ty, double tz) {
        double r = TowerAuraShape.widest(bottom, top);
        return Math.max(fx, tx) < x - r || Math.min(fx, tx) > x + r
                || Math.max(fz, tz) < z - r || Math.min(fz, tz) > z + r
                || Math.max(fy, ty) < y || Math.min(fy, ty) > y + height;
    }
}

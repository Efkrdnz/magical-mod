package com.efkrdnz.magical.tower.floor.firmament;

/**
 * Where the sea of light throws a fallen player back to: the nearest island top that is firm
 * ground, well back from any edge. The search walks rings outward from where the player fell.
 */
public final class RiftReturn {
    /** The landing stands at least this far from any edge, crack or fissure. */
    public static final double FIRM = 6.0;
    public static final int SEARCH = 640;
    private static final int STEP = 8;

    private RiftReturn() {}

    /** The block to land on, as {x, y, z} with y the first air above the ground. */
    public static int[] landing(FirmamentTerrain terrain, int x, int z) {
        for (int r = 0; r <= SEARCH; r += STEP) {
            int steps = r == 0 ? 1 : (int) Math.ceil(2 * Math.PI * r / STEP);
            for (int s = 0; s < steps; s++) {
                double angle = 2 * Math.PI * s / steps;
                int px = x + (int) Math.round(Math.cos(angle) * r);
                int pz = z + (int) Math.round(Math.sin(angle) * r);
                FirmamentTerrain.Land land = terrain.land(px, pz);
                if (land != null && land.ground().edge() > FIRM) {
                    return new int[] {px, terrain.surface(px, pz) + 1, pz};
                }
            }
        }
        return new int[] {0, terrain.surface(0, 0) + 1, 0};
    }
}

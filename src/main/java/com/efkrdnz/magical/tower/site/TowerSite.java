package com.efkrdnz.magical.tower.site;

/**
 * Where the overworld tower stands in a new world and where a new player arrives in front of it, as
 * arithmetic on the blueprint's size and nothing else. Pure.
 *
 * <p>The blueprint's box is centred on x 0, z 0: a box of odd width puts its middle column exactly
 * on the axis, an even one half a block to the negative side. Its bottom layer is the ground floor
 * and sits on the top block of the terrain at 0, 0 - raised to sea level when 0, 0 is water, so the
 * floor stands clear of the waves, lowered if the tower would otherwise run out of the top of the
 * world, and never below its floor. The spawn keeps the same offset from the box that the builder
 * gave it in the world the tower was built in.
 */
public record TowerSite(int width, int height, int depth, int spawnX, int spawnY, int spawnZ) {
    public TowerSite {
        if (width < 1 || height < 1 || depth < 1) {
            throw new IllegalArgumentException("A tower site needs a box: " + width + "x" + height + "x" + depth);
        }
    }

    /** The west edge of the box: its middle column on x 0. */
    public int minX() {
        return -(width / 2);
    }

    /** The north edge of the box: its middle row on z 0. */
    public int minZ() {
        return -(depth / 2);
    }

    /**
     * The y of the box's bottom layer: the top block of the terrain under the middle, replaced by the
     * floor, and at least {@code seaLevel}; lowered until the crown fits under {@code maxY} and never
     * under {@code minY}.
     *
     * @param surface the highest occupied block at 0, 0 before the tower stands there, water included
     * @param seaLevel the first y above the sea's surface
     * @param minY the lowest buildable y, inclusive
     * @param maxY the highest buildable y, inclusive
     */
    public int floorY(int surface, int seaLevel, int minY, int maxY) {
        int highest = maxY - height + 1;
        return Math.max(minY, Math.min(Math.max(surface, seaLevel), highest));
    }

    /** Where a new player arrives: {@code {x, y, z}}, the builder's offset from the box carried over. */
    public int[] spawn(int floorY) {
        return new int[] {minX() + spawnX, floorY + spawnY, minZ() + spawnZ};
    }
}

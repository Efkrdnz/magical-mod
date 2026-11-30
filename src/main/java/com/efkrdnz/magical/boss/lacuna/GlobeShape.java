package com.efkrdnz.magical.boss.lacuna;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Which block cells the Lacuna's globe takes, relative to the cell its centre stands in. Pure.
 *
 * <p>The sphere is centred on the middle of that cell. Below the floor nothing is touched; the
 * floor is one flat disc right across the sphere; above it the inside is hollowed to air, and the
 * outermost band, every cell whose middle lies between {@code R - 1} and {@code R} of the centre,
 * is the shell. A step from one cell to the next across a face changes the distance from the
 * centre by at most one, so no fluid and no body moving cell to cell can cross a band that thick:
 * the shell and the floor together close the inside off, watertight.
 */
public record GlobeShape(int radius) {

    public static final int SMALLEST = 4;
    public static final int LARGEST = 24;
    /** The globe the Lacuna raises: 32 blocks across, 256 to an eye shrunk to an eighth. */
    public static final int DEFAULT = 16;

    public enum Cell { NONE, FLOOR, SHELL, HOLLOW }

    /** A cell the globe takes and what it becomes. */
    public record Placed(int dx, int dy, int dz, Cell cell) {}

    public GlobeShape {
        radius = Math.max(SMALLEST, Math.min(LARGEST, radius));
    }

    /** The floor's height relative to the centre cell: half the radius down. */
    public int floorOffset() {
        return -Math.round(radius * 0.5F);
    }

    /** What the cell at this offset becomes. */
    public Cell at(int dx, int dy, int dz) {
        int floor = floorOffset();
        if (dy < floor) {
            return Cell.NONE;
        }
        double distance = Math.sqrt((double) dx * dx + (double) dy * dy + (double) dz * dz);
        if (distance >= radius) {
            return Cell.NONE;
        }
        if (dy == floor) {
            return Cell.FLOOR;
        }
        return distance >= radius - 1 ? Cell.SHELL : Cell.HOLLOW;
    }

    /** Whether a point, relative to the sphere's centre, is inside the room above the floor. */
    public boolean holds(double dx, double dy, double dz) {
        return dy > floorOffset() + 0.5 && dx * dx + dy * dy + dz * dz < (double) (radius - 1) * (radius - 1);
    }

    /**
     * Every cell the globe takes, in the order to take them: the floor and the shell first, so the
     * room is closed before it is emptied, then the inside from the top down, so sand and gravel
     * are taken before what they stand on and never fall into it.
     */
    public List<Placed> plan() {
        List<Placed> walls = new ArrayList<>();
        List<Placed> inside = new ArrayList<>();
        for (int dy = floorOffset(); dy < radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    Cell cell = at(dx, dy, dz);
                    if (cell == Cell.HOLLOW) {
                        inside.add(new Placed(dx, dy, dz, cell));
                    } else if (cell != Cell.NONE) {
                        walls.add(new Placed(dx, dy, dz, cell));
                    }
                }
            }
        }
        inside.sort(Comparator.comparingInt(Placed::dy).reversed());
        walls.addAll(inside);
        return walls;
    }

    /** How far across the floor is, in blocks, as a shrunk eye of this factor sees it. */
    public double apparentFloorWidth(double factor) {
        double depth = -floorOffset();
        return 2.0 * Math.sqrt(Math.max(0.0, (double) radius * radius - depth * depth)) / factor;
    }
}

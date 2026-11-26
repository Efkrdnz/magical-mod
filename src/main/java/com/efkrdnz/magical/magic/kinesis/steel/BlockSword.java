package com.efkrdnz.magical.magic.kinesis.steel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The sword so many blocks make: grip, guard and blade, as long as they reach to, with what is left over on its sides.
 * Every block has a place and no place has two. Pure; {@code BlockSwordTest} pins it.
 *
 * @param length in blocks, from the pommel to the point
 */
public record BlockSword(List<Cell> cells, int length) {
    /** One block: across, along from the pommel, and through. */
    public record Cell(int x, int y, int z) {}

    /** The least that has all of its parts. */
    public static final int LEAST = 12;
    public static final int LONGEST = 30;
    public static final int MOST = 512;
    /** How large a block of it is in the hands. */
    public static final double SCALE = 0.6D;
    private static final double GRIP = 0.2D;
    private static final double POINT = 0.8D;

    private static final Map<Integer, BlockSword> MADE = new ConcurrentHashMap<>();

    public static BlockSword of(int blocks) {
        return MADE.computeIfAbsent(Math.max(1, Math.min(MOST, blocks)), BlockSword::made);
    }

    private static BlockSword made(int blocks) {
        int length = 1;
        List<Cell> cells = List.of(new Cell(0, 0, 0));
        for (int tall = 2; tall <= LONGEST; tall++) {
            List<Cell> made = shape(tall);
            if (made.size() > blocks) {
                break;
            }
            cells = made;
            length = tall;
        }
        return new BlockSword(padded(cells, length, blocks), length);
    }

    /** From the grip to the point, in the hands. */
    public double blade() {
        return (length - grip(length) * 0.5D) * SCALE;
    }

    /** Where along it the hand is, in blocks. */
    public double held() {
        return grip(length) * 0.5D;
    }

    /** What it lands. */
    public double hit() {
        return 3.0D * Math.cbrt(cells.size());
    }

    private static int grip(int length) {
        return Math.max(1, (int) Math.round(length * GRIP));
    }

    private static List<Cell> shape(int length) {
        List<Cell> cells = new ArrayList<>();
        for (int y = 0; y < length; y++) {
            int wide = (int) Math.floor(half(y, length));
            int deep = (int) Math.floor(through(y, length));
            for (int x = -wide; x <= wide; x++) {
                for (int z = -deep; z <= deep; z++) {
                    cells.add(new Cell(x, y, z));
                }
            }
        }
        return cells;
    }

    private static boolean isGuard(int y, int length) {
        return y >= grip(length) && y < grip(length) + Math.max(1, Math.round(length / 15.0F));
    }

    private static double half(int y, int length) {
        if (y < grip(length)) {
            return 0.02D * length;
        }
        if (isGuard(y, length)) {
            return Math.max(1.0D, 0.17D * length);
        }
        double u = y / (double) length;
        double taper = u < POINT ? 1.0D : Math.max(0.0D, (1.0D - u) / (1.0D - POINT));
        return 0.085D * length * taper;
    }

    private static double through(int y, int length) {
        return y < grip(length) ? 0.02D * length : isGuard(y, length) ? 0.045D * length : 0.04D * length * Math.min(1.0D, (length - y) / (0.25D * length));
    }

    /** What is left over lies on the blade, nearest to its middle first. */
    private static List<Cell> padded(List<Cell> cells, int length, int blocks) {
        if (cells.size() >= blocks) {
            return List.copyOf(cells);
        }
        record Room(Cell cell, double off) {}
        java.util.Set<Cell> taken = new java.util.HashSet<>(cells);
        List<Room> rooms = new ArrayList<>();
        int out = 2;
        while (rooms.size() + cells.size() < blocks && out < 64) {
            rooms.clear();
            for (int y = grip(length); y < length; y++) {
                double wide = half(y, length) + 0.5D;
                double deep = through(y, length) + 0.5D;
                for (int x = -out; x <= out; x++) {
                    for (int z = -out; z <= out; z++) {
                        Cell cell = new Cell(x, y, z);
                        if (!taken.contains(cell)) {
                            // It is thickened before it is widened, and at its foot before its point.
                            rooms.add(new Room(cell, Math.max(Math.abs(x) / wide, 0.9D * Math.abs(z) / (deep + 0.3D)) + 0.25D * y / length));
                        }
                    }
                }
            }
            out++;
        }
        rooms.sort(Comparator.comparingDouble(Room::off).thenComparingInt(room -> room.cell().y()).thenComparingInt(room -> room.cell().x())
                .thenComparingInt(room -> room.cell().z()));
        List<Cell> all = new ArrayList<>(cells);
        for (int i = 0; i < rooms.size() && all.size() < blocks; i++) {
            all.add(rooms.get(i).cell());
        }
        return List.copyOf(all);
    }
}

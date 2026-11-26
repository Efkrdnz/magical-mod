package com.efkrdnz.magical.magic.kinesis.soul;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The figure so many blocks make: whole blocks, two legs, a trunk, two arms and a head, as large as they reach
 * to, and what is left over on its back. Pure; {@code GolemPlanTest} pins it.
 *
 * @param width  of the trunk and the arms
 * @param height from the soles to the crown
 */
public record GolemPlan(List<Cell> cells, int width, int height, int depth) {
    public enum Part { HEAD, TRUNK, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG }

    /** One block: its low corner, x from the middle of the figure, y from its soles, z from its middle, ahead positive. */
    public record Cell(Part part, double x, int y, double z) {}

    /** How tall a figure of good proportions is for the cube root of its blocks. */
    private static final double TALL = 2.1D;
    /** What a layer of blocks left over costs a figure against one out of proportion. */
    private static final double LEFT_OVER = 0.6D;
    private static final int THICKEST = 5;
    private static final GolemPlan SMALLEST = new Figure(1, 2, 1, 1, 1, 1, 1).plan();
    /** The least that has all of its parts. */
    public static final int WHOLE = SMALLEST.cells.size();

    public static GolemPlan of(int blocks) {
        if (blocks < WHOLE) {
            // Too little for all of it: it stands on what it has.
            List<Cell> some = SMALLEST.cells.subList(0, Math.max(1, blocks));
            int low = some.stream().mapToInt(Cell::y).min().orElse(0);
            return measured(some.stream().map(cell -> new Cell(cell.part, cell.x, cell.y - low, cell.z)).toList());
        }
        for (int tall = (int) Math.round(TALL * Math.cbrt(blocks)); tall > SMALLEST.height; tall--) {
            Figure best = Figure.best(tall, blocks);
            if (best != null) {
                return best.plan().padded(blocks);
            }
        }
        return SMALLEST.padded(blocks);
    }

    public float health() {
        return (float) (20.0D + 3.0D * Math.pow(cells.size(), 0.75D));
    }

    /** What its blow is of the damage of the skill. */
    public double force() {
        return 0.5D + Math.cbrt(cells.size()) / 6.0D;
    }

    /** A figure by its measures: the thickness of a limb, the trunk, the length of the legs and the arms, the head. */
    private record Figure(int limb, int wide, int deep, int trunk, int legs, int arms, int head) {
        /** Of all that are so tall and can be made, the one nearest to good proportions with the least left over. */
        private static Figure best(int tall, int blocks) {
            Figure best = null;
            double least = Double.MAX_VALUE;
            for (int limb = 1; limb <= THICKEST; limb++) {
                for (int head = 1; head <= 2 * limb; head++) {
                    for (int trunk = limb; trunk < tall - head; trunk++) {
                        for (int wide = 2 * limb; wide <= 3 * limb + 1; wide++) {
                            for (int deep = limb; deep <= 2 * limb; deep++) {
                                int legs = tall - head - trunk;
                                int arms = Math.clamp(Math.round(tall * 0.43F), 1, legs + trunk);
                                Figure figure = new Figure(limb, wide, deep, trunk, legs, arms, head);
                                int left = blocks - figure.blocks();
                                double cost = figure.strangeness(tall) + LEFT_OVER * left / (wide * trunk);
                                if (left >= 0 && cost < least) {
                                    least = cost;
                                    best = figure;
                                }
                            }
                        }
                    }
                }
            }
            return best;
        }

        private int blocks() {
            return 2 * limb * limb * (legs + arms) + wide * trunk * deep + head * head * head;
        }

        private double strangeness(int tall) {
            return off(limb, 0.18D * tall) + off(wide, 0.46D * tall) + off(deep, 0.24D * tall) + off(trunk, 0.38D * tall)
                    + off(legs, 0.36D * tall) + off(head, 0.24D * tall);
        }

        private static double off(int is, double good) {
            double by = is / good - 1.0D;
            return by * by;
        }

        private GolemPlan plan() {
            List<Cell> cells = new ArrayList<>();
            box(cells, Part.HEAD, -head * 0.5D, legs + trunk, -head * 0.5D, head, head, head);
            box(cells, Part.TRUNK, -wide * 0.5D, legs, -deep * 0.5D, wide, trunk, deep);
            int low = legs + trunk - arms;
            box(cells, Part.LEFT_ARM, -wide * 0.5D - limb, low, -limb * 0.5D, limb, arms, limb);
            box(cells, Part.RIGHT_ARM, wide * 0.5D, low, -limb * 0.5D, limb, arms, limb);
            box(cells, Part.LEFT_LEG, -wide * 0.5D, 0, -limb * 0.5D, limb, legs, limb);
            box(cells, Part.RIGHT_LEG, wide * 0.5D - limb, 0, -limb * 0.5D, limb, legs, limb);
            return measured(cells);
        }
    }

    private static void box(List<Cell> cells, Part part, double x, int y, double z, int w, int h, int d) {
        for (int j = h - 1; j >= 0; j--) {
            for (int i = 0; i < w; i++) {
                for (int k = 0; k < d; k++) {
                    cells.add(new Cell(part, x + i, y + j, z + k));
                }
            }
        }
    }

    /** What is left over is a hump: on the back of the trunk, from between the shoulders down and out, a layer at a time. */
    private GolemPlan padded(int blocks) {
        List<Cell> all = new ArrayList<>(cells);
        double rear = cells.stream().filter(cell -> cell.part == Part.TRUNK).mapToDouble(Cell::z).min().orElse(0.0D);
        List<Cell> back = cells.stream().filter(cell -> cell.part == Part.TRUNK && cell.z <= rear + 1.0E-6D)
                .sorted(Comparator.comparingInt((Cell cell) -> -cell.y).thenComparingDouble(cell -> Math.abs(cell.x + 0.5D))).toList();
        for (int layer = 1; all.size() < blocks; layer++) {
            for (Cell cell : back) {
                if (all.size() >= blocks) {
                    break;
                }
                all.add(new Cell(Part.TRUNK, cell.x, cell.y, cell.z - layer));
            }
        }
        return measured(all);
    }

    private static GolemPlan measured(List<Cell> cells) {
        double left = cells.stream().mapToDouble(Cell::x).min().orElse(0.0D);
        double right = cells.stream().mapToDouble(Cell::x).max().orElse(0.0D) + 1.0D;
        double back = cells.stream().mapToDouble(Cell::z).min().orElse(0.0D);
        double front = cells.stream().mapToDouble(Cell::z).max().orElse(0.0D) + 1.0D;
        int top = cells.stream().mapToInt(Cell::y).max().orElse(0) + 1;
        return new GolemPlan(List.copyOf(cells), (int) Math.round(right - left), top, (int) Math.round(front - back));
    }
}

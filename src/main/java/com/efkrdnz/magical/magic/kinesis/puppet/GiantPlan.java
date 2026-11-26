package com.efkrdnz.magical.magic.kinesis.puppet;

import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Cell;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The Great Puppet's figure: a {@link GolemPlan} of the same six parts, but hollow, with thick limbs, and as tall as
 * the ground taken up allows, to 30. Pure; {@code GiantPlanTest} pins it.
 */
public final class GiantPlan {
    /** Fewer blocks than this and nothing rises; more than this is not taken. */
    public static final int LEAST = 120;
    public static final int MOST = 2800;
    public static final int TALLEST = 30;
    private static final int SHORTEST = 8;

    private GiantPlan() {}

    /** The tallest figure that many blocks make, or null under {@link #LEAST}. */
    public static GolemPlan of(int blocks) {
        if (blocks < LEAST) {
            return null;
        }
        int have = Math.min(blocks, MOST);
        for (int tall = TALLEST; tall >= SHORTEST; tall--) {
            List<Cell> cells = figure(tall);
            if (cells.size() <= have) {
                return measured(cells);
            }
        }
        return measured(figure(SHORTEST));
    }

    /** How many blocks a figure so tall takes. */
    public static int blocks(int tall) {
        return figure(tall).size();
    }

    private static List<Cell> figure(int tall) {
        int head = Math.max(2, (int) Math.round(0.2D * tall));
        int legs = Math.max(2, (int) Math.round(0.36D * tall));
        int trunk = Math.max(2, tall - head - legs);
        int limb = Math.max(2, (int) Math.round(0.17D * tall));
        int wide = Math.max(2 * limb, (int) Math.round(0.46D * tall));
        int deep = Math.max(limb, (int) Math.round(0.26D * tall));
        int arms = Math.clamp(Math.round(0.45F * tall), 1, legs + trunk);
        List<Cell> cells = new ArrayList<>();
        shell(cells, Part.HEAD, -head * 0.5D, legs + trunk, -head * 0.5D, head, head, head);
        shell(cells, Part.TRUNK, -wide * 0.5D, legs, -deep * 0.5D, wide, trunk, deep);
        int low = legs + trunk - arms;
        shell(cells, Part.LEFT_ARM, -wide * 0.5D - limb, low, -limb * 0.5D, limb, arms, limb);
        shell(cells, Part.RIGHT_ARM, wide * 0.5D, low, -limb * 0.5D, limb, arms, limb);
        // A gap between the legs, as wide as one is, when the trunk has room for it.
        double gap = Math.max(0.0D, Math.min(limb, wide - 2.0D * limb)) * 0.5D;
        shell(cells, Part.LEFT_LEG, -limb - gap, 0, -limb * 0.5D, limb, legs, limb);
        shell(cells, Part.RIGHT_LEG, gap, 0, -limb * 0.5D, limb, legs, limb);
        return cells;
    }

    /** Only the skin of a box: what can be seen of it. */
    private static void shell(List<Cell> cells, Part part, double x, int y, double z, int w, int h, int d) {
        for (int j = h - 1; j >= 0; j--) {
            for (int i = 0; i < w; i++) {
                for (int k = 0; k < d; k++) {
                    boolean skin = i == 0 || i == w - 1 || j == 0 || j == h - 1 || k == 0 || k == d - 1;
                    if (skin) {
                        cells.add(new Cell(part, x + i, y + j, z + k));
                    }
                }
            }
        }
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

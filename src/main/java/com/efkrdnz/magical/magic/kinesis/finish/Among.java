package com.efkrdnz.magical.magic.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Build;
import java.util.List;
import net.minecraft.world.phys.AABB;

/**
 * What one of several bodies has to know of the others, which are told from the left.
 *
 * @param at    which of them it is
 * @param below how high a stack of those before it is
 * @param stack and of all of them
 * @param bulk  the volume of all of them
 * @param wide  the longest of them
 * @param swept radians from the last of them round to this one
 * @param sweep and round to the first
 */
public record Among(int at, int count, double below, double stack, double bulk, double wide, double swept, double sweep) {
    /** One by itself. */
    public static final Among ALONE = new Among(0, 1, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);

    /** {@code bodies} are set on their stages and {@code spots} are where those are. */
    public static Among of(int at, List<Anatomy> bodies, List<FinishPlace.Spot> spots) {
        double below = 0.0D;
        double stack = 0.0D;
        double bulk = 0.0D;
        double wide = 0.0D;
        for (int i = 0; i < bodies.size(); i++) {
            below += i < at ? thick(bodies.get(i)) : 0.0D;
            stack += thick(bodies.get(i));
            bulk += volume(bodies.get(i).core());
            wide = Math.max(wide, Math.max(bodies.get(i).core().getYsize(), bodies.get(i).core().getXsize()));
        }
        double last = spots.get(bodies.size() - 1).angle();
        return new Among(at, bodies.size(), below, stack, bulk, wide, Math.toRadians(last - spots.get(at).angle()), Math.toRadians(last - spots.getFirst().angle()));
    }

    public boolean isGroup() {
        return count > 1;
    }

    public boolean isLast() {
        return at == count - 1;
    }

    /** How high a body is that lies down. */
    static double thick(Anatomy body) {
        return body.build() == Build.TALL ? body.core().getXsize() * 1.2D : body.core().getYsize();
    }

    static double volume(AABB box) {
        return box.getXsize() * box.getYsize() * box.getZsize();
    }
}

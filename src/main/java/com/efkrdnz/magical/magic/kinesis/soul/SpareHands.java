package com.efkrdnz.magical.magic.kinesis.soul;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * The souls a wielder has taken, each another hand until a tick, soonest gone first. Nothing in it
 * changes: every verb answers with the hands as they are after it. Pure; {@code SpareHandsTest} pins it.
 */
public record SpareHands(List<Long> until) {
    public static final int MOST = 8;
    public static final int TICKS = 1200;
    public static final SpareHands NONE = new SpareHands(List.of());

    public SpareHands {
        until = List.copyOf(until);
    }

    public int count() {
        return until.size();
    }

    /** One more; where there are too many, the one that would have gone first. */
    public SpareHands take(long now) {
        List<Long> all = new ArrayList<>(until);
        all.add(now + TICKS);
        all.sort(Comparator.naturalOrder());
        return new SpareHands(all.subList(Math.max(0, all.size() - MOST), all.size()));
    }

    /** One fewer: the one that has the least time left. */
    public SpareHands spend() {
        return until.isEmpty() ? this : new SpareHands(until.subList(1, until.size()));
    }

    public SpareHands live(long now) {
        return new SpareHands(until.stream().filter(tick -> tick > now).toList());
    }

    /**
     * Where the {@code i}th of {@code n} stands, off the chest of its wielder: x to their right, y up, z ahead.
     * They are an arc over the shoulders, and it fills from the middle out.
     */
    public static Vec3 place(int i, int n) {
        double t = n <= 1 ? 0.5D : i / (double) (n - 1);
        double spread = Math.min(1.0D, 0.35D + 0.1D * n) * 115.0D;
        double angle = Math.toRadians((t - 0.5D) * 2.0D * spread);
        double radius = 1.35D + 0.05D * n;
        return new Vec3(Math.sin(angle) * radius, Math.cos(angle) * radius * 0.85D, -0.45D);
    }
}

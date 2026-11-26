package com.efkrdnz.magical.magic.apex;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every column of a disc in ring order: nearest the centre first, then by angle, so a front driven
 * outward visits a ring whole before the next. Pure and cached per radius - about 31k columns at
 * radius 100, two shorts each.
 */
public final class DiscRings {
    public static final int MAX_RADIUS = 200;
    private static final Map<Integer, DiscRings> CACHE = new ConcurrentHashMap<>();

    private final int radius;
    private final short[] dx;
    private final short[] dz;
    /** The first index of each ring by floored distance; one past the end at radius + 1. */
    private final int[] ringStart;

    private DiscRings(int radius) {
        this.radius = radius;
        int side = radius * 2 + 1;
        long[] keyed = new long[side * side];
        int n = 0;
        int r2 = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int d2 = x * x + z * z;
                if (d2 > r2) {
                    continue;
                }
                // squared distance, then angle in 1/65536 turns, then the pair: a total order
                long angle = (long) Math.floor((Math.atan2(z, x) / (2.0D * Math.PI) + 0.5D) * 65535.0D);
                keyed[n++] = ((long) d2 * (1L << 40)) + angle * (1L << 18) + (long) (x + radius) * 512L + (z + radius);
            }
        }
        long[] sorted = Arrays.copyOf(keyed, n);
        Arrays.sort(sorted);
        dx = new short[n];
        dz = new short[n];
        ringStart = new int[radius + 2];
        int ring = 0;
        for (int i = 0; i < n; i++) {
            long key = sorted[i];
            int x = (int) ((key / 512L) % 512L) - radius;
            int z = (int) (key % 512L) - radius;
            dx[i] = (short) x;
            dz[i] = (short) z;
            int k = (int) Math.floor(Math.sqrt((double) x * x + (double) z * z));
            while (ring < k) {
                ringStart[++ring] = i;
            }
        }
        while (ring <= radius) {
            ringStart[++ring] = n;
        }
    }

    public static DiscRings of(int radius) {
        int r = Math.max(0, Math.min(MAX_RADIUS, radius));
        return CACHE.computeIfAbsent(r, DiscRings::new);
    }

    public int radius() { return radius; }
    public int size() { return dx.length; }
    public int dx(int i) { return dx[i]; }
    public int dz(int i) { return dz[i]; }

    /** The first index at or past distance r from the centre. */
    public int indexAt(double r) {
        if (r <= 0.0D) {
            return 0;
        }
        int k = (int) Math.ceil(r);
        if (k > radius) {
            return size();
        }
        int i = ringStart[k - 1];
        int end = ringStart[k];
        double r2 = r * r;
        while (i < end && (double) dx[i] * dx[i] + (double) dz[i] * dz[i] < r2) {
            i++;
        }
        return i;
    }
}

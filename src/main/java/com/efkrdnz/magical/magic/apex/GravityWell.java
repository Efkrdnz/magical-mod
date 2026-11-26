package com.efkrdnz.magical.magic.apex;

/**
 * Event Horizon's pull, as arithmetic: gravity turned to point at one place.
 *
 * <p>One function, read on both machines. The server moves what it owns - mobs, items,
 * arrows, the torn-out masses - and each client moves its own player with it, because a velocity
 * written onto a server-side player goes nowhere (the reason is written out on
 * {@code client/SpaceLawClient}). The server's half of a player is the gravity attribute: inside the
 * field it is cut by {@link #gravityCut}, the attribute is synced, so the client's own physics stops
 * falling toward the floor and this pull supplies the fall toward the core instead.
 *
 * <p>The cut is also what keeps a held player on a dedicated server: vanilla's flight kick
 * ({@code ServerGamePacketListenerImpl.getMaximumFlyingTicks}) divides its 80-tick allowance by the
 * gravity attribute and never kicks below 1e-5, so a body hanging at the core with its gravity
 * cut to nothing is never "floating too long" while it hangs. The count under that limit keeps
 * climbing all the same, and would kick them the tick gravity came back, so {@code ApexGravity}
 * zeroes it too (found by the dedicated-server spike, where it did).
 *
 * <p>The field has a radius R: gravity is entirely the core's inside half of it and entirely the
 * world's past it, and the core that pins grows as {@code 4 sqrt(R/100)}. A tempo scales the pull and,
 * as its square root, the speed it builds to. The forms without R are a bare well's, R 40 at tempo 1.
 *
 * <p>Offsets are from the body to the core, in blocks, with Minecraft's axes; velocities are blocks
 * a tick. No Minecraft in here, so every number is pinned by {@code GravityWellTest}.
 */
public final class GravityWell {
    /** A bare well's reach: past this, gravity is entirely the world's. */
    public static final double FADE_RADIUS = 40.0D;
    /** Inside this share of the reach, gravity is entirely the core's; between, it blends linearly. */
    public static final double FULL_SHARE = 0.5D;
    /** A bare well's full radius, half its reach. */
    public static final double FULL_RADIUS = FADE_RADIUS * FULL_SHARE;
    /** A body this near the core has landed on it and is pinned; the least any core pins at. */
    public static final double CORE_RADIUS = 3.0D;
    /** The pinning core per square root of a hundredth of the reach: 4 at R 100. */
    public static final double CORE_PER_ROOT = 4.0D;
    /** The pull at full strength: one vanilla gravity a tick, so down toward the core feels like down. */
    public static final double PULL = 0.08D;
    /** The well stops adding speed toward the core past this; a body already faster is left alone. */
    public static final double MAX_SPEED = 1.6D;
    /** The attribute cut moves in quarters, so a body crossing the blend is re-synced at most four times. */
    public static final int CUT_STEPS = 4;
    /** Pinned: the share of a body's velocity it keeps each tick. */
    public static final double PIN_KEEP = 0.5D;
    /** Pinned: how hard it is drawn back to the core, per block off it. */
    public static final double PIN_DRAW = 0.15D;

    /** Event Horizon's timeline: Lensing until the Fall, the Fall until the Settle, then the Settle. */
    public static final int FALL_START = 70;
    public static final int SETTLE_START = 230;
    public static final int SETTLE_TICKS = 20;

    private GravityWell() {}

    /** How much of a body's gravity is a bare well's at this distance: 1 inside 20, 0 past 40. */
    public static double blend(double distance) {
        return blend(distance, FADE_RADIUS);
    }

    /** How much of a body's gravity is the core's at this distance, for a field of reach {@code radius}. */
    public static double blend(double distance, double radius) {
        double full = radius * FULL_SHARE;
        if (distance <= full) {
            return 1.0D;
        }
        if (distance >= radius) {
            return 0.0D;
        }
        return (radius - distance) / (radius - full);
    }

    /** The core that pins, for a field of reach {@code radius}: {@code 4 sqrt(R/100)}, never under 3. */
    public static double coreRadius(double radius) {
        return Math.max(CORE_RADIUS, CORE_PER_ROOT * Math.sqrt(Math.max(0.0D, radius) / 100.0D));
    }

    /** The well's strength at this tick of Event Horizon's own timeline. */
    public static double strength(int tick) {
        return strength(tick, SETTLE_START);
    }

    /**
     * The well's strength at a tick, for a Fall that lasts until {@code settleStart}: nothing in the
     * Lensing, all of it in the Fall, then a straight ramp to nothing over the Settle, so gravity
     * comes back over a second and nobody drops like a stone.
     */
    public static double strength(int tick, int settleStart) {
        if (tick < FALL_START) {
            return 0.0D;
        }
        if (tick < settleStart) {
            return 1.0D;
        }
        int into = tick - settleStart;
        return into >= SETTLE_TICKS ? 0.0D : 1.0D - (double) into / SETTLE_TICKS;
    }

    public static double gravityCut(double distance, double strength) {
        return gravityCut(distance, strength, FADE_RADIUS);
    }

    /**
     * The share of a body's own gravity the well takes away, in quarters: the server writes
     * {@code -cut} as an {@code ADD_MULTIPLIED_TOTAL} modifier on the gravity attribute.
     */
    public static double gravityCut(double distance, double strength, double radius) {
        double share = Math.max(0.0D, Math.min(1.0D, blend(distance, radius) * strength));
        return Math.round(share * CUT_STEPS) / (double) CUT_STEPS;
    }

    public static double[] acceleration(double dx, double dy, double dz, double vx, double vy, double vz, double strength) {
        return acceleration(dx, dy, dz, vx, vy, vz, strength, FADE_RADIUS, 1.0D);
    }

    /**
     * What the well adds to a body's velocity this tick: {@link #PULL} times the tempo toward the core,
     * blended by distance and scaled by strength, and never past {@link #MAX_SPEED} times the tempo's
     * square root along the line to the core. A body moving outward is pulled in full; one already
     * falling in fast is left to fall.
     */
    public static double[] acceleration(double dx, double dy, double dz, double vx, double vy, double vz, double strength,
            double radius, double tempo) {
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < 1.0E-4D || strength <= 0.0D) {
            return new double[] {0.0D, 0.0D, 0.0D};
        }
        double ux = dx / distance;
        double uy = dy / distance;
        double uz = dz / distance;
        double inward = vx * ux + vy * uy + vz * uz;
        double room = Math.max(0.0D, MAX_SPEED * Math.sqrt(tempo) - inward);
        double pull = Math.min(PULL * tempo * blend(distance, radius) * strength, room);
        return new double[] {ux * pull, uy * pull, uz * pull};
    }

    /** True once a body is near enough a bare well's core to be held on it. */
    public static boolean pinned(double distance) {
        return pinned(distance, CORE_RADIUS);
    }

    public static boolean pinned(double distance, double coreRadius) {
        return distance <= coreRadius;
    }

    /**
     * The velocity a pinned body is given in place of its own: most of it bled away and the rest
     * drawn back to the core's centre, so it settles there instead of orbiting through it.
     */
    public static double[] pin(double dx, double dy, double dz, double vx, double vy, double vz) {
        return new double[] {
            vx * PIN_KEEP + dx * PIN_DRAW,
            vy * PIN_KEEP + dy * PIN_DRAW,
            vz * PIN_KEEP + dz * PIN_DRAW
        };
    }
}

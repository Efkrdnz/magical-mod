package com.efkrdnz.magical.client.renderer.confluence;

import org.joml.Vector3f;

/**
 * The Confluence's motion, pure and a function of time alone, so every client sees the same thing
 * with nothing on the wire. {@link #LANES} lanes each deliver one pair of orbs per
 * {@link #PERIOD}: the pair falls in on a tightening spiral in a tilted plane, circling each other
 * closer and faster as it comes (a binary's chirp) until at {@link #MERGE_AT} of the way the two
 * become one orb of their joint volume; that orb sinks into the heart, which swells, and sheds the
 * gain at once as a shell running outward and two jets along the axis of the orbit that brought it -
 * so the heart takes in matter for ever and stays the same size. Each lane draws a fresh plane and
 * starting angle every cycle from a hash, so the pattern never repeats in a way the eye can follow.
 */
public final class ConfluenceMotion {
    public static final int LANES = 5;
    public static final float PERIOD = 96.0F;
    /** Fraction of the fall at which a pair becomes one orb. */
    public static final float MERGE_AT = 0.62F;
    public static final float CORE_RADIUS = 0.42F;
    public static final float START_RADIUS = 2.3F;
    /** Where the fall ends, inside the heart, so a merged orb sinks into it rather than touching it. */
    public static final float END_RADIUS = CORE_RADIUS * 0.5F;
    public static final float ORB_RADIUS = 0.13F;
    /** A merged orb holds both volumes: its radius is the cube root of two times one orb's. */
    public static final float MERGED_RADIUS = ORB_RADIUS * (float) Math.cbrt(2.0);
    public static final float BINARY_SEPARATION = 0.36F;
    public static final float TURNS = 1.6F;
    public static final float BINARY_TURNS = 4.0F;
    /** Ticks an emission shell takes to run out, and how far it runs. */
    public static final float SHELL_TICKS = 30.0F;
    public static final float SHELL_REACH = 2.1F;
    public static final float JET_TICKS = 14.0F;
    public static final float JET_LENGTH = 2.4F;
    /** How much the heart swells as an orb lands, and how fast it gives it back. */
    public static final float SWELL = 0.14F;
    public static final float SWELL_TICKS = 5.0F;
    public static final float MERGE_FLASH_TICKS = 4.0F;
    /** How far the drawing reaches at Size 1: the start of a fall, with a pair's width and glow. */
    public static final float REACH = START_RADIUS + BINARY_SEPARATION * 0.5F + ORB_RADIUS * 2.4F;

    private ConfluenceMotion() {}

    /** Where one lane stands at a moment: its cycle, how far through it, and the plane it falls in. */
    public record Lane(int lane, int cycle, float progress, Vector3f axis, Vector3f e1, Vector3f e2, float startAngle, float spinAngle) {
        public boolean merged() {
            return progress >= MERGE_AT;
        }

        public float orbRadius() {
            return merged() ? MERGED_RADIUS : ORB_RADIUS;
        }

        /** Ticks since this cycle began. */
        public float age() {
            return progress * PERIOD;
        }
    }

    /** One emission the heart is giving off: ticks since it began, and the axis its jets run along. */
    public record Emission(float age, Vector3f axis) {}

    /** The ticks lane {@code lane} is behind lane 0: an even share of the period, nudged. */
    public static float offset(int lane) {
        return lane * PERIOD / LANES + hash(lane * 977 + 13) * 5.0F;
    }

    public static Lane lane(int lane, float time) {
        float shifted = time - offset(lane);
        int cycle = (int) Math.floor(shifted / PERIOD);
        float progress = shifted / PERIOD - cycle;
        return laneAt(lane, cycle, progress);
    }

    /** Lane {@code lane} in cycle {@code cycle} at {@code progress}, with that cycle's plane. */
    public static Lane laneAt(int lane, int cycle, float progress) {
        int seed = lane * 7919 + cycle * 104729;
        float tilt = (hash(seed + 1) - 0.5F) * 2.2F;
        float azimuth = hash(seed + 2) * (float) Math.PI * 2.0F;
        Vector3f axis = new Vector3f(
                (float) (Math.sin(tilt) * Math.cos(azimuth)),
                (float) Math.cos(tilt),
                (float) (Math.sin(tilt) * Math.sin(azimuth))).normalize();
        Vector3f helper = Math.abs(axis.y) < 0.95F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f e1 = helper.cross(axis, new Vector3f()).normalize();
        Vector3f e2 = new Vector3f(axis).cross(e1);
        return new Lane(lane, cycle, progress, axis, e1, e2,
                hash(seed + 3) * (float) Math.PI * 2.0F, hash(seed + 4) * (float) Math.PI * 2.0F);
    }

    /** The distance from the heart of a pair (or the orb it became) {@code progress} of the way down. */
    public static float fallRadius(float progress) {
        return END_RADIUS + (START_RADIUS - END_RADIUS) * (float) Math.pow(1.0F - progress, 1.4);
    }

    /** The pair's centre, falling in a spiral that turns faster the deeper it gets. */
    public static Vector3f centre(Lane lane, float progress) {
        float angle = lane.startAngle() + (float) (Math.PI * 2.0 * TURNS * (1.0 - Math.sqrt(1.0F - progress)));
        float r = fallRadius(progress);
        return new Vector3f(lane.e1()).mul((float) Math.cos(angle) * r).add(new Vector3f(lane.e2()).mul((float) Math.sin(angle) * r));
    }

    /** How far apart the two orbs of a pair are: shrinking to nothing at the merge, nothing after. */
    public static float separation(float progress) {
        if (progress >= MERGE_AT) {
            return 0.0F;
        }
        return BINARY_SEPARATION * (float) Math.sqrt(1.0F - progress / MERGE_AT);
    }

    /**
     * Orb {@code which} (0 or 1) of the pair at {@code progress}: either side of the centre,
     * circling it ever faster; after the merge both are the one orb at the centre.
     */
    public static Vector3f orb(Lane lane, float progress, int which) {
        Vector3f c = centre(lane, progress);
        float s = separation(progress);
        if (s <= 0.0F) {
            return c;
        }
        float q = progress / MERGE_AT;
        float spin = lane.spinAngle() + (float) (Math.PI * 2.0 * BINARY_TURNS * (1.0 - Math.pow(1.0F - q, 0.35)));
        if (which == 1) {
            spin += (float) Math.PI;
        }
        float half = s * 0.5F;
        return c.add(new Vector3f(lane.e1()).mul((float) Math.cos(spin) * half))
                .add(new Vector3f(lane.e2()).mul((float) Math.sin(spin) * half));
    }

    /** The flash of a merge, 1 the instant the pair becomes one and falling away after. */
    public static float mergeFlash(Lane lane) {
        float since = (lane.progress() - MERGE_AT) * PERIOD;
        return since < 0.0F ? 0.0F : (float) Math.exp(-since / MERGE_FLASH_TICKS);
    }

    /**
     * The emission lane {@code lane} is giving off at {@code time}: the orb its last cycle brought
     * landed as this cycle began, so the emission's age is this cycle's age and its axis is the
     * last cycle's. Null once the shell has run out.
     */
    public static Emission emission(int lane, float time) {
        Lane now = lane(lane, time);
        float age = now.age();
        if (age >= SHELL_TICKS) {
            return null;
        }
        return new Emission(age, laneAt(lane, now.cycle() - 1, 1.0F).axis());
    }

    /** How much bigger than {@link #CORE_RADIUS} the heart is drawn at {@code time}, as a fraction. */
    public static float swell(float time) {
        float total = 0.0F;
        for (int i = 0; i < LANES; i++) {
            total += SWELL * (float) Math.exp(-lane(i, time).age() / SWELL_TICKS);
        }
        return total;
    }

    /** How far out a shell {@code age} ticks old has run, easing out as it goes. */
    public static float shellRadius(float age) {
        float k = Math.min(1.0F, age / SHELL_TICKS);
        float eased = 1.0F - (1.0F - k) * (1.0F - k);
        return CORE_RADIUS + (SHELL_REACH - CORE_RADIUS) * eased;
    }

    /** A hash of {@code n} to [0, 1). */
    public static float hash(int n) {
        int h = n * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA77;
        h ^= h >>> 13;
        return (h >>> 8) / (float) (1 << 24);
    }
}

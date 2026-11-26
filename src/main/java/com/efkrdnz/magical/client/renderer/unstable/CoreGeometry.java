package com.efkrdnz.magical.client.renderer.unstable;

import org.joml.Vector3f;

/**
 * The shapes an Unstable Core is drawn from, as pure arithmetic in a unit core (the renderer
 * scales it by the entity's {@code Size}): a tesseract turned through the fourth dimension and
 * projected into three, which is what makes the heart read as impossible - its inner cube swells
 * through its outer one and the whole thing turns inside out without ever breaking - an
 * icosahedron for the shells, a Mobius band, and the glitch clock. Time is in ticks, and every
 * function of it is the same on every client, so everyone watching sees the same core.
 */
public final class CoreGeometry {
    /** No projected tesseract corner is ever farther than this from the centre. */
    public static final float TESSERACT_RADIUS = 0.62F;

    /** Corner {@code i} of the tesseract has its x, y, z, w at -1 or +1 by bits 0..3 of {@code i}. */
    public static final int[][] TESSERACT_EDGES = tesseractEdges();
    /** Each square face of the tesseract, its four corners walked round its edges. */
    public static final int[][] TESSERACT_FACES = tesseractFaces();

    public static final Vector3f[] ICOSAHEDRON = icosahedron();
    public static final int[][] ICOSAHEDRON_EDGES = icosahedronEdges();

    /** How far the eye sits from the 3D slice the tesseract is projected onto, along w. */
    private static final float EYE_W = 3.0F;
    /**
     * Scales the projection into the unit core. A corner is two units from the 4D centre, so
     * |xyz| / (EYE_W - w) peaks at 2 / sqrt(EYE_W^2 - 4) where |xyz|^2 + w^2 = 4 is tangent to it.
     */
    private static final float PROJECTION_SCALE = TESSERACT_RADIUS * (float) Math.sqrt(EYE_W * EYE_W - 4.0F) / 2.0F;
    // The three 4D turns, in radians a tick, chosen with no common period so it never repeats.
    private static final float TURN_XW = 0.0213F;
    private static final float TURN_YW = 0.0131F;
    private static final float TURN_ZW = 0.0167F;
    /** An ordinary 3D spin about y on top, so even the parts that are not turning in 4D move. */
    private static final float TURN_XZ = 0.0071F;

    /** Glitches are placed one per window of this many ticks, if at all. */
    private static final int GLITCH_WINDOW = 60;
    private static final float GLITCH_TICKS = 4.0F;
    /** The share of windows that glitch. */
    private static final float GLITCH_CHANCE = 0.72F;

    private CoreGeometry() {}

    /** The sixteen tesseract corners at {@code time}, turned in 4D and projected into the core. */
    public static Vector3f[] tesseract(float time) {
        Vector3f[] corners = new Vector3f[16];
        float cxw = (float) Math.cos(time * TURN_XW);
        float sxw = (float) Math.sin(time * TURN_XW);
        float cyw = (float) Math.cos(time * TURN_YW);
        float syw = (float) Math.sin(time * TURN_YW);
        float czw = (float) Math.cos(time * TURN_ZW);
        float szw = (float) Math.sin(time * TURN_ZW);
        float cxz = (float) Math.cos(time * TURN_XZ);
        float sxz = (float) Math.sin(time * TURN_XZ);
        for (int i = 0; i < 16; i++) {
            float x = sign(i, 0);
            float y = sign(i, 1);
            float z = sign(i, 2);
            float w = sign(i, 3);
            float t = x * cxw - w * sxw;
            w = x * sxw + w * cxw;
            x = t;
            t = y * cyw - w * syw;
            w = y * syw + w * cyw;
            y = t;
            t = z * czw - w * szw;
            w = z * szw + w * czw;
            z = t;
            t = x * cxz - z * sxz;
            z = x * sxz + z * cxz;
            x = t;
            float k = PROJECTION_SCALE / (EYE_W - w);
            corners[i] = new Vector3f(x * k, y * k, z * k);
        }
        return corners;
    }

    /**
     * A point on a Mobius band of centre radius {@code radius} and half-width {@code width},
     * {@code u} round the loop (one turn is 2 pi) and {@code v} across it in [-1, 1]. One turn
     * brings the band back with its two edges exchanged: it has one side and one edge.
     */
    public static Vector3f mobius(float u, float v, float radius, float width) {
        float half = u * 0.5F;
        float r = radius + v * width * (float) Math.cos(half);
        return new Vector3f(r * (float) Math.cos(u), v * width * (float) Math.sin(half), r * (float) Math.sin(u));
    }

    /**
     * How hard the core is glitching at {@code time}: 0 almost always, rising to 1 and back over
     * {@code GLITCH_TICKS} once in most windows of {@code GLITCH_WINDOW} ticks, at a moment hashed
     * from the window so it is never on a beat.
     */
    public static float glitch(float time) {
        int window = (int) Math.floor(time / GLITCH_WINDOW);
        if (hash(window * 2 + 1) >= GLITCH_CHANCE) {
            return 0.0F;
        }
        float start = 6.0F + hash(window * 2) * (GLITCH_WINDOW - GLITCH_TICKS - 12.0F);
        float local = time - window * (float) GLITCH_WINDOW - start;
        if (local <= 0.0F || local >= GLITCH_TICKS) {
            return 0.0F;
        }
        return (float) Math.sin(Math.PI * local / GLITCH_TICKS);
    }

    /** A number in [0, 1) that depends only on {@code n}. */
    static float hash(int n) {
        int h = n * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA77;
        h ^= h >>> 13;
        h *= 0xC2B2AE3D;
        h ^= h >>> 16;
        return (h >>> 8) / (float) (1 << 24);
    }

    private static float sign(int corner, int axis) {
        return (corner >> axis & 1) == 0 ? -1.0F : 1.0F;
    }

    private static int[][] tesseractEdges() {
        int[][] edges = new int[32][];
        int n = 0;
        for (int i = 0; i < 16; i++) {
            for (int axis = 0; axis < 4; axis++) {
                int j = i | 1 << axis;
                if (j != i) {
                    edges[n++] = new int[] {i, j};
                }
            }
        }
        return edges;
    }

    private static int[][] tesseractFaces() {
        int[][] faces = new int[24][];
        int n = 0;
        for (int a = 0; a < 4; a++) {
            for (int b = a + 1; b < 4; b++) {
                // The other two axes are held at each of their four corners.
                for (int rest = 0; rest < 16; rest++) {
                    if ((rest & (1 << a | 1 << b)) != 0) {
                        continue;
                    }
                    faces[n++] = new int[] {rest, rest | 1 << a, rest | 1 << a | 1 << b, rest | 1 << b};
                }
            }
        }
        return faces;
    }

    private static Vector3f[] icosahedron() {
        float phi = (float) ((1.0 + Math.sqrt(5.0)) / 2.0);
        float[][] raw = {
                {-1, phi, 0}, {1, phi, 0}, {-1, -phi, 0}, {1, -phi, 0},
                {0, -1, phi}, {0, 1, phi}, {0, -1, -phi}, {0, 1, -phi},
                {phi, 0, -1}, {phi, 0, 1}, {-phi, 0, -1}, {-phi, 0, 1}
        };
        Vector3f[] corners = new Vector3f[raw.length];
        for (int i = 0; i < raw.length; i++) {
            corners[i] = new Vector3f(raw[i][0], raw[i][1], raw[i][2]).normalize();
        }
        return corners;
    }

    /** Every pair of icosahedron corners at the shortest distance there is between two of them. */
    private static int[][] icosahedronEdges() {
        Vector3f[] corners = icosahedron();
        float shortest = Float.MAX_VALUE;
        for (int i = 0; i < corners.length; i++) {
            for (int j = i + 1; j < corners.length; j++) {
                shortest = Math.min(shortest, corners[i].distance(corners[j]));
            }
        }
        int[][] edges = new int[30][];
        int n = 0;
        for (int i = 0; i < corners.length; i++) {
            for (int j = i + 1; j < corners.length; j++) {
                if (corners[i].distance(corners[j]) < shortest * 1.01F) {
                    edges[n++] = new int[] {i, j};
                }
            }
        }
        return edges;
    }
}

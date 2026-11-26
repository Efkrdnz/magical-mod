package com.efkrdnz.magical.client.renderer.rift;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Vector3f;

/**
 * The Rift Shard's pure geometry, no Minecraft in it: a crystal (a hexagonal bipyramid, long
 * above and short below, its ring a little uneven so it reads as grown rather than cut), which
 * edges of it are the silhouette from a given eye, and which way is "out" from that silhouette in
 * the plane the eye sees. The corona (RiftShardRenderer) is fins grown out of exactly those edges,
 * so it is recomputed every frame and a different loop of edges carries it from every side.
 */
public final class ShardGeometry {
    /** Ring corners round the waist. */
    public static final int RING = 6;
    public static final float TOP = 1.25F;
    public static final float BOTTOM = 0.75F;
    public static final float WAIST = 0.12F;
    /** The waist radius of each ring corner: uneven, but every corner still on the convex hull. */
    private static final float[] RING_RADII = {0.44F, 0.37F, 0.42F, 0.46F, 0.36F, 0.41F};

    /** How far the corona's fins reach out of the shard's outline, and out of a splinter's. */
    public static final float FIN = 0.85F;
    public static final float SPLINTER_FIN = 0.3F;
    /** The splinters orbiting the shard: how many, how big against it, how far out, how far they rise and fall. */
    public static final int SPLINTERS = 3;
    public static final float SPLINTER_SCALE = 0.22F;
    public static final float SPLINTER_ORBIT = 1.25F;
    public static final float SPLINTER_RISE = 0.35F;
    /** How far the whole shard bobs up and down. */
    public static final float BOB = 0.08F;
    /** The farthest anything is drawn from the centre at Size 1: the tip of the fin off the top apex. */
    public static final float REACH = TOP + FIN + BOB;

    /** Corner 0 the top apex, 1 the bottom apex, 2.. the ring. */
    public static final Vector3f[] VERTICES = vertices();
    /** Triangles as corner indices, wound counter-clockwise seen from outside. */
    public static final int[][] FACES = faces();
    /** Each edge as {a, b, face on one side, face on the other}. */
    public static final int[][] EDGES = edges();

    private ShardGeometry() {}

    private static Vector3f[] vertices() {
        Vector3f[] v = new Vector3f[2 + RING];
        v[0] = new Vector3f(0.0F, TOP, 0.0F);
        v[1] = new Vector3f(0.0F, -BOTTOM, 0.0F);
        for (int i = 0; i < RING; i++) {
            double angle = Math.PI * 2.0 * i / RING;
            float r = RING_RADII[i];
            v[2 + i] = new Vector3f((float) Math.cos(angle) * r, WAIST, (float) Math.sin(angle) * r);
        }
        return v;
    }

    private static int[][] faces() {
        int[][] faces = new int[RING * 2][];
        Vector3f centre = new Vector3f(0.0F, WAIST, 0.0F);
        for (int i = 0; i < RING; i++) {
            int a = 2 + i;
            int b = 2 + (i + 1) % RING;
            faces[i] = outward(new int[] {0, a, b}, centre);
            faces[RING + i] = outward(new int[] {1, b, a}, centre);
        }
        return faces;
    }

    /** {@code face}, reversed if needed so its normal points away from {@code centre}. */
    private static int[] outward(int[] face, Vector3f centre) {
        Vector3f n = normal(VERTICES, face);
        Vector3f middle = centroid(VERTICES, face).sub(centre);
        return n.dot(middle) >= 0.0F ? face : new int[] {face[0], face[2], face[1]};
    }

    private static int[][] edges() {
        Map<Long, int[]> found = new HashMap<>();
        List<int[]> order = new ArrayList<>();
        for (int f = 0; f < FACES.length; f++) {
            int[] face = FACES[f];
            for (int i = 0; i < 3; i++) {
                int a = Math.min(face[i], face[(i + 1) % 3]);
                int b = Math.max(face[i], face[(i + 1) % 3]);
                long key = (long) a << 32 | b;
                int[] edge = found.get(key);
                if (edge == null) {
                    edge = new int[] {a, b, f, -1};
                    found.put(key, edge);
                    order.add(edge);
                } else {
                    edge[3] = f;
                }
            }
        }
        return order.toArray(new int[0][]);
    }

    /** The outward normal of {@code face} (not normalised) over the corners {@code v}. */
    public static Vector3f normal(Vector3f[] v, int[] face) {
        Vector3f ab = new Vector3f(v[face[1]]).sub(v[face[0]]);
        Vector3f ac = new Vector3f(v[face[2]]).sub(v[face[0]]);
        return ab.cross(ac);
    }

    public static Vector3f centroid(Vector3f[] v, int[] face) {
        return new Vector3f(v[face[0]]).add(v[face[1]]).add(v[face[2]]).div(3.0F);
    }

    /** Which faces of the crystal with corners {@code v} turn toward {@code eye}. */
    public static boolean[] frontFacing(Vector3f[] v, Vector3f eye) {
        boolean[] front = new boolean[FACES.length];
        for (int f = 0; f < FACES.length; f++) {
            Vector3f toEye = new Vector3f(eye).sub(centroid(v, FACES[f]));
            front[f] = normal(v, FACES[f]).dot(toEye) > 0.0F;
        }
        return front;
    }

    /**
     * The silhouette of the crystal with corners {@code v} seen from {@code eye}: every edge with a
     * face turned toward the eye on one side and away on the other, as {a, b}. The crystal is
     * convex, so from any eye outside it these close into one loop.
     */
    public static List<int[]> silhouette(Vector3f[] v, Vector3f eye) {
        boolean[] front = frontFacing(v, eye);
        List<int[]> loop = new ArrayList<>();
        for (int[] edge : EDGES) {
            if (front[edge[2]] != front[edge[3]]) {
                loop.add(new int[] {edge[0], edge[1]});
            }
        }
        return loop;
    }

    /**
     * Which way is out from {@code centre} at {@code point}, flattened into the plane the eye
     * looks at {@code centre} square-on to: a fin grown along it reads as growing out of the
     * outline from wherever it is seen. A point straight in line with the eye has no out; that
     * gives a zero vector.
     */
    public static Vector3f outward(Vector3f point, Vector3f centre, Vector3f eye) {
        Vector3f view = new Vector3f(eye).sub(centre);
        if (view.lengthSquared() < 1.0E-10F) {
            return new Vector3f();
        }
        view.normalize();
        Vector3f out = new Vector3f(point).sub(centre);
        out.sub(new Vector3f(view).mul(out.dot(view)));
        return out.lengthSquared() < 1.0E-10F ? new Vector3f() : out.normalize();
    }

    /**
     * The angle of {@code point} round {@code centre} as the eye sees it, in radians, so a
     * pattern can run round the corona continuously whichever edges make it.
     */
    public static float screenAngle(Vector3f point, Vector3f centre, Vector3f eye) {
        Vector3f view = new Vector3f(eye).sub(centre).normalize();
        Vector3f helper = Math.abs(view.y) < 0.99F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f right = helper.cross(view, new Vector3f()).normalize();
        Vector3f up = new Vector3f(view).cross(right);
        Vector3f p = new Vector3f(point).sub(centre);
        return (float) Math.atan2(p.dot(up), p.dot(right));
    }
}

package com.efkrdnz.magical.client.renderer.rift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class ShardGeometryTest {
    private static final Vector3f CENTRE = new Vector3f(0.0F, ShardGeometry.WAIST, 0.0F);

    @Test
    void theCrystalIsABipyramidWhoseEveryEdgeJoinsTwoFaces() {
        assertEquals(2 + ShardGeometry.RING, ShardGeometry.VERTICES.length);
        assertEquals(2 * ShardGeometry.RING, ShardGeometry.FACES.length);
        assertEquals(3 * ShardGeometry.RING, ShardGeometry.EDGES.length);
        for (int[] edge : ShardGeometry.EDGES) {
            assertNotEquals(-1, edge[3], "an edge with one face is a hole");
            assertNotEquals(edge[2], edge[3]);
        }
    }

    @Test
    void everyFaceIsWoundOutwardAndTheCrystalIsConvex() {
        Vector3f[] v = ShardGeometry.VERTICES;
        for (int[] face : ShardGeometry.FACES) {
            Vector3f n = ShardGeometry.normal(v, face);
            for (int i = 0; i < v.length; i++) {
                if (i == face[0] || i == face[1] || i == face[2]) {
                    continue;
                }
                assertTrue(new Vector3f(v[i]).sub(v[face[0]]).dot(n) < -1.0E-5F,
                        "corner " + i + " is not behind its face, so the crystal is not convex or the face is wound inward");
            }
        }
    }

    @Test
    void fromEverySideTheSilhouetteIsOneClosedLoop() {
        for (int i = 0; i < 400; i++) {
            double theta = Math.acos(1.0 - 2.0 * (i + 0.5) / 400.0);
            double phi = i * Math.PI * (3.0 - Math.sqrt(5.0));
            Vector3f eye = new Vector3f((float) (Math.sin(theta) * Math.cos(phi)), (float) Math.cos(theta), (float) (Math.sin(theta) * Math.sin(phi)))
                    .mul(6.0F).add(CENTRE);
            List<int[]> loop = ShardGeometry.silhouette(ShardGeometry.VERTICES, eye);
            assertFalse(loop.size() < 3, "a silhouette needs at least three edges");
            int[] degree = new int[ShardGeometry.VERTICES.length];
            for (int[] edge : loop) {
                degree[edge[0]]++;
                degree[edge[1]]++;
            }
            for (int d : degree) {
                assertTrue(d == 0 || d == 2, "every corner on a closed loop meets exactly two of its edges");
            }
            assertEquals(loop.size(), connected(loop), "the silhouette came apart into more than one loop");
        }
    }

    private static int connected(List<int[]> loop) {
        Set<int[]> seen = new HashSet<>();
        Deque<int[]> todo = new ArrayDeque<>();
        todo.add(loop.get(0));
        while (!todo.isEmpty()) {
            int[] edge = todo.poll();
            if (!seen.add(edge)) {
                continue;
            }
            for (int[] other : loop) {
                boolean touches = other[0] == edge[0] || other[0] == edge[1] || other[1] == edge[0] || other[1] == edge[1];
                if (touches && !seen.contains(other)) {
                    todo.add(other);
                }
            }
        }
        return seen.size();
    }

    @Test
    void outwardLiesSquareToTheViewAndAwayFromTheCentre() {
        Vector3f eye = new Vector3f(3.0F, 2.0F, -4.0F);
        Vector3f view = new Vector3f(eye).sub(CENTRE).normalize();
        for (Vector3f corner : ShardGeometry.VERTICES) {
            Vector3f out = ShardGeometry.outward(corner, CENTRE, eye);
            assertEquals(1.0F, out.length(), 1.0E-4F);
            assertEquals(0.0F, out.dot(view), 1.0E-4F);
            assertTrue(out.dot(new Vector3f(corner).sub(CENTRE)) > 0.0F);
        }
        Vector3f inLine = ShardGeometry.outward(new Vector3f(0.0F, 5.0F, 0.0F), CENTRE, new Vector3f(0.0F, 9.0F, 0.0F));
        assertEquals(0.0F, inLine.length(), 1.0E-6F);
    }

    @Test
    void theScreenAngleTurnsWithThePointRoundTheView() {
        Vector3f eye = new Vector3f(0.0F, ShardGeometry.WAIST, 5.0F);
        float right = ShardGeometry.screenAngle(new Vector3f(1.0F, ShardGeometry.WAIST, 0.0F), CENTRE, eye);
        float up = ShardGeometry.screenAngle(new Vector3f(0.0F, ShardGeometry.WAIST + 1.0F, 0.0F), CENTRE, eye);
        float d = Math.abs(up - right);
        assertEquals(Math.PI / 2.0, Math.min(d, 2.0 * Math.PI - d), 1.0E-4);
    }
}

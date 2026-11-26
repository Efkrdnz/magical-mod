package com.efkrdnz.magical.client.renderer.unstable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class CoreGeometryTest {
    @Test
    void theTesseractHasSixteenCornersThirtyTwoEdgesAndTwentyFourFaces() {
        assertEquals(16, CoreGeometry.tesseract(0.0F).length);
        assertEquals(32, CoreGeometry.TESSERACT_EDGES.length);
        assertEquals(24, CoreGeometry.TESSERACT_FACES.length);
    }

    @Test
    void everyTesseractEdgeJoinsCornersOneAxisApart() {
        Set<String> seen = new HashSet<>();
        for (int[] edge : CoreGeometry.TESSERACT_EDGES) {
            assertEquals(1, Integer.bitCount(edge[0] ^ edge[1]), edge[0] + "-" + edge[1]);
            assertTrue(seen.add(Math.min(edge[0], edge[1]) + "-" + Math.max(edge[0], edge[1])), "repeated edge");
        }
    }

    @Test
    void everyTesseractFaceIsASquareWalkedRoundItsEdges() {
        Set<String> edges = new HashSet<>();
        for (int[] edge : CoreGeometry.TESSERACT_EDGES) {
            edges.add(Math.min(edge[0], edge[1]) + "-" + Math.max(edge[0], edge[1]));
        }
        Set<String> faces = new HashSet<>();
        for (int[] face : CoreGeometry.TESSERACT_FACES) {
            assertEquals(4, face.length);
            for (int i = 0; i < 4; i++) {
                int a = face[i];
                int b = face[(i + 1) % 4];
                assertTrue(edges.contains(Math.min(a, b) + "-" + Math.max(a, b)), "a face side is not an edge");
            }
            int[] sorted = face.clone();
            java.util.Arrays.sort(sorted);
            assertTrue(faces.add(java.util.Arrays.toString(sorted)), "repeated face");
        }
    }

    @Test
    void theProjectedTesseractStaysInsideItsRadiusAtEveryMoment() {
        for (int tick = 0; tick < 4000; tick += 7) {
            for (Vector3f corner : CoreGeometry.tesseract(tick + 0.37F)) {
                assertTrue(Float.isFinite(corner.x) && Float.isFinite(corner.y) && Float.isFinite(corner.z));
                assertTrue(corner.length() <= CoreGeometry.TESSERACT_RADIUS + 1.0E-4F,
                        "tick " + tick + " corner at " + corner.length());
            }
        }
    }

    @Test
    void theTesseractTurnsInsideOutOverTime() {
        // The 4D turn makes the inner cube grow past the outer one: a corner's distance from the
        // centre is not fixed, which is the whole of what makes it read as impossible.
        float nearest = Float.MAX_VALUE;
        float farthest = 0.0F;
        for (int tick = 0; tick < 2000; tick += 3) {
            float d = CoreGeometry.tesseract(tick)[0].length();
            nearest = Math.min(nearest, d);
            farthest = Math.max(farthest, d);
        }
        assertTrue(farthest > nearest * 2.0F, "corner 0 never moved between the inner and outer cube");
    }

    @Test
    void theIcosahedronHasTwelveCornersOnTheUnitSphereAndThirtyEqualEdges() {
        Vector3f[] corners = CoreGeometry.ICOSAHEDRON;
        assertEquals(12, corners.length);
        for (Vector3f corner : corners) {
            assertEquals(1.0F, corner.length(), 1.0E-5F);
        }
        assertEquals(30, CoreGeometry.ICOSAHEDRON_EDGES.length);
        float first = new Vector3f(corners[CoreGeometry.ICOSAHEDRON_EDGES[0][0]]).distance(corners[CoreGeometry.ICOSAHEDRON_EDGES[0][1]]);
        for (int[] edge : CoreGeometry.ICOSAHEDRON_EDGES) {
            assertEquals(first, new Vector3f(corners[edge[0]]).distance(corners[edge[1]]), 1.0E-5F);
        }
    }

    @Test
    void theBandHasOneSideAndOneEdge() {
        // Once round the loop, the band comes back with its two edges exchanged.
        for (float v : new float[] {-1.0F, -0.4F, 0.6F, 1.0F}) {
            Vector3f start = CoreGeometry.mobius(0.0F, v, 1.4F, 0.2F);
            Vector3f round = CoreGeometry.mobius((float) (Math.PI * 2.0), -v, 1.4F, 0.2F);
            assertEquals(0.0F, start.distance(round), 1.0E-4F);
        }
    }

    @Test
    void aGlitchIsRareShortAndTheSameForEveryone() {
        int glitching = 0;
        int samples = 0;
        for (float t = 0.0F; t < 24000.0F; t += 0.5F) {
            float g = CoreGeometry.glitch(t);
            assertTrue(g >= 0.0F && g <= 1.0F);
            assertEquals(g, CoreGeometry.glitch(t), "a glitch must be a function of time alone");
            if (g > 0.0F) {
                glitching++;
            }
            samples++;
        }
        float share = glitching / (float) samples;
        assertTrue(share > 0.01F && share < 0.10F, "glitching " + share + " of the time");
    }
}

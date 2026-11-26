package com.efkrdnz.magical.client.renderer.iris;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeferredWorldShadersTest {
    @Test
    void aReplayDrawsExactlyWhatWasWritten() {
        CapturedBatch batch = new CapturedBatch(() -> true);
        batch.prepare(null);
        batch.consumer().addVertex(1.5F, -2.0F, 3.25F).setUv(0.25F, 0.75F).setColor(10, 20, 30, 7);
        batch.consumer().addVertex(4.0F, 5.0F, 6.0F).setColor(255, 128, 0, 255).setUv(1.0F, 0.0F)
                .setUv1(3, 9).setUv2(15, 200).setNormal(0.0F, 0.0F, -1.0F);

        List<String> drawn = record(batch);

        assertEquals(List.of(
                "1.5,-2.0,3.25 c10,20,30,7 uv0.25,0.75 o0,0 l240,240 n0.0,1.0,0.0",
                "4.0,5.0,6.0 c255,128,0,255 uv1.0,0.0 o3,9 l15,200 n0.0,0.0,-1.0"), drawn);
    }

    @Test
    void aVertexOverTheBudgetIsDroppedWithEverythingWrittenAfterIt() {
        int[] left = {1};
        CapturedBatch batch = new CapturedBatch(() -> left[0]-- > 0);
        batch.prepare(null);
        batch.consumer().addVertex(1.0F, 1.0F, 1.0F).setColor(1, 1, 1, 1);
        batch.consumer().addVertex(2.0F, 2.0F, 2.0F).setColor(2, 2, 2, 2).setUv(0.5F, 0.5F);

        assertEquals(1, batch.vertexCount());
        assertEquals("1.0,1.0,1.0 c1,1,1,1 uv0.0,0.0 o0,0 l240,240 n0.0,1.0,0.0", record(batch).get(0));
    }

    @Test
    void aBatchGrowsPastItsFirstArraysAndForgetsOnClear() {
        CapturedBatch batch = new CapturedBatch(() -> true);
        batch.prepare(null);
        for (int i = 0; i < 1000; i++) {
            batch.consumer().addVertex(i, 0.0F, 0.0F);
        }
        assertEquals(1000, batch.vertexCount());
        assertEquals("999.0,0.0,0.0 c255,255,255,255 uv0.0,0.0 o0,0 l240,240 n0.0,1.0,0.0", record(batch).get(999));

        batch.clear();
        assertEquals(0, batch.vertexCount());
        assertEquals(0, record(batch).size());
    }

    @Test
    void quadsAreReplayedFarthestFirstSoTheNearerOneIsDrawnOverIt() {
        CapturedBatch batch = new CapturedBatch(() -> true);
        batch.prepare(null);
        quad(batch, 2.0F, 7);    // middle
        quad(batch, 1.0F, 9);    // nearest the camera, at the origin
        quad(batch, 6.0F, 3);    // farthest
        batch.sortQuadsBackToFront();

        List<String> drawn = record(batch);

        assertEquals(12, drawn.size());
        assertEquals("c3,3,3,3", colourOf(drawn.get(0)));
        assertEquals("c7,7,7,7", colourOf(drawn.get(4)));
        assertEquals("c9,9,9,9", colourOf(drawn.get(8)));
        // the corners of a quad stay together and in their order
        assertEquals("6.0,0.0,6.0", drawn.get(0).split(" ")[0]);
        assertEquals("7.0,0.0,6.0", drawn.get(1).split(" ")[0]);
        assertEquals("7.0,1.0,6.0", drawn.get(2).split(" ")[0]);
        assertEquals("6.0,1.0,6.0", drawn.get(3).split(" ")[0]);
    }

    /** A unit quad at (d, 0, d) to (d + 1, 1, d), every corner in one colour. */
    private static void quad(CapturedBatch batch, float d, int colour) {
        batch.consumer().addVertex(d, 0.0F, d).setColor(colour, colour, colour, colour);
        batch.consumer().addVertex(d + 1.0F, 0.0F, d).setColor(colour, colour, colour, colour);
        batch.consumer().addVertex(d + 1.0F, 1.0F, d).setColor(colour, colour, colour, colour);
        batch.consumer().addVertex(d, 1.0F, d).setColor(colour, colour, colour, colour);
    }

    private static String colourOf(String line) {
        return line.split(" ")[1];
    }

    private static List<String> record(CapturedBatch batch) {
        Recorder recorder = new Recorder();
        batch.replay(recorder);
        recorder.flush();
        return recorder.lines;
    }

    /** Writes each replayed vertex as one line, in the order the elements arrive. */
    private static final class Recorder implements VertexConsumer {
        private final List<String> lines = new ArrayList<>();
        private StringBuilder current;

        void flush() {
            if (current != null) {
                lines.add(current.toString());
                current = null;
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            flush();
            current = new StringBuilder().append(x).append(',').append(y).append(',').append(z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            current.append(" c").append(red).append(',').append(green).append(',').append(blue).append(',').append(alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            current.append(" uv").append(u).append(',').append(v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            current.append(" o").append(u).append(',').append(v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            current.append(" l").append(u).append(',').append(v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            current.append(" n").append(x).append(',').append(y).append(',').append(z);
            return this;
        }
    }
}

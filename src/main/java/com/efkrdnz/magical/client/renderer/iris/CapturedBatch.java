package com.efkrdnz.magical.client.renderer.iris;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.renderer.RenderType;

/**
 * The finished vertices of one render type, kept to be drawn again later in the frame. Every
 * element a vertex can carry is kept, defaulted the way a full-bright quad would be, and replayed
 * whole: a buffer drops what its format does not have, so one store serves every layout.
 */
final class CapturedBatch {
    /** Takes one vertex out of a frame-wide allowance, or refuses when it is spent. */
    interface Budget {
        boolean take();
    }

    private static final int INITIAL_CAPACITY = 32;
    private static final int MAX_RETAINED_CAPACITY = 16_384;
    private static final int FULL_BRIGHT = pack(240, 240);
    private static final int WHITE = 0xFFFFFFFF;

    private final Budget budget;
    private final Consumer consumer = new Consumer();
    private RenderType renderType;
    private int vertexCount;
    private float[] positions;
    private int[] colors;
    private float[] uvs;
    private int[] overlays;
    private int[] lights;
    private float[] normals;

    CapturedBatch(Budget budget) {
        this.budget = budget;
        allocate(INITIAL_CAPACITY);
    }

    void prepare(RenderType type) {
        renderType = type;
        vertexCount = 0;
        consumer.current = -1;
    }

    RenderType renderType() {
        return renderType;
    }

    int vertexCount() {
        return vertexCount;
    }

    /** Where a renderer writes, as though into the buffer it asked for. */
    VertexConsumer consumer() {
        consumer.current = -1;
        return consumer;
    }

    void replay(VertexConsumer output) {
        for (int i = 0; i < vertexCount; i++) {
            int color = colors[i];
            output.addVertex(positions[i * 3], positions[i * 3 + 1], positions[i * 3 + 2])
                    .setColor(color >>> 24 & 0xFF, color >>> 16 & 0xFF, color >>> 8 & 0xFF, color & 0xFF)
                    .setUv(uvs[i * 2], uvs[i * 2 + 1])
                    .setUv1(low(overlays[i]), high(overlays[i]))
                    .setUv2(low(lights[i]), high(lights[i]))
                    .setNormal(normals[i * 3], normals[i * 3 + 1], normals[i * 3 + 2]);
        }
    }

    /**
     * Puts the quads in order farthest from the camera first, keeping each quad's corners together
     * and in their order. A renderer writes camera-relative positions, so the camera is the
     * origin. Replayed this way, a nearer quad is drawn over a farther one even where depth writes
     * do not take, which they do not after an Iris pack; it is also the order translucency needs.
     */
    void sortQuadsBackToFront() {
        int quads = vertexCount / 4;
        if (quads < 2) {
            return;
        }
        long[] keys = new long[quads];
        for (int q = 0; q < quads; q++) {
            float x = 0.0F;
            float y = 0.0F;
            float z = 0.0F;
            for (int corner = 0; corner < 4; corner++) {
                int i = (q * 4 + corner) * 3;
                x += positions[i];
                y += positions[i + 1];
                z += positions[i + 2];
            }
            float distance = x * x + y * y + z * z;
            // A non-negative float's bits sort as the float does; descending through the complement.
            keys[q] = (long) ~Float.floatToIntBits(distance) << 32 | q;
        }
        Arrays.sort(keys);
        float[] sortedPositions = new float[positions.length];
        int[] sortedColors = new int[colors.length];
        float[] sortedUvs = new float[uvs.length];
        int[] sortedOverlays = new int[overlays.length];
        int[] sortedLights = new int[lights.length];
        float[] sortedNormals = new float[normals.length];
        for (int to = 0; to < quads; to++) {
            int from = (int) keys[to];
            System.arraycopy(positions, from * 12, sortedPositions, to * 12, 12);
            System.arraycopy(colors, from * 4, sortedColors, to * 4, 4);
            System.arraycopy(uvs, from * 8, sortedUvs, to * 8, 8);
            System.arraycopy(overlays, from * 4, sortedOverlays, to * 4, 4);
            System.arraycopy(lights, from * 4, sortedLights, to * 4, 4);
            System.arraycopy(normals, from * 12, sortedNormals, to * 12, 12);
        }
        positions = sortedPositions;
        colors = sortedColors;
        uvs = sortedUvs;
        overlays = sortedOverlays;
        lights = sortedLights;
        normals = sortedNormals;
    }

    /** Forgets the vertices; a batch that grew past the retained size gives its arrays back. */
    void clear() {
        renderType = null;
        vertexCount = 0;
        consumer.current = -1;
        if (colors.length > MAX_RETAINED_CAPACITY) {
            allocate(INITIAL_CAPACITY);
        }
    }

    private int add(float x, float y, float z) {
        if (vertexCount == colors.length) {
            grow(colors.length * 2);
        }
        int i = vertexCount++;
        positions[i * 3] = x;
        positions[i * 3 + 1] = y;
        positions[i * 3 + 2] = z;
        colors[i] = WHITE;
        uvs[i * 2] = 0.0F;
        uvs[i * 2 + 1] = 0.0F;
        overlays[i] = 0;
        lights[i] = FULL_BRIGHT;
        normals[i * 3] = 0.0F;
        normals[i * 3 + 1] = 1.0F;
        normals[i * 3 + 2] = 0.0F;
        return i;
    }

    private void allocate(int capacity) {
        positions = new float[capacity * 3];
        colors = new int[capacity];
        uvs = new float[capacity * 2];
        overlays = new int[capacity];
        lights = new int[capacity];
        normals = new float[capacity * 3];
    }

    private void grow(int capacity) {
        positions = Arrays.copyOf(positions, capacity * 3);
        colors = Arrays.copyOf(colors, capacity);
        uvs = Arrays.copyOf(uvs, capacity * 2);
        overlays = Arrays.copyOf(overlays, capacity);
        lights = Arrays.copyOf(lights, capacity);
        normals = Arrays.copyOf(normals, capacity * 3);
    }

    private static int pack(int low, int high) {
        return (low & 0xFFFF) | (high & 0xFFFF) << 16;
    }

    private static int low(int packed) {
        return packed & 0xFFFF;
    }

    private static int high(int packed) {
        return packed >>> 16 & 0xFFFF;
    }

    private final class Consumer implements VertexConsumer {
        private int current = -1;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            current = budget.take() ? add(x, y, z) : -1;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            if (current >= 0) {
                colors[current] = (red & 0xFF) << 24 | (green & 0xFF) << 16 | (blue & 0xFF) << 8 | alpha & 0xFF;
            }
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (current >= 0) {
                uvs[current * 2] = u;
                uvs[current * 2 + 1] = v;
            }
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            if (current >= 0) {
                overlays[current] = pack(u, v);
            }
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            if (current >= 0) {
                lights[current] = pack(u, v);
            }
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (current >= 0) {
                normals[current * 3] = x;
                normals[current * 3 + 1] = y;
                normals[current * 3 + 2] = z;
            }
            return this;
        }
    }
}

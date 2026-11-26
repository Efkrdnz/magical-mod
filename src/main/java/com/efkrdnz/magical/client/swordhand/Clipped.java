package com.efkrdnz.magical.client.swordhand;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Vector3f;

/** Quads, without what is past a plane. */
final class Clipped implements VertexConsumer {
    /** What a vertex is: where, its color, its texture, its overlay and light, its normal. */
    private static final int SIZE = 16;
    private static final int MOST = 6;

    private final VertexConsumer to;
    private final Vector3f at;
    private final Vector3f into;
    private final float[][] in = new float[4][SIZE];
    private final float[][] out = new float[MOST][SIZE];
    private int count = -1;

    Clipped(VertexConsumer to, Vector3f at, Vector3f into) {
        this.to = to;
        this.at = at;
        this.into = into;
    }

    private void put(int from, float... values) {
        System.arraycopy(values, 0, in[count], from, values.length);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        count = (count + 1) % 4;
        put(0, x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        put(3, red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        put(7, u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        put(9, u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        put(11, u, v);
        return this;
    }

    /** The last of a vertex, and with the fourth of them the quad is whole. */
    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        put(13, x, y, z);
        if (count == 3) {
            quad();
        }
        return this;
    }

    private float past(float[] vertex) {
        return (vertex[0] - at.x) * into.x + (vertex[1] - at.y) * into.y + (vertex[2] - at.z) * into.z;
    }

    private void quad() {
        int kept = 0;
        for (int i = 0; i < 4; i++) {
            float[] here = in[i];
            float[] next = in[(i + 1) % 4];
            float a = past(here);
            float b = past(next);
            if (a <= 0.0F) {
                System.arraycopy(here, 0, out[kept++], 0, SIZE);
            }
            if (a < 0.0F && b > 0.0F || a > 0.0F && b < 0.0F) {
                float share = a / (a - b);
                float[] between = out[kept++];
                for (int k = 0; k < SIZE; k++) {
                    between[k] = here[k] + (next[k] - here[k]) * share;
                }
            }
        }
        for (int i = 1; i + 1 < kept; i += 2) {
            emit(out[0]);
            emit(out[i]);
            emit(out[i + 1]);
            emit(out[Math.min(i + 2, kept - 1)]);
        }
    }

    private void emit(float[] v) {
        to.addVertex(v[0], v[1], v[2]).setColor((int) v[3], (int) v[4], (int) v[5], (int) v[6]).setUv(v[7], v[8]).setUv1((int) v[9], (int) v[10])
                .setUv2((int) v[11], (int) v[12]).setNormal(v[13], v[14], v[15]);
    }
}

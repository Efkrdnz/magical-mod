package com.efkrdnz.magical.client.renderer.primordial;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Writes the Deep's vertices (PrimordialRenderTypes.deep(), rendertype_primordial_deep): a pattern
 * coordinate, the sky or a tint with a strength, and the kind, edge, crest and flags the shader reads.
 */
final class DeepPaint {
    static final int SURFACE = 0;
    static final int CURTAIN = 1;
    static final int WAVE = 2;
    static final int SERPENT = 3;
    static final int BONE = 4;
    static final int INK = 5;
    /** Flags: the depth copy is real; the surface is a mirror; the water is an abyss, dark however shallow. */
    static final int DEPTH = 1;
    static final int MIRROR = 2;
    static final int ABYSS = 4;

    private final VertexConsumer out;
    private final Matrix4f pose;
    private float r = 1.0F;
    private float g = 1.0F;
    private float b = 1.0F;
    private float a = 1.0F;
    private int kind;
    private int flags;

    DeepPaint(VertexConsumer out, Matrix4f pose) {
        this.out = out;
        this.pose = pose;
    }

    DeepPaint colour(float red, float green, float blue, float alpha) {
        r = red;
        g = green;
        b = blue;
        a = alpha;
        return this;
    }

    DeepPaint kind(int value, int flagBits) {
        kind = value;
        flags = flagBits;
        return this;
    }

    void vertex(float x, float y, float z, float u, float v, float edge, float crest) {
        out.addVertex(pose, x, y, z).setUv(u, v).setColor(clamp(r), clamp(g), clamp(b), clamp(a))
                .setUv1(kind, Mth.clamp(Math.round(edge * 1000.0F), 0, 1000))
                .setUv2(Mth.clamp(Math.round(crest * 1000.0F), 0, 1000), flags);
    }

    /** A square turned to the eye, coordinates -1..1. */
    void billboard(Vector3f eye, Vector3f at, float half) {
        Vector3f toEye = new Vector3f(eye).sub(at);
        if (toEye.lengthSquared() < 1.0E-6F) {
            return;
        }
        toEye.normalize();
        Vector3f right = new Vector3f(0.0F, 1.0F, 0.0F).cross(toEye);
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(1.0F, 0.0F, 0.0F);
        }
        right.normalize().mul(half);
        Vector3f up = new Vector3f(toEye).cross(right).normalize().mul(half);
        vertex(at.x - right.x - up.x, at.y - right.y - up.y, at.z - right.z - up.z, -1.0F, -1.0F, 0.0F, 0.0F);
        vertex(at.x + right.x - up.x, at.y + right.y - up.y, at.z + right.z - up.z, 1.0F, -1.0F, 0.0F, 0.0F);
        vertex(at.x + right.x + up.x, at.y + right.y + up.y, at.z + right.z + up.z, 1.0F, 1.0F, 0.0F, 0.0F);
        vertex(at.x - right.x + up.x, at.y - right.y + up.y, at.z - right.z + up.z, -1.0F, 1.0F, 0.0F, 0.0F);
    }

    private static float clamp(float v) {
        return v < 0.0F ? 0.0F : v > 1.0F ? 1.0F : v;
    }
}

package com.efkrdnz.magical.client.renderer.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * A run of lightning drawn as a jagged ribbon turned to the eye: a wide faint glow under a thin
 * bright core, on vanilla's additive {@code RenderType.lightning()}. The kinks are hashed from a seed,
 * so a caller that changes the seed every couple of ticks gets a flicker for free and every client
 * draws the same bolt.
 */
final class JaggedLightning {
    private JaggedLightning() {
    }

    /**
     * Draws from {@code a} to {@code b} (both relative to the pose's origin). {@code eye} is the
     * camera, relative to the same origin. Colours are 0xRRGGBB; alpha is the whole run's.
     */
    static void draw(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 eye, long seed, double jag,
                     float glowWidth, float coreWidth, int glow, int core, float alpha) {
        double length = a.distanceTo(b);
        if (length < 1.0E-3 || alpha <= 0.01F) {
            return;
        }
        int segments = Math.max(2, (int) Math.ceil(length / 0.55));
        Vec3 axis = b.subtract(a).normalize();
        Vec3 u = Math.abs(axis.y) < 0.9 ? axis.cross(new Vec3(0, 1, 0)).normalize() : axis.cross(new Vec3(1, 0, 0)).normalize();
        Vec3 v = axis.cross(u).normalize();
        Vec3[] points = new Vec3[segments + 1];
        for (int i = 0; i <= segments; i++) {
            Vec3 p = a.lerp(b, i / (double) segments);
            if (i > 0 && i < segments) {
                double taper = Math.sin(Math.PI * i / segments);
                p = p.add(u.scale(hash(seed, i * 2) * jag * taper)).add(v.scale(hash(seed, i * 2 + 1) * jag * taper));
            }
            points[i] = p;
        }
        Matrix4f matrix = pose.last().pose();
        // Three layers, additive: a faint wide halo, a bright band in the glow colour, and a hot core
        // twice drawn. A single wide translucent band read as glass, not as lightning.
        ribbon(matrix, out, points, eye, glowWidth, glow, alpha * 0.18F);
        ribbon(matrix, out, points, eye, Math.max(coreWidth * 2.2F, glowWidth * 0.38F), glow, alpha * 0.55F);
        ribbon(matrix, out, points, eye, coreWidth, core, alpha);
        ribbon(matrix, out, points, eye, coreWidth * 0.5F, core, alpha);
    }

    private static void ribbon(Matrix4f matrix, VertexConsumer out, Vec3[] points, Vec3 eye, float width, int rgb, float alpha) {
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float bl = (rgb & 0xFF) / 255.0F;
        for (int i = 0; i < points.length - 1; i++) {
            Vec3 p0 = points[i];
            Vec3 p1 = points[i + 1];
            Vec3 seg = p1.subtract(p0);
            Vec3 toEye = eye.subtract(p0.add(p1).scale(0.5));
            Vec3 side = seg.cross(toEye);
            if (side.lengthSqr() < 1.0E-8) {
                continue;
            }
            side = side.normalize().scale(width * 0.5);
            vertex(out, matrix, p0.subtract(side), r, g, bl, alpha);
            vertex(out, matrix, p0.add(side), r, g, bl, alpha);
            vertex(out, matrix, p1.add(side), r, g, bl, alpha);
            vertex(out, matrix, p1.subtract(side), r, g, bl, alpha);
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Vec3 p, float r, float g, float b, float a) {
        out.addVertex(matrix, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }

    /** A hash of (seed, i) in [-1, 1]. */
    static double hash(long seed, int i) {
        long h = seed * 0x9E3779B97F4A7C15L + i * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return ((h >>> 11) / (double) (1L << 53)) * 2.0 - 1.0;
    }
}

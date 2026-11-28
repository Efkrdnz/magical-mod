package com.efkrdnz.magical.client.renderer.blast;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Writes a blast's quads in the pose's frame. Every quad carries its kind, a seed and a parameter in
 * its UV the way {@code blast.glsl} reads them: u = kind * 2 + across, v = (seed + 16 * parameter) * 2 + up.
 *
 * <p>Billboards are pulled toward the eye by most of their own size and shrunk to match, so they
 * cover the same part of the screen while sitting in front of the ground they would otherwise be
 * cut by: a fireball at the foot of a wall is not sliced in half by the floor.
 */
final class BlastPainter {
    static final int PARAM_STEPS = 127;

    private final VertexConsumer out;
    private final Matrix4f pose;
    private final Vector3f eye;

    BlastPainter(VertexConsumer out, Matrix4f pose, Vector3f eye) {
        this.out = out;
        this.pose = pose;
        this.eye = eye;
    }

    Vector3f eye() {
        return eye;
    }

    /** A square of half-side {@code half} round {@code at}, facing the eye. */
    void billboard(Vector3f at, float half, int kind, int seed, float param, int rgb, float strength) {
        if (strength <= 0.003F || half <= 0.0F) {
            return;
        }
        Vector3f toEye = new Vector3f(eye).sub(at);
        float distance = toEye.length();
        if (distance < 1.0E-4F) {
            return;
        }
        toEye.div(distance);
        Vector3f centre = new Vector3f(at);
        float size = half;
        if (distance > half * 1.05F) {
            float pull = Math.min(half * 0.85F, distance - 0.35F);
            centre.add(new Vector3f(toEye).mul(pull));
            size = half * (distance - pull) / distance;
        }
        Vector3f helper = Math.abs(toEye.y) < 0.99F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f right = helper.cross(toEye, new Vector3f()).normalize(size);
        Vector3f up = new Vector3f(toEye).cross(right).normalize(size);
        quad(new Vector3f(centre).sub(right).sub(up), new Vector3f(centre).add(right).sub(up),
                new Vector3f(centre).add(right).add(up), new Vector3f(centre).sub(right).add(up), kind, seed, param, rgb, strength);
    }

    /** A level square of half-side {@code half} round {@code at}, turned {@code angle} radians about the vertical. */
    void flat(Vector3f at, float half, float angle, int kind, int seed, float param, int rgb, float strength) {
        if (strength <= 0.003F || half <= 0.0F) {
            return;
        }
        float c = (float) Math.cos(angle) * half;
        float s = (float) Math.sin(angle) * half;
        Vector3f a = new Vector3f(at).add(-c + s, 0.0F, -s - c);
        Vector3f b = new Vector3f(at).add(c + s, 0.0F, s - c);
        Vector3f d = new Vector3f(at).add(c - s, 0.0F, s + c);
        Vector3f e = new Vector3f(at).add(-c - s, 0.0F, -s + c);
        quad(a, b, d, e, kind, seed, param, rgb, strength);
    }

    /** A strip from {@code a} (u 0) to {@code b} (u 1), {@code widthA} and {@code widthB} across, turned to the eye. */
    void ribbon(Vector3f a, Vector3f b, float widthA, float widthB, int kind, int seed, float param, int rgb, float strength) {
        if (strength <= 0.003F) {
            return;
        }
        Vector3f along = new Vector3f(b).sub(a);
        Vector3f middle = new Vector3f(a).add(b).mul(0.5F);
        Vector3f side = along.cross(new Vector3f(eye).sub(middle), new Vector3f());
        if (side.lengthSquared() < 1.0E-12F) {
            return;
        }
        side.normalize();
        quad(new Vector3f(a).sub(new Vector3f(side).mul(widthA)), new Vector3f(b).sub(new Vector3f(side).mul(widthB)),
                new Vector3f(b).add(new Vector3f(side).mul(widthB)), new Vector3f(a).add(new Vector3f(side).mul(widthA)),
                kind, seed, param, rgb, strength);
    }

    /** A square of half-side {@code half} round {@code at}, spanned by {@code u} and {@code v} (unit, square to each other). */
    void plane(Vector3f at, float half, Vector3f u, Vector3f v, int kind, int seed, float param, int rgb, float strength) {
        if (strength <= 0.003F || half <= 0.0F) {
            return;
        }
        Vector3f du = new Vector3f(u).mul(half);
        Vector3f dv = new Vector3f(v).mul(half);
        quad(new Vector3f(at).sub(du).sub(dv), new Vector3f(at).add(du).sub(dv),
                new Vector3f(at).add(du).add(dv), new Vector3f(at).sub(du).add(dv), kind, seed, param, rgb, strength);
    }

    /** An upright panel from {@code a} to {@code b} on the floor, {@code height} tall: u along it, v up it. */
    void panel(Vector3f a, Vector3f b, float height, int kind, int seed, float param, int rgb, float strength) {
        if (strength <= 0.003F || height <= 0.0F) {
            return;
        }
        quad(new Vector3f(a), new Vector3f(b), new Vector3f(b).add(0.0F, height, 0.0F), new Vector3f(a).add(0.0F, height, 0.0F),
                kind, seed, param, rgb, strength);
    }

    /**
     * Four corners in order: (u0,v0) (u1,v0) (u1,v1) (u0,v1). For a ribbon the first and last are at
     * its start, so u runs along it and v across.
     */
    private void quad(Vector3f c0, Vector3f c1, Vector3f c2, Vector3f c3, int kind, int seed, float param, int rgb, float strength) {
        float u = kind * 2.0F;
        int whole = (seed & 15) + 16 * Math.round(Math.max(0.0F, Math.min(1.0F, param)) * PARAM_STEPS);
        float v = whole * 2.0F;
        int alpha = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, strength)));
        int r = rgb >> 16 & 255;
        int g = rgb >> 8 & 255;
        int bl = rgb & 255;
        out.addVertex(pose, c0.x, c0.y, c0.z).setUv(u, v).setColor(r, g, bl, alpha);
        out.addVertex(pose, c1.x, c1.y, c1.z).setUv(u + 1.0F, v).setColor(r, g, bl, alpha);
        out.addVertex(pose, c2.x, c2.y, c2.z).setUv(u + 1.0F, v + 1.0F).setColor(r, g, bl, alpha);
        out.addVertex(pose, c3.x, c3.y, c3.z).setUv(u, v + 1.0F).setColor(r, g, bl, alpha);
    }
}

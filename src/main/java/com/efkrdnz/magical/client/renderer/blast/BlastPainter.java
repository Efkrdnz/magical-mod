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
        float tx = eye.x - at.x;
        float ty = eye.y - at.y;
        float tz = eye.z - at.z;
        float distance = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (distance < 1.0E-4F) {
            return;
        }
        tx /= distance;
        ty /= distance;
        tz /= distance;
        float cx = at.x;
        float cy = at.y;
        float cz = at.z;
        float size = half;
        if (distance > half * 1.05F) {
            float pull = Math.min(half * 0.85F, distance - 0.35F);
            cx += tx * pull;
            cy += ty * pull;
            cz += tz * pull;
            size = half * (distance - pull) / distance;
        }
        // right = helper x toEye, up = toEye x right, both scaled to size.
        float rx;
        float ry;
        float rz;
        if (Math.abs(ty) < 0.99F) {
            rx = tz;
            ry = 0.0F;
            rz = -tx;
        } else {
            rx = 0.0F;
            ry = -tz;
            rz = ty;
        }
        float rl = size / (float) Math.sqrt(rx * rx + ry * ry + rz * rz);
        rx *= rl;
        ry *= rl;
        rz *= rl;
        float ux = ty * rz - tz * ry;
        float uy = tz * rx - tx * rz;
        float uz = tx * ry - ty * rx;
        float ul = size / (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux *= ul;
        uy *= ul;
        uz *= ul;
        begin(kind, seed, param, rgb, strength);
        corner(cx - rx - ux, cy - ry - uy, cz - rz - uz, 0.0F, 0.0F);
        corner(cx + rx - ux, cy + ry - uy, cz + rz - uz, 1.0F, 0.0F);
        corner(cx + rx + ux, cy + ry + uy, cz + rz + uz, 1.0F, 1.0F);
        corner(cx - rx + ux, cy - ry + uy, cz - rz + uz, 0.0F, 1.0F);
    }

    /** A level square of half-side {@code half} round {@code at}, turned {@code angle} radians about the vertical. */
    void flat(Vector3f at, float half, float angle, int kind, int seed, float param, int rgb, float strength) {
        if (strength <= 0.003F || half <= 0.0F) {
            return;
        }
        float c = (float) Math.cos(angle) * half;
        float s = (float) Math.sin(angle) * half;
        begin(kind, seed, param, rgb, strength);
        corner(at.x - c + s, at.y, at.z - s - c, 0.0F, 0.0F);
        corner(at.x + c + s, at.y, at.z + s - c, 1.0F, 0.0F);
        corner(at.x + c - s, at.y, at.z + s + c, 1.0F, 1.0F);
        corner(at.x - c - s, at.y, at.z - s + c, 0.0F, 1.0F);
    }

    /** A strip from {@code a} (u 0) to {@code b} (u 1), {@code widthA} and {@code widthB} across, turned to the eye. */
    void ribbon(Vector3f a, Vector3f b, float widthA, float widthB, int kind, int seed, float param, int rgb, float strength) {
        if (strength <= 0.003F) {
            return;
        }
        float lx = b.x - a.x;
        float ly = b.y - a.y;
        float lz = b.z - a.z;
        float ex = eye.x - (a.x + b.x) * 0.5F;
        float ey = eye.y - (a.y + b.y) * 0.5F;
        float ez = eye.z - (a.z + b.z) * 0.5F;
        float sx = ly * ez - lz * ey;
        float sy = lz * ex - lx * ez;
        float sz = lx * ey - ly * ex;
        float length = sx * sx + sy * sy + sz * sz;
        if (length < 1.0E-12F) {
            return;
        }
        float n = 1.0F / (float) Math.sqrt(length);
        sx *= n;
        sy *= n;
        sz *= n;
        begin(kind, seed, param, rgb, strength);
        corner(a.x - sx * widthA, a.y - sy * widthA, a.z - sz * widthA, 0.0F, 0.0F);
        corner(b.x - sx * widthB, b.y - sy * widthB, b.z - sz * widthB, 1.0F, 0.0F);
        corner(b.x + sx * widthB, b.y + sy * widthB, b.z + sz * widthB, 1.0F, 1.0F);
        corner(a.x + sx * widthA, a.y + sy * widthA, a.z + sz * widthA, 0.0F, 1.0F);
    }

    /** A square of half-side {@code half} round {@code at}, spanned by {@code u} and {@code v} (unit, square to each other). */
    void plane(Vector3f at, float half, Vector3f u, Vector3f v, int kind, int seed, float param, int rgb, float strength) {
        if (strength <= 0.003F || half <= 0.0F) {
            return;
        }
        float ux = u.x * half;
        float uy = u.y * half;
        float uz = u.z * half;
        float vx = v.x * half;
        float vy = v.y * half;
        float vz = v.z * half;
        begin(kind, seed, param, rgb, strength);
        corner(at.x - ux - vx, at.y - uy - vy, at.z - uz - vz, 0.0F, 0.0F);
        corner(at.x + ux - vx, at.y + uy - vy, at.z + uz - vz, 1.0F, 0.0F);
        corner(at.x + ux + vx, at.y + uy + vy, at.z + uz + vz, 1.0F, 1.0F);
        corner(at.x - ux + vx, at.y - uy + vy, at.z - uz + vz, 0.0F, 1.0F);
    }

    /** An upright panel from {@code a} to {@code b} on the floor, {@code height} tall: u along it, v up it. */
    void panel(Vector3f a, Vector3f b, float height, int kind, int seed, float param, int rgb, float strength) {
        if (strength <= 0.003F || height <= 0.0F) {
            return;
        }
        begin(kind, seed, param, rgb, strength);
        corner(a.x, a.y, a.z, 0.0F, 0.0F);
        corner(b.x, b.y, b.z, 1.0F, 0.0F);
        corner(b.x, b.y + height, b.z, 1.0F, 1.0F);
        corner(a.x, a.y + height, a.z, 0.0F, 1.0F);
    }

    // The quad being written: its UV base and colour, set once by begin and read by its four corners.
    // Corners go in order (u0,v0) (u1,v0) (u1,v1) (u0,v1); for a ribbon the first and last are at its
    // start, so u runs along it and v across. Nothing is allocated per quad.
    private float qu;
    private float qv;
    private int qr;
    private int qg;
    private int qb;
    private int qa;

    private void begin(int kind, int seed, float param, int rgb, float strength) {
        qu = kind * 2.0F;
        int whole = (seed & 15) + 16 * Math.round(Math.max(0.0F, Math.min(1.0F, param)) * PARAM_STEPS);
        qv = whole * 2.0F;
        qa = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, strength)));
        qr = rgb >> 16 & 255;
        qg = rgb >> 8 & 255;
        qb = rgb & 255;
    }

    private void corner(float x, float y, float z, float du, float dv) {
        out.addVertex(pose, x, y, z).setUv(qu + du, qv + dv).setColor(qr, qg, qb, qa);
    }
}

package com.efkrdnz.magical.client.renderer.primordial;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The shared geometry of the Primordial renderers, written in the frame of the pose handed in (the
 * entity renderer pose: a translation to the entity, relative to the camera). Billboards keep world
 * up as their up, which is what lets a horizontal disc drawn on one read as an ellipse; decals are
 * boxes wound inward that carry their centre, kind, radius and parameter to the decal shader.
 */
public final class PrimordialPaint {
    /** Decal kinds, as rendertype_primordial_decal.fsh reads them. */
    public static final int SHADOW = 0;
    public static final int WOUND = 1;
    public static final int RING = 2;
    public static final int MARK = 3;
    public static final int HEAT = 4;
    public static final int SUNLIGHT = 5;
    public static final int MOLTEN_LINE = 6;
    public static final int MOLTEN_RING = 7;
    public static final int CRACKS = 8;
    public static final int CONTOUR = 9;

    /** Glow kinds, as rendertype_primordial_glow.fsh reads them. */
    public static final int FLASH = 0;
    public static final int BEAM = 1;
    public static final int SPARK = 2;
    public static final int SHAFT = 3;
    public static final int SEAM = 4;
    public static final int AURORA = 5;

    private PrimordialPaint() {}

    /** Where the eye is in the frame of {@code pose}. */
    public static Vector3f eye(Matrix4f pose) {
        return new Matrix4f(pose).invert().transformPosition(new Vector3f());
    }

    /**
     * A square of half-side {@code half} at {@code at}, turned to the eye about the vertical as far
     * as it can be, with u and v running {@code -uv..uv} plus {@code uShift} on u. Its up is world up
     * as seen from the eye, so a shader can draw horizontal things on it.
     */
    public static void billboardUp(VertexConsumer out, Matrix4f pose, Vector3f eye, Vector3f at, float half, float uv, float uShift,
            float r, float g, float b, float a) {
        Vector3f toEye = new Vector3f(eye).sub(at);
        if (toEye.lengthSquared() < 1.0E-8F) {
            return;
        }
        toEye.normalize();
        Vector3f right = new Vector3f(0.0F, 1.0F, 0.0F).cross(toEye);
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(1.0F, 0.0F, 0.0F);
        }
        right.normalize();
        Vector3f up = new Vector3f(toEye).cross(right).normalize();
        quad(out, pose, at, right, up, half, half, uv, uShift, r, g, b, a);
    }

    /** A glow square turned to the eye. */
    public static void billboard(VertexConsumer out, Matrix4f pose, Vector3f eye, Vector3f at, float half, int kind,
            float r, float g, float b, float a) {
        billboardUp(out, pose, eye, at, half, 1.0F, kind * 4.0F, r, g, b, a);
    }

    /** A glow ribbon from {@code from} to {@code to}, turned to the eye about its length; v runs 0 at from, 1 at to. */
    public static void beam(VertexConsumer out, Matrix4f pose, Vector3f eye, Vector3f from, Vector3f to, float width,
            float r, float g, float b, float a) {
        beam(out, pose, eye, from, to, width, BEAM, r, g, b, a);
    }

    /** A ribbon of glow {@code kind} (a BEAM or a SHAFT) from {@code from} to {@code to}. */
    public static void beam(VertexConsumer out, Matrix4f pose, Vector3f eye, Vector3f from, Vector3f to, float width, int kind,
            float r, float g, float b, float a) {
        Vector3f along = new Vector3f(to).sub(from);
        Vector3f mid = new Vector3f(from).add(to).mul(0.5F);
        Vector3f side = along.cross(new Vector3f(eye).sub(mid), new Vector3f());
        if (side.lengthSquared() < 1.0E-8F) {
            return;
        }
        side.normalize().mul(width);
        float u0 = kind * 4.0F - 1.0F;
        float u1 = kind * 4.0F + 1.0F;
        vertex(out, pose, from.x - side.x, from.y - side.y, from.z - side.z, u0, 0.0F, r, g, b, a);
        vertex(out, pose, from.x + side.x, from.y + side.y, from.z + side.z, u1, 0.0F, r, g, b, a);
        vertex(out, pose, to.x + side.x, to.y + side.y, to.z + side.z, u1, 1.0F, r, g, b, a);
        vertex(out, pose, to.x - side.x, to.y - side.y, to.z - side.z, u0, 1.0F, r, g, b, a);
    }

    /**
     * A standing glow plane from {@code (x0, z0)} to {@code (x1, z1)} between two heights, with u running
     * {@code u0..u1} along it (plus the kind's shift) and v 0 at its foot to 1 at its top.
     */
    public static void plane(VertexConsumer out, Matrix4f pose, float x0, float z0, float x1, float z1, float bottom, float top,
            float u0, float u1, int kind, float r, float g, float b, float a) {
        float shift = kind * 4.0F;
        vertex(out, pose, x0, bottom, z0, shift + u0, 0.0F, r, g, b, a);
        vertex(out, pose, x1, bottom, z1, shift + u1, 0.0F, r, g, b, a);
        vertex(out, pose, x1, top, z1, shift + u1, 1.0F, r, g, b, a);
        vertex(out, pose, x0, top, z0, shift + u0, 1.0F, r, g, b, a);
    }

    private static void quad(VertexConsumer out, Matrix4f pose, Vector3f at, Vector3f right, Vector3f up, float halfW, float halfH,
            float uv, float uShift, float r, float g, float b, float a) {
        float rx = right.x * halfW;
        float ry = right.y * halfW;
        float rz = right.z * halfW;
        float ux = up.x * halfH;
        float uy = up.y * halfH;
        float uz = up.z * halfH;
        vertex(out, pose, at.x - rx - ux, at.y - ry - uy, at.z - rz - uz, uShift - uv, -uv, r, g, b, a);
        vertex(out, pose, at.x + rx - ux, at.y + ry - uy, at.z + rz - uz, uShift + uv, -uv, r, g, b, a);
        vertex(out, pose, at.x + rx + ux, at.y + ry + uy, at.z + rz + uz, uShift + uv, uv, r, g, b, a);
        vertex(out, pose, at.x - rx + ux, at.y - ry + uy, at.z - rz + uz, uShift - uv, uv, r, g, b, a);
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v,
            float r, float g, float b, float a) {
        out.addVertex(pose, x, y, z).setUv(u, v).setColor(clamp(r), clamp(g), clamp(b), clamp(a));
    }

    /**
     * A sphere of {@code radius} round {@code centre}, its normals pointing out, every quad carrying
     * the same colour (the shell shader reads its channels as parameters).
     */
    public static void sphere(VertexConsumer out, Matrix4f pose, Vector3f centre, float radius, int slices, int stacks,
            float r, float g, float b, float a) {
        for (int j = 0; j < stacks; j++) {
            float v0 = (float) j / stacks;
            float v1 = (float) (j + 1) / stacks;
            float p0 = Mth.PI * (v0 - 0.5F);
            float p1 = Mth.PI * (v1 - 0.5F);
            for (int i = 0; i < slices; i++) {
                float u0 = (float) i / slices;
                float u1 = (float) (i + 1) / slices;
                float t0 = Mth.TWO_PI * u0;
                float t1 = Mth.TWO_PI * u1;
                shellVertex(out, pose, centre, radius, t0, p0, u0, v0, r, g, b, a);
                shellVertex(out, pose, centre, radius, t0, p1, u0, v1, r, g, b, a);
                shellVertex(out, pose, centre, radius, t1, p1, u1, v1, r, g, b, a);
                shellVertex(out, pose, centre, radius, t1, p0, u1, v0, r, g, b, a);
            }
        }
    }

    private static void shellVertex(VertexConsumer out, Matrix4f pose, Vector3f centre, float radius, float theta, float phi,
            float u, float v, float r, float g, float b, float a) {
        float nx = Mth.cos(phi) * Mth.cos(theta);
        float ny = Mth.sin(phi);
        float nz = Mth.cos(phi) * Mth.sin(theta);
        out.addVertex(pose, centre.x + nx * radius, centre.y + ny * radius, centre.z + nz * radius)
                .setUv(u, v).setColor(clamp(r), clamp(g), clamp(b), clamp(a)).setNormal(nx, ny, nz);
    }

    /**
     * A decal: the box from {@code min} to {@code max} (in the frame of the pose), wound inward so
     * only its far faces draw, painting the terrain the shader finds behind them as {@code kind} round
     * {@code centre}. The centre is handed over relative to the camera, which the pose already is.
     */
    public static void decal(VertexConsumer out, Matrix4f pose, Vector3f centre, Vector3f min, Vector3f max, int kind,
            float radius, float param, float r, float g, float b, float a) {
        Vector3f c = pose.transformPosition(new Vector3f(centre));
        int cy = Mth.clamp(Math.round(c.y * 16.0F), -32767, 32767);
        int rad = Mth.clamp(Math.round(radius * 8.0F), 0, 32767);
        int par = Mth.clamp(Math.round(param * 32767.0F), 0, 32767);
        float x0 = min.x;
        float y0 = min.y;
        float z0 = min.z;
        float x1 = max.x;
        float y1 = max.y;
        float z1 = max.z;
        face(out, pose, c, cy, kind, rad, par, r, g, b, a, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        face(out, pose, c, cy, kind, rad, par, r, g, b, a, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
        face(out, pose, c, cy, kind, rad, par, r, g, b, a, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0);
        face(out, pose, c, cy, kind, rad, par, r, g, b, a, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        face(out, pose, c, cy, kind, rad, par, r, g, b, a, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        face(out, pose, c, cy, kind, rad, par, r, g, b, a, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    private static void face(VertexConsumer out, Matrix4f pose, Vector3f c, int cy, int kind, int rad, int par,
            float r, float g, float b, float a,
            float ax, float ay, float az, float bx, float by, float bz, float cx, float cyy, float cz, float dx, float dy, float dz) {
        // Listed counter-clockwise from outside (outward), so written backwards: inward.
        decalVertex(out, pose, c, cy, kind, rad, par, r, g, b, a, ax, ay, az);
        decalVertex(out, pose, c, cy, kind, rad, par, r, g, b, a, dx, dy, dz);
        decalVertex(out, pose, c, cy, kind, rad, par, r, g, b, a, cx, cyy, cz);
        decalVertex(out, pose, c, cy, kind, rad, par, r, g, b, a, bx, by, bz);
    }

    private static void decalVertex(VertexConsumer out, Matrix4f pose, Vector3f c, int cy, int kind, int rad, int par,
            float r, float g, float b, float a, float x, float y, float z) {
        out.addVertex(pose, x, y, z).setUv(c.x, c.z).setColor(clamp(r), clamp(g), clamp(b), clamp(a))
                .setUv1(cy, kind).setUv2(rad, par);
    }

    private static float clamp(float v) {
        return v < 0.0F ? 0.0F : v > 1.0F ? 1.0F : v;
    }
}

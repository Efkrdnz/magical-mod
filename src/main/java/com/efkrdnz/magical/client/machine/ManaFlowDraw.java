package com.efkrdnz.magical.client.machine;

import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The quads of {@code rendertype_mana_flow}: a cell's column, a turret's orb and its thread. Each kind is
 * told apart in the shader by where its u starts, and each faces the eye by itself, so nothing here needs
 * the camera but where it is.
 */
public final class ManaFlowDraw {
    /** Mana's own colour: a pale cyan. */
    public static final int MANA = 0x63D8FF;

    private ManaFlowDraw() {
    }

    public static VertexConsumer buffer(MultiBufferSource buffers) {
        return DeferredWorldShaders.buffer(buffers, MagicalRenderTypes.manaFlow());
    }

    /** Where the eye is, in the pose's own space: the inverse of the pose applied to its origin. */
    public static Vector3f eye(Matrix4f pose) {
        return new Matrix4f(pose).invert().transformPosition(new Vector3f());
    }

    /** A column of mana from y0 up to y1 inside the box, open-topped by a lit meniscus. */
    public static void column(VertexConsumer out, Matrix4f pose, float x0, float z0, float x1, float z1, float y0, float y1, int rgb, float alpha) {
        if (y1 <= y0) {
            return;
        }
        float[] c = colour(rgb);
        float[][] corners = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
        for (int side = 0; side < 4; side++) {
            float[] a = corners[side];
            float[] b = corners[(side + 1) % 4];
            float u0 = side * 0.25F;
            float u1 = u0 + 0.25F;
            vertex(out, pose, a[0], y0, a[1], u0, 0.0F, c, alpha);
            vertex(out, pose, b[0], y0, b[1], u1, 0.0F, c, alpha);
            vertex(out, pose, b[0], y1, b[1], u1, 1.0F, c, alpha);
            vertex(out, pose, a[0], y1, a[1], u0, 1.0F, c, alpha);
        }
        vertex(out, pose, x0, y1, z0, 0.0F, 1.0F, c, alpha);
        vertex(out, pose, x0, y1, z1, 0.25F, 1.0F, c, alpha);
        vertex(out, pose, x1, y1, z1, 0.5F, 1.0F, c, alpha);
        vertex(out, pose, x1, y1, z0, 0.75F, 1.0F, c, alpha);
    }

    /** A sphere of light at a point, drawn on a square turned to the eye. */
    public static void orb(VertexConsumer out, Matrix4f pose, Vector3f eye, Vector3f at, float radius, int rgb, float alpha) {
        Vector3f toEye = new Vector3f(eye).sub(at);
        if (toEye.lengthSquared() < 1.0E-6F) {
            return;
        }
        toEye.normalize();
        Vector3f right = new Vector3f(toEye).cross(Math.abs(toEye.y) > 0.95F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0)).normalize().mul(radius);
        Vector3f up = new Vector3f(right).cross(toEye).normalize().mul(radius);
        float[] c = colour(rgb);
        vertex(out, pose, at.x - right.x - up.x, at.y - right.y - up.y, at.z - right.z - up.z, 2.0F, 0.0F, c, alpha);
        vertex(out, pose, at.x + right.x - up.x, at.y + right.y - up.y, at.z + right.z - up.z, 3.0F, 0.0F, c, alpha);
        vertex(out, pose, at.x + right.x + up.x, at.y + right.y + up.y, at.z + right.z + up.z, 3.0F, 1.0F, c, alpha);
        vertex(out, pose, at.x - right.x + up.x, at.y - right.y + up.y, at.z - right.z + up.z, 2.0F, 1.0F, c, alpha);
    }

    /** A ribbon from one point to another, turned about its own length to the eye. */
    public static void thread(VertexConsumer out, Matrix4f pose, Vector3f eye, Vector3f from, Vector3f to, float width, int rgb, float alpha) {
        Vector3f along = new Vector3f(to).sub(from);
        float length = along.length();
        if (length < 1.0E-3F) {
            return;
        }
        Vector3f middle = new Vector3f(from).add(to).mul(0.5F);
        Vector3f side = new Vector3f(along).cross(new Vector3f(eye).sub(middle));
        if (side.lengthSquared() < 1.0E-8F) {
            return;
        }
        side.normalize().mul(width * 0.5F);
        float[] c = colour(rgb);
        vertex(out, pose, from.x - side.x, from.y - side.y, from.z - side.z, 4.0F, 0.0F, c, alpha);
        vertex(out, pose, from.x + side.x, from.y + side.y, from.z + side.z, 5.0F, 0.0F, c, alpha);
        vertex(out, pose, to.x + side.x, to.y + side.y, to.z + side.z, 5.0F, length, c, alpha);
        vertex(out, pose, to.x - side.x, to.y - side.y, to.z - side.z, 4.0F, length, c, alpha);
    }

    private static float[] colour(int rgb) {
        return new float[] {(rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F};
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v, float[] c, float alpha) {
        out.addVertex(pose, x, y, z).setUv(u, v).setColor(c[0], c[1], c[2], alpha);
    }
}

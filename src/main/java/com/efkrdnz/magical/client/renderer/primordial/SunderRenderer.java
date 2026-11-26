package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.SunderShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Sunder's light, read off {@link SunderShape} at this moment. The moving ground itself is
 * {@link MovingGroundMesh}'s; this is everything that glows round it.
 *
 * <ul>
 *   <li>The seam: a standing sheet of white heat along the cut, coming down out of the sky onto it and
 *       then biting into the ground as the split runs out from the middle, with a hairline of light
 *       on the ground that reads even edge-on.</li>
 *   <li>The walls of the chasm, molten where the split has passed, cooling from white through orange to
 *       dark over twenty seconds.</li>
 *   <li>The crash: a ring of light running out over the ground from where each piece lands.</li>
 * </ul>
 */
public final class SunderRenderer {
    /** How high above the ground the seam starts its descent. */
    private static final float SKY = 150.0F;
    private static final float SEAM_FADE = 20.0F;
    private static final float COOL_TICKS = 400.0F;
    private static final float RING_TICKS = 40.0F;
    private static final float RING_REACH = 60.0F;
    private static final int RING_SEGMENTS = 64;
    private static final float[] SEAM = {1.0F, 0.96F, 0.9F};
    private static final float[] DUST = {0.9F, 0.78F, 0.62F};

    private SunderRenderer() {}

    public static final class Frame {
        SunderShape shape;
        float t;
        boolean depth;
    }

    public static SunderShape shape(PrimordialEntity cast) {
        return SunderShape.of(cast.perk(), cast.radius(), cast.duration(), cast.angle());
    }

    public static AABB reach(PrimordialEntity cast) {
        SunderShape shape = shape(cast);
        double across = shape.extent() + RING_REACH + 4.0D;
        Vec3 at = cast.position();
        return new AABB(at.x - across, at.y - SunderShape.CHASM_DEPTH - 4.0D, at.z - across,
                at.x + across, at.y + SKY + 10.0D, at.z + across);
    }

    public static void extract(PrimordialEntity cast, Frame frame, float partial) {
        frame.shape = shape(cast);
        frame.t = cast.ageAt(cast.level().getGameTime()) + partial;
        frame.depth = PrimordialDepth.valid();
    }

    public static void render(Frame frame, PoseStack poseStack, MultiBufferSource buffers) {
        SunderShape shape = frame.shape;
        if (shape == null || frame.t < 0.0F) {
            return;
        }
        Matrix4f pose = poseStack.last().pose();
        Vector3f eye = PrimordialPaint.eye(pose);
        if (frame.depth) {
            decals(frame, shape, pose, DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.decal()));
        }
        VertexConsumer glow = DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.glow());
        seam(frame, shape, pose, eye, glow);
    }

    /** The molten walls and the crash rings. */
    private static void decals(Frame frame, SunderShape shape, Matrix4f pose, VertexConsumer out) {
        float t = frame.t;
        float opened = (float) shape.opened(t);
        if (opened > 0.0F) {
            float cool = Mth.clamp((t - SunderShape.SEAM_TICKS - SunderShape.OPEN_TICKS) / COOL_TICKS, 0.0F, 1.0F);
            float strength = 1.0F - Mth.clamp((t - shape.length()) / 200.0F, 0.0F, 1.0F);
            float depth = -SunderShape.CHASM_DEPTH - 2.0F;
            if (shape.layout() == SunderShape.Layout.RING) {
                float half = (float) (SunderShape.RING_RADIUS + SunderShape.WIDTH + 3.0D);
                PrimordialPaint.decal(out, pose, new Vector3f(), new Vector3f(-half, depth, -half), new Vector3f(half, 3.0F, half),
                        PrimordialPaint.MOLTEN_RING, (float) SunderShape.RING_RADIUS, cool,
                        (float) shape.ux() * 0.5F + 0.5F, opened, (float) shape.uz() * 0.5F + 0.5F, strength);
            } else {
                float half = (float) (shape.half() + SunderShape.WIDTH + 3.0D);
                line(out, pose, shape.ux(), shape.uz(), half, depth, (float) shape.half(), cool, opened, strength);
                if (shape.layout() == SunderShape.Layout.CROSS) {
                    line(out, pose, shape.fx(), shape.fz(), half, depth, (float) shape.half(), cool, opened, strength);
                }
            }
        }
        if (shape.severance()) {
            return;
        }
        for (int p = 0; p < shape.pieces(); p++) {
            float since = t - shape.landAt(p);
            if (since < 0.0F || since >= RING_TICKS) {
                continue;
            }
            float k = since / RING_TICKS;
            float radius = (float) (shape.pieceReach() * 0.6D) + RING_REACH * (1.0F - (1.0F - k) * (1.0F - k));
            Vector3f c = new Vector3f((float) shape.x(shape.centreS(p), shape.centreA(p)), 0.0F,
                    (float) shape.z(shape.centreS(p), shape.centreA(p)));
            float half = radius * 1.12F + 3.0F;
            PrimordialPaint.decal(out, pose, c, new Vector3f(c.x - half, -10.0F, c.z - half), new Vector3f(c.x + half, 10.0F, c.z + half),
                    PrimordialPaint.RING, radius, 1.0F - k, DUST[0], DUST[1], DUST[2], 1.0F);
        }
    }

    private static void line(VertexConsumer out, Matrix4f pose, double ux, double uz, float half, float depth, float length,
            float cool, float opened, float strength) {
        PrimordialPaint.decal(out, pose, new Vector3f(), new Vector3f(-half, depth, -half), new Vector3f(half, 3.0F, half),
                PrimordialPaint.MOLTEN_LINE, length, cool, (float) ux * 0.5F + 0.5F, opened, (float) uz * 0.5F + 0.5F, strength);
    }

    /** The seam: down out of the sky onto the cut, then into the ground as the split runs out. */
    private static void seam(Frame frame, SunderShape shape, Matrix4f pose, Vector3f eye, VertexConsumer out) {
        float t = frame.t;
        float end = SunderShape.SEAM_TICKS + SunderShape.OPEN_TICKS;
        if (t >= end + SEAM_FADE) {
            return;
        }
        float fade = t < end ? 1.0F : 1.0F - (t - end) / SEAM_FADE;
        float bottom;
        float reach;
        float height;
        if (t < SunderShape.SEAM_TICKS) {
            // Coming down: its blinding edge leads, a fading tail above it.
            float k = t / SunderShape.SEAM_TICKS;
            bottom = SKY * (1.0F - k * k);
            reach = 1.0F;
            height = 26.0F;
        } else {
            // Landed: the edge sits in the cut as it runs out, the tail shrinking to a lip of flame.
            float since = (t - SunderShape.SEAM_TICKS) / 6.0F;
            bottom = -1.0F;
            reach = Math.max(0.12F, (float) shape.opened(t));
            height = 3.0F + 11.0F * fade * (1.0F - 0.5F * Math.min(1.0F, since));
        }
        float top = bottom + height;
        float a = fade * (t < SunderShape.SEAM_TICKS ? 0.55F + 0.45F * t / SunderShape.SEAM_TICKS : 1.0F);
        if (shape.layout() == SunderShape.Layout.RING) {
            float r = (float) SunderShape.RING_RADIUS;
            for (int i = 0; i < RING_SEGMENTS; i++) {
                float u0 = (float) i / RING_SEGMENTS;
                float u1 = (float) (i + 1) / RING_SEGMENTS;
                double[] p0 = ringPoint(shape, r, u0);
                double[] p1 = ringPoint(shape, r, u1);
                float along = Math.min(Math.abs(u0 - 0.5F), Math.abs(u1 - 0.5F)) * 2.0F;
                if (1.0F - along > reach) {
                    continue;
                }
                // u runs along the ring well inside the ends' fade, so the flame tongues differ round it.
                PrimordialPaint.plane(out, pose, (float) p0[0], (float) p0[1], (float) p1[0], (float) p1[1], bottom, top,
                        -0.8F + 1.6F * u0, -0.8F + 1.6F * u1, PrimordialPaint.SEAM, SEAM[0], SEAM[1], SEAM[2], a);
            }
            return;
        }
        cut(out, pose, eye, shape, shape.ux(), shape.uz(), reach, bottom, top, a, t);
        if (shape.layout() == SunderShape.Layout.CROSS) {
            cut(out, pose, eye, shape, shape.fx(), shape.fz(), reach, bottom, top, a, t);
        }
    }

    /** A point on the ring, {@code u} of the way round from the far side, so 0.5 is the side nearest the caster. */
    private static double[] ringPoint(SunderShape shape, float r, float u) {
        double angle = u * Math.PI * 2.0D;
        double s = Math.sin(angle) * r;
        double a = Math.cos(angle) * r;
        return new double[] {shape.x(s, a), shape.z(s, a)};
    }

    private static void cut(VertexConsumer out, Matrix4f pose, Vector3f eye, SunderShape shape, double ux, double uz, float reach,
            float bottom, float top, float a, float t) {
        float length = (float) shape.half() * reach;
        float x0 = (float) (-ux * length);
        float z0 = (float) (-uz * length);
        float x1 = (float) (ux * length);
        float z1 = (float) (uz * length);
        PrimordialPaint.plane(out, pose, x0, z0, x1, z1, bottom, top, -1.0F, 1.0F, PrimordialPaint.SEAM, SEAM[0], SEAM[1], SEAM[2], a);
        if (t >= SunderShape.SEAM_TICKS - 2.0F) {
            float y = 0.15F;
            PrimordialPaint.beam(out, pose, eye, new Vector3f(x0, y, z0), new Vector3f(x1, y, z1), 0.45F,
                    PrimordialPaint.BEAM, SEAM[0], SEAM[1], SEAM[2], a);
        }
    }
}

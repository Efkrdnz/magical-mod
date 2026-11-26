package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.primordial.shape.GenesisIslands;
import com.efkrdnz.magical.magic.primordial.shape.GenesisNeedles;
import com.efkrdnz.magical.magic.primordial.shape.GenesisShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Genesis's light, read off {@link GenesisShape} at this moment. The land itself is real blocks; this is
 * what glows on and over it.
 *
 * <ul>
 *   <li>The omen: cracks run out over the ground from the aim, lit green from beneath, and split open
 *       as the law begins, then fade as the land rises over them.</li>
 *   <li>The rise: a curtain of moss-gold aurora turning slowly over the climbing peak, the first life,
 *       gone once the mountain stands.</li>
 *   <li>The regrowth: a line of light runs down the finished slopes like a contour on a map, and the
 *       ground it passes turns green.</li>
 *   <li>The Spire: a glint riding its tip all the way up, and a flash and a column of light when it
 *       arrives.</li>
 * </ul>
 */
public final class GenesisRenderer {
    private static final float CRACK_FADE = 40.0F;
    private static final float AURORA_IN = 30.0F;
    private static final float AURORA_OUT = 60.0F;
    private static final int AURORA_SEGMENTS = 40;
    private static final float AURORA_ARC = 5.2F;
    private static final float TIP_FLASH = 24.0F;
    private static final float[] GLINT = {0.85F, 1.0F, 0.7F};
    private static final float[] TIP = {1.0F, 0.92F, 0.75F};

    private GenesisRenderer() {}

    public static final class Frame {
        GenesisShape shape;
        boolean mountain;
        float extent;
        float t;
        /** The aim's block top, relative to the entity. */
        float floor;
        /** The middle of the aim's block, relative to the entity. */
        float midX;
        float midZ;
        boolean depth;
    }

    public static AABB reach(PrimordialEntity cast) {
        double across = extent(cast) + 6.0D;
        double up = cast.movingGround() != null ? GenesisIslands.CAP_UP + 110.0D : "wildwood".equals(cast.perk()) ? 130.0D
                : cast.genesis().peak() + 60.0D;
        Vec3 at = cast.position();
        return new AABB(at.x - across, at.y - 16.0D, at.z - across, at.x + across, at.y + up, at.z + across);
    }

    private static double extent(PrimordialEntity cast) {
        if (cast.movingGround() != null) {
            return cast.movingGround().extent();
        }
        if ("wildwood".equals(cast.perk())) {
            return cast.grove().extent();
        }
        return "spire".equals(cast.perk()) ? GenesisNeedles.extentFor(cast.genesis().radius(), cast.radius()) : cast.genesis().extent();
    }

    public static void extract(PrimordialEntity cast, Frame frame, float partial) {
        frame.shape = cast.genesis();
        frame.mountain = cast.kind() == PrimordialRules.Kind.GENESIS && cast.movingGround() == null && !"wildwood".equals(cast.perk());
        frame.extent = (float) extent(cast);
        frame.t = cast.ageAt(cast.level().getGameTime()) + partial;
        frame.floor = (float) (cast.blockPosition().getY() - cast.getY());
        frame.midX = (float) (cast.blockPosition().getX() + 0.5D - cast.getX());
        frame.midZ = (float) (cast.blockPosition().getZ() + 0.5D - cast.getZ());
        frame.depth = PrimordialDepth.valid();
    }

    public static void render(Frame frame, PoseStack poseStack, MultiBufferSource buffers) {
        if (frame.shape == null || frame.t < -PrimordialRules.OMEN) {
            return;
        }
        Matrix4f pose = poseStack.last().pose();
        if (frame.depth) {
            VertexConsumer decals = DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.decal());
            cracks(frame, pose, decals);
            if (frame.mountain) {
                contour(frame, pose, decals);
            }
        }
        if (!frame.mountain) {
            return;
        }
        Vector3f eye = PrimordialPaint.eye(pose);
        VertexConsumer glow = DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.glow());
        if (frame.shape.form() == GenesisShape.Form.SPIRE) {
            tip(frame, pose, eye, glow);
        } else {
            aurora(frame, pose, glow);
        }
    }

    /** The omen's cracks: running out over the omen, splitting as the law begins, fading as the land covers them. */
    private static void cracks(Frame frame, Matrix4f pose, VertexConsumer out) {
        float t = frame.t;
        float omen = PrimordialRules.OMEN;
        if (t > CRACK_FADE) {
            return;
        }
        float run = Mth.clamp((t + omen) / (omen * 0.85F), 0.0F, 1.0F);
        float front = 1.0F - (1.0F - run) * (1.0F - run);
        float split = Mth.clamp(t / 20.0F, 0.0F, 1.0F);
        float strength = t < 0.0F ? 0.35F + 0.65F * (t + omen) / omen : 1.0F - t / CRACK_FADE;
        float half = frame.extent + 2.0F;
        float y = frame.floor;
        PrimordialPaint.decal(out, pose, new Vector3f(0.0F, y, 0.0F), new Vector3f(-half, y - 10.0F, -half), new Vector3f(half, y + 8.0F, half),
                PrimordialPaint.CRACKS, frame.extent, front, split, 0.0F, 0.0F, strength);
    }

    /** The contour running down the finished slopes, at the height the regrowth has reached. */
    private static void contour(Frame frame, Matrix4f pose, VertexConsumer out) {
        double level = frame.shape.contour(frame.t);
        if (Double.isNaN(level)) {
            return;
        }
        float y = frame.floor + (float) (frame.shape.peak() * level) + 1.0F;
        float life = (float) Math.min(1.0D, Math.min(level, 1.0D - level) * 8.0D + 0.35D);
        float half = frame.extent + 2.0F;
        PrimordialPaint.decal(out, pose, new Vector3f(0.0F, y, 0.0F), new Vector3f(-half, y - 3.0F, -half), new Vector3f(half, y + 8.0F, half),
                PrimordialPaint.CONTOUR, frame.extent, life, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** The aurora: two ribbons of light turning slowly over the climbing peak. */
    private static void aurora(Frame frame, Matrix4f pose, VertexConsumer out) {
        GenesisShape shape = frame.shape;
        float t = frame.t;
        float end = shape.rise() + AURORA_OUT;
        if (t < 0.0F || t > end) {
            return;
        }
        float in = Mth.clamp(t / AURORA_IN, 0.0F, 1.0F);
        float fade = t < shape.rise() ? 1.0F : 1.0F - (t - shape.rise()) / AURORA_OUT;
        float a = in * fade * 0.9F;
        float grown = (float) shape.grown(t);
        float peakY = frame.floor + (float) shape.peak() * grown + 3.0F;
        float span = (float) shape.radius() * 0.28F + 6.0F;
        ribbon(out, pose, t, peakY, span, 46.0F * (0.55F + 0.45F * grown), 0.0F, a);
        ribbon(out, pose, t, peakY + 8.0F, span * 1.5F, 34.0F * (0.55F + 0.45F * grown), 2.4F, a * 0.6F);
    }

    private static void ribbon(VertexConsumer out, Matrix4f pose, float t, float bottom, float span, float height, float phase, float a) {
        float turn = t * 0.004F + phase;
        for (int i = 0; i < AURORA_SEGMENTS; i++) {
            float u0 = (float) i / AURORA_SEGMENTS;
            float u1 = (float) (i + 1) / AURORA_SEGMENTS;
            float b0 = turn + AURORA_ARC * u0;
            float b1 = turn + AURORA_ARC * u1;
            float r0 = span * (1.0F + 0.22F * Mth.sin(b0 * 3.0F + t * 0.02F + phase));
            float r1 = span * (1.0F + 0.22F * Mth.sin(b1 * 3.0F + t * 0.02F + phase));
            float lift0 = 3.0F * Mth.sin(b0 * 2.0F - t * 0.015F);
            float lift1 = 3.0F * Mth.sin(b1 * 2.0F - t * 0.015F);
            float y0 = bottom + (lift0 + lift1) * 0.5F;
            PrimordialPaint.plane(out, pose, Mth.cos(b0) * r0, Mth.sin(b0) * r0, Mth.cos(b1) * r1, Mth.sin(b1) * r1, y0, y0 + height,
                    -1.0F + 2.0F * u0, -1.0F + 2.0F * u1, PrimordialPaint.AURORA, 1.0F, 1.0F, 1.0F, a);
        }
    }

    /** The Spire's tip: a glint riding it up, then a flash and a column of light where it stops. */
    private static void tip(Frame frame, Matrix4f pose, Vector3f eye, VertexConsumer out) {
        GenesisShape shape = frame.shape;
        // The great spire waits for the sweep and the stabs before it climbs.
        float t = frame.t - GenesisNeedles.STAB_AT;
        float rise = shape.rise();
        if (t < 0.0F || t > rise + TIP_FLASH) {
            return;
        }
        float y = frame.floor + (float) shape.peak() * (float) shape.grown(t) + 1.5F;
        Vector3f at = new Vector3f(frame.midX, y, frame.midZ);
        // Sized by distance as well, so the tip reads as a star from the foot of a needle three hundred blocks tall.
        float far = eye.distance(at);
        if (t < rise) {
            PrimordialPaint.billboard(out, pose, eye, at, Math.max(3.5F, far * 0.03F), PrimordialPaint.SPARK, GLINT[0], GLINT[1], GLINT[2], 0.9F);
            return;
        }
        float k = 1.0F - (t - rise) / TIP_FLASH;
        PrimordialPaint.billboard(out, pose, eye, at, (14.0F * k + 4.0F) * Math.max(1.0F, far / 80.0F), PrimordialPaint.FLASH,
                TIP[0], TIP[1], TIP[2], k);
        PrimordialPaint.beam(out, pose, eye, at, new Vector3f(frame.midX, y + 120.0F, frame.midZ), 1.6F * k + 0.3F,
                PrimordialPaint.SHAFT, TIP[0], TIP[1], TIP[2], k * 0.8F);
    }
}

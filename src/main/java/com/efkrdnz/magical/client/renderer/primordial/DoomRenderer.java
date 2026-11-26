package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DoomShape;
import com.efkrdnz.magical.magic.service.Bodies;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Doom as the client sees it, every piece read off {@link DoomShape} at this moment so it is the
 * same star the server drops and the same sphere the ground loses.
 *
 * <ul>
 *   <li>The star: a black hole on a billboard (rendertype_primordial_star), a pinprick through the
 *       omen, growing as it falls, swallowed into the ground as it lands.</li>
 *   <li>Its shadow: a disc of ink with crawling edges laid on the terrain, darkening as it comes;
 *       every living body under it wears a ring of turning dashes at its feet.</li>
 *   <li>The ground rising to meet it: blocks of the real ground under it, torn up and spiralling into
 *       the black through the last part of the fall.</li>
 *   <li>The landing: a flash and a column of light, then a ring running out over the ground.</li>
 *   <li>The erasure: an opaque sphere of the void growing from the impact. It is held until this
 *       client has seen the ground under it finished ({@link PrimordialEntity#groundSeenAt}), then
 *       burns away into flakes, and the surfaces of the wound go on wearing the void, fading.</li>
 * </ul>
 */
public final class DoomRenderer {
    private static final int FRAGMENTS_PER_STAR = 22;
    private static final int MAX_MARKS = 24;
    private static final float FRAGMENT_CYCLE = 46.0F;
    /** The fall past which the ground starts rising into the star. */
    private static final float FRAGMENTS_FROM = 0.5F;
    private static final float DISSOLVE_TICKS = 30.0F;
    private static final float FLASH_TICKS = 12.0F;
    private static final float RING_TICKS = 50.0F;
    /** Half the billboard in shadow radii; the shader fades the disc out before it. */
    private static final float STAR_EXTENT = 6.0F;

    private static final float[] VIOLET = {0.85F, 0.70F, 1.0F};
    private static final float[] INK = {0.62F, 0.38F, 0.95F};

    private DoomRenderer() {}

    /** What a frame of Doom needs, copied out of the entity and the level. */
    public static final class Frame {
        DoomShape shape;
        float t;
        float floorDepth;
        boolean depth;
        final float[] dissolve = new float[8];
        final float[] markX = new float[MAX_MARKS];
        final float[] markY = new float[MAX_MARKS];
        final float[] markZ = new float[MAX_MARKS];
        final float[] markR = new float[MAX_MARKS];
        final float[] markStrength = new float[MAX_MARKS];
        int marks;
        final BlockState[] fragState = new BlockState[FRAGMENTS_PER_STAR * DoomShape.STARFALL_COUNT];
        final float[] fragX = new float[FRAGMENTS_PER_STAR * DoomShape.STARFALL_COUNT];
        final float[] fragY = new float[FRAGMENTS_PER_STAR * DoomShape.STARFALL_COUNT];
        final float[] fragZ = new float[FRAGMENTS_PER_STAR * DoomShape.STARFALL_COUNT];
        final float[] fragPhase = new float[FRAGMENTS_PER_STAR * DoomShape.STARFALL_COUNT];
        final float[] fragSpin = new float[FRAGMENTS_PER_STAR * DoomShape.STARFALL_COUNT];
        final int[] fragStar = new int[FRAGMENTS_PER_STAR * DoomShape.STARFALL_COUNT];
        final int[] fragLight = new int[FRAGMENTS_PER_STAR * DoomShape.STARFALL_COUNT];
        int fragments;
    }

    /** The shape the synced numbers describe; built fresh, because a client may see them arrive late. */
    public static DoomShape shape(PrimordialEntity cast) {
        return DoomShape.of(cast.perk(), cast.radius(), cast.duration(), cast.angle());
    }

    /** Everything a Doom may draw on: the stars overhead, the shock ring, the wound down to the floor. */
    public static AABB reach(PrimordialEntity cast) {
        DoomShape shape = shape(cast);
        double across = (shape.starfall() ? cast.radius() * 0.65D : 0.0D)
                + Math.max(shape.shadowRadius() * 1.3D, shape.eraseRadius() * 2.6D) + shape.starRadius() * STAR_EXTENT;
        double up = DoomShape.ALTITUDE + shape.starRadius() * STAR_EXTENT;
        double down = Math.max(shape.eraseRadius(), cast.getY() - cast.level().getMinY());
        Vec3 at = cast.position();
        return new AABB(at.x - across, at.y - down, at.z - across, at.x + across, at.y + up, at.z + across);
    }

    public static void extract(PrimordialEntity cast, Frame frame, float partial) {
        Level level = cast.level();
        DoomShape shape = shape(cast);
        frame.shape = shape;
        frame.t = cast.ageAt(level.getGameTime()) + partial;
        frame.floorDepth = (float) (cast.getY() - level.getMinY());
        frame.depth = PrimordialDepth.valid();
        int clock = cast.groundClock();
        for (int i = 0; i < shape.stars(); i++) {
            int finished = shape.impact(i) + DoomShape.ERASE_TICKS;
            if (cast.groundSeenAt[i] < 0 && frame.t >= finished && clock >= finished) {
                cast.groundSeenAt[i] = (int) frame.t;
            }
            frame.dissolve[i] = cast.groundSeenAt[i] < 0 ? 0.0F
                    : Mth.clamp((frame.t - cast.groundSeenAt[i]) / DISSOLVE_TICKS, 0.0F, 1.0F);
        }
        Vec3 origin = cast.getPosition(partial);
        marks(cast, frame, shape, origin, partial);
        fragments(cast, frame, shape, origin);
    }

    /** Every body under a shadow, while the star that casts it is still falling. */
    private static void marks(PrimordialEntity cast, Frame frame, DoomShape shape, Vec3 origin, float partial) {
        frame.marks = 0;
        int seed = cast.mark();
        for (int i = 0; i < shape.stars() && frame.t >= 0.0F; i++) {
            float shadow = (float) shape.shadow(i, frame.t);
            if (shadow < 0.05F || frame.t >= shape.impact(i)) {
                continue;
            }
            double cx = origin.x + shape.offsetX(i);
            double cz = origin.z + shape.offsetZ(i);
            double reach = shape.shadowRadius();
            AABB box = new AABB(cx - reach, origin.y - shape.eraseRadius() - 4.0D, cz - reach,
                    cx + reach, origin.y + shape.eraseRadius() + 12.0D, cz + reach);
            for (LivingEntity body : Bodies.of(cast.level(), LivingEntity.class, box,
                    body -> body.isAlive() && !body.isSpectator() && !cast.exempts(body.getId()))) {
                if (frame.marks >= MAX_MARKS) {
                    return;
                }
                Vec3 feet = body.getPosition(partial);
                if (Math.hypot(feet.x - cx, feet.z - cz) > reach) {
                    continue;
                }
                int m = frame.marks++;
                frame.markX[m] = (float) (feet.x - origin.x);
                frame.markY[m] = (float) (feet.y - origin.y);
                frame.markZ[m] = (float) (feet.z - origin.z);
                frame.markR[m] = body.getBbWidth() * 0.75F + 0.35F;
                frame.markStrength[m] = body.getId() == seed ? 1.0F : Math.min(1.0F, shadow * 1.6F);
            }
        }
    }

    /** Pieces of the real ground under each star, picked fresh every cycle, rising through the last of its fall. */
    private static void fragments(PrimordialEntity cast, Frame frame, DoomShape shape, Vec3 origin) {
        frame.fragments = 0;
        Level level = cast.level();
        for (int i = 0; i < shape.stars(); i++) {
            float fall = (float) shape.fall(i, Math.max(0.0F, frame.t));
            if (frame.t < 0.0F || fall < FRAGMENTS_FROM || frame.t >= shape.impact(i)) {
                continue;
            }
            int live = Math.round(FRAGMENTS_PER_STAR * smooth((fall - FRAGMENTS_FROM) / 0.3F));
            float spread = (float) shape.shadowRadius() * 0.75F;
            for (int j = 0; j < live; j++) {
                float offset = hash(i * 131 + j * 7) * FRAGMENT_CYCLE;
                float run = frame.t + offset;
                int cycle = (int) Math.floor(run / FRAGMENT_CYCLE);
                float phase = (run - cycle * FRAGMENT_CYCLE) / FRAGMENT_CYCLE;
                int key = i * 7919 + j * 104729 + cycle * 15485863;
                float angle = hash(key) * Mth.TWO_PI;
                float dist = Mth.sqrt(hash(key + 1)) * spread;
                double gx = origin.x + shape.offsetX(i) + Mth.cos(angle) * dist;
                double gz = origin.z + shape.offsetZ(i) + Mth.sin(angle) * dist;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(gx), Mth.floor(gz)) - 1;
                BlockPos at = new BlockPos(Mth.floor(gx), top, Mth.floor(gz));
                BlockState state = level.getBlockState(at);
                if (state.isAir() || state.getRenderShape() != RenderShape.MODEL) {
                    continue;
                }
                int f = frame.fragments++;
                frame.fragState[f] = state;
                frame.fragX[f] = (float) (gx - origin.x);
                frame.fragY[f] = (float) (top + 1.0D - origin.y);
                frame.fragZ[f] = (float) (gz - origin.z);
                frame.fragPhase[f] = phase;
                frame.fragSpin[f] = hash(key + 2);
                frame.fragStar[f] = i;
                frame.fragLight[f] = LevelRenderer.getLightColor(level, at.above());
            }
        }
    }

    public static void render(Frame frame, PoseStack poseStack, MultiBufferSource buffers) {
        DoomShape shape = frame.shape;
        if (shape == null) {
            return;
        }
        Matrix4f pose = poseStack.last().pose();
        Vector3f eye = PrimordialPaint.eye(pose);
        if (frame.depth) {
            decals(frame, shape, pose, DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.decal()));
        }
        VertexConsumer shell = DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.voidShell());
        for (int i = 0; i < shape.stars(); i++) {
            shell(frame, shape, i, pose, shell);
        }
        VertexConsumer star = DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.star());
        for (int i = 0; i < shape.stars(); i++) {
            star(frame, shape, i, pose, eye, star);
        }
        VertexConsumer glow = DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.glow());
        for (int i = 0; i < shape.stars(); i++) {
            landing(frame, shape, i, pose, eye, glow);
        }
        fragments(frame, shape, poseStack, buffers);
    }

    private static void decals(Frame frame, DoomShape shape, Matrix4f pose, VertexConsumer out) {
        float erase = (float) shape.eraseRadius();
        float shadowR = (float) shape.shadowRadius();
        for (int i = 0; i < shape.stars(); i++) {
            Vector3f c = new Vector3f((float) shape.offsetX(i), 0.0F, (float) shape.offsetZ(i));
            float shadow = frame.t < 0.0F ? 0.0F : (float) shape.shadow(i, frame.t);
            if (shadow > 0.01F) {
                float half = shadowR * 1.12F;
                PrimordialPaint.decal(out, pose, c, new Vector3f(c.x - half, -erase - 8.0F, c.z - half),
                        new Vector3f(c.x + half, 48.0F, c.z + half), PrimordialPaint.SHADOW, shadowR, shadow,
                        VIOLET[0], VIOLET[1], VIOLET[2], 1.0F);
            }
            float since = frame.t - shape.impact(i);
            if (since >= 0.0F && since < RING_TICKS) {
                float k = since / RING_TICKS;
                float radius = erase * (0.85F + 1.65F * (1.0F - (1.0F - k) * (1.0F - k)));
                float half = radius * 1.12F + 3.0F;
                PrimordialPaint.decal(out, pose, c, new Vector3f(c.x - half, -10.0F, c.z - half),
                        new Vector3f(c.x + half, 10.0F, c.z + half), PrimordialPaint.RING, radius, 1.0F - k,
                        VIOLET[0], VIOLET[1], VIOLET[2], 1.0F);
            }
            float wound = (float) shape.wound(i, frame.t);
            if (wound > 0.01F) {
                float half = erase + 2.5F;
                PrimordialPaint.decal(out, pose, c, new Vector3f(c.x - half, -frame.floorDepth - 1.0F, c.z - half),
                        new Vector3f(c.x + half, 4.0F, c.z + half), PrimordialPaint.WOUND, erase, wound,
                        INK[0], INK[1], INK[2], 1.0F);
            }
        }
        for (int m = 0; m < frame.marks; m++) {
            Vector3f c = new Vector3f(frame.markX[m], frame.markY[m], frame.markZ[m]);
            float half = frame.markR[m] + 0.3F;
            PrimordialPaint.decal(out, pose, c, new Vector3f(c.x - half, c.y - 1.5F, c.z - half),
                    new Vector3f(c.x + half, c.y + 1.5F, c.z + half), PrimordialPaint.MARK, frame.markR[m], frame.markStrength[m],
                    VIOLET[0], VIOLET[1], VIOLET[2], 1.0F);
        }
    }

    /** The sphere of nothing, from the landing until it has burned away. */
    private static void shell(Frame frame, DoomShape shape, int i, Matrix4f pose, VertexConsumer out) {
        float since = frame.t - shape.impact(i);
        if (since < 0.0F || frame.dissolve[i] >= 1.0F) {
            return;
        }
        float erase = (float) shape.eraseRadius();
        float front = (float) Math.max(0.4D, shape.front(i, frame.t));
        float grown = front / erase;
        float heat = 1.0F - grown * grown * grown;
        int slices = erase > 20.0F ? 48 : 28;
        PrimordialPaint.sphere(out, pose, new Vector3f((float) shape.offsetX(i), 0.0F, (float) shape.offsetZ(i)), front,
                slices, slices / 2, frame.dissolve[i], heat, frame.depth ? 1.0F : 0.0F, 1.0F);
    }

    /** The star: a pinprick in the omen, the black falling, swallowed by the ground as it lands. */
    private static void star(Frame frame, DoomShape shape, int i, Matrix4f pose, Vector3f eye, VertexConsumer out) {
        float t = Math.max(0.0F, frame.t);
        float scale = starScale(shape, i, frame.t);
        if (scale <= 0.0F) {
            return;
        }
        float vis = starVisibility(shape, i, frame.t);
        float fall = (float) shape.fall(i, t);
        float radius = (float) shape.starRadius() * scale;
        Vector3f at = new Vector3f((float) shape.offsetX(i), (float) shape.height(i, t), (float) shape.offsetZ(i));
        Vector3f toEye = new Vector3f(eye).sub(at);
        float sinE = toEye.lengthSquared() < 1.0E-6F ? 1.0F : toEye.y / toEye.length();
        float heat = fall * fall;
        PrimordialPaint.billboardUp(out, pose, eye, at, radius * STAR_EXTENT, STAR_EXTENT, 0.0F,
                0.5F + 0.5F * sinE, vis, heat, 1.0F);
    }

    /** The landing: a flash at the ground and a column of light thrown up out of it. */
    private static void landing(Frame frame, DoomShape shape, int i, Matrix4f pose, Vector3f eye, VertexConsumer out) {
        float since = frame.t - shape.impact(i);
        if (since < 0.0F || since >= FLASH_TICKS) {
            return;
        }
        float k = since / FLASH_TICKS;
        float erase = (float) shape.eraseRadius();
        Vector3f at = new Vector3f((float) shape.offsetX(i), 1.0F, (float) shape.offsetZ(i));
        float fade = (1.0F - k) * (1.0F - k);
        PrimordialPaint.billboard(out, pose, eye, at, erase * (0.7F + 1.3F * k), PrimordialPaint.FLASH,
                1.0F, 0.92F, 1.0F, fade);
        Vector3f top = new Vector3f(at.x, at.y + erase * 3.0F * (0.4F + k), at.z);
        PrimordialPaint.beam(out, pose, eye, at, top, erase * 0.22F * (1.0F - k), VIOLET[0], VIOLET[1], VIOLET[2], fade);
    }

    /** The ground rising into the star in a tightening spiral, each piece shrinking as it goes in. */
    private static void fragments(Frame frame, DoomShape shape, PoseStack poseStack, MultiBufferSource buffers) {
        if (frame.fragments == 0) {
            return;
        }
        var blocks = Minecraft.getInstance().getBlockRenderer();
        float t = Math.max(0.0F, frame.t);
        for (int f = 0; f < frame.fragments; f++) {
            int i = frame.fragStar[f];
            float p = frame.fragPhase[f];
            float sx = (float) shape.offsetX(i);
            float sz = (float) shape.offsetZ(i);
            float sy = (float) shape.height(i, t);
            float gx = frame.fragX[f] - sx;
            float gz = frame.fragZ[f] - sz;
            float r0 = Mth.sqrt(gx * gx + gz * gz);
            float a0 = (float) Mth.atan2(gz, gx);
            float a = a0 + p * Mth.TWO_PI * 1.5F;
            float r = r0 * (float) Math.pow(1.0F - p, 1.4F);
            float y = Mth.lerp((float) Math.pow(p, 1.6F), frame.fragY[f], sy);
            float size = 0.7F * (1.0F - p * p * p) * (0.6F + 0.4F * frame.fragSpin[f]);
            if (size < 0.03F) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(sx + Mth.cos(a) * r, y, sz + Mth.sin(a) * r);
            poseStack.mulPose(Axis.YP.rotationDegrees(p * 540.0F + frame.fragSpin[f] * 360.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(p * 380.0F * (frame.fragSpin[f] - 0.5F)));
            poseStack.scale(size, size, size);
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            blocks.renderSingleBlock(frame.fragState[f], poseStack, buffers, frame.fragLight[f], OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }

    /**
     * How big star {@code i} is drawn at law time {@code t}, as a share of its full shadow radius: a
     * pinprick through the omen, growing through the first third of the fall, swallowed as it lands.
     */
    public static float starScale(DoomShape shape, int i, float t) {
        float omen = Mth.clamp(1.0F + t / PrimordialEntity.OMEN, 0.0F, 1.0F);
        if (t < 0.0F) {
            return 0.05F + 0.3F * omen * omen;
        }
        float scale = Mth.lerp(smooth((float) shape.fall(i, t) / 0.3F), 0.35F, 1.0F);
        float since = t - shape.impact(i);
        return since < 0.0F ? scale : Math.max(0.0F, scale * (1.0F - since / 10.0F));
    }

    /** How visible star {@code i} is: fading in through the omen, out as it is swallowed. */
    public static float starVisibility(DoomShape shape, int i, float t) {
        if (t < 0.0F) {
            return smooth((1.0F + t / PrimordialEntity.OMEN) / 0.3F);
        }
        float k = Mth.clamp((t - shape.impact(i)) / 10.0F, 0.0F, 1.0F);
        return 1.0F - k * k;
    }

    static float smooth(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }

    /** A hash of an int to 0..1. */
    static float hash(int n) {
        int h = n * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }
}

package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DeepShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Deep as the client sees it, read off {@link DeepShape} at this moment, so the water drawn is the
 * water the server drowns bodies in.
 *
 * <ul>
 *   <li>The sea: a disc tessellated in rings and rolled by the shape's own waves, coloured by how much
 *       water lies behind each pixel (the terrain depth copy), foamed at its rim, lit in the sky's colour
 *       (rendertype_primordial_deep). From below it is a dark ceiling with the sky's window in it.</li>
 *   <li>Its side: a curtain of water standing at the rim from under the ground to the surface.</li>
 *   <li>Under it: shafts of light, and the serpent's shadow circling ({@link DeepFigures}).</li>
 *   <li>The teeth closing on the marked body, the Brine Wall's wave, Undertow's channels: also
 *       {@link DeepFigures}.</li>
 * </ul>
 */
public final class DeepRenderer {
    private static final int SEGMENTS = 96;
    private static final int SHAFTS = 8;
    private static final float SHAFT_CYCLE = 160.0F;
    private static final float[] SHAFT = {0.55F, 0.85F, 0.9F};

    private DeepRenderer() {}

    /** What a frame of the Deep needs, copied out of the entity. */
    public static final class Frame {
        DeepShape shape;
        float t;
        boolean depth;
        float skyR;
        float skyG;
        float skyB;
        boolean marked;
        float markX;
        float markY;
        float markZ;
        float markHeight;
        DeepFigures.Channels channels;
    }

    /** Everything a Deep may draw on: its disc, from under its channels to the top of its wave. */
    public static AABB reach(PrimordialEntity cast) {
        DeepShape shape = cast.deep();
        double across = shape.radius() + 12.0D;
        double up = shape.wall() ? DeepShape.WALL_HEIGHT + 16.0D : DeepShape.DEPTH + 8.0D;
        Vec3 at = cast.position();
        return new AABB(at.x - across, at.y - DeepShape.CHANNEL_DEPTH - 24.0D, at.z - across, at.x + across, at.y + up, at.z + across);
    }

    /** The law time this client is at, including the omen as negative ticks. */
    public static float time(PrimordialEntity cast, float partial) {
        return cast.ageAt(cast.level().getGameTime()) + partial;
    }

    public static void extract(PrimordialEntity cast, Frame frame, float partial) {
        frame.shape = cast.deep();
        frame.t = time(cast, partial);
        frame.depth = PrimordialDepth.valid();
        int sky = ((ClientLevel) cast.level()).getSkyColor(cast.position(), partial);
        frame.skyR = (sky >> 16 & 255) / 255.0F;
        frame.skyG = (sky >> 8 & 255) / 255.0F;
        frame.skyB = (sky & 255) / 255.0F;
        Entity marked = cast.mark() >= 0 ? cast.level().getEntity(cast.mark()) : null;
        frame.marked = marked != null;
        if (marked != null) {
            Vec3 at = marked.getPosition(partial).subtract(cast.getPosition(partial));
            frame.markX = (float) at.x;
            frame.markY = (float) at.y;
            frame.markZ = (float) at.z;
            frame.markHeight = marked.getBbHeight();
        }
        frame.channels = frame.shape.undertow() ? DeepFigures.channels(cast) : null;
    }

    public static void render(Frame frame, PoseStack poseStack, MultiBufferSource buffers) {
        DeepShape shape = frame.shape;
        if (shape == null || frame.t < 0.0F || frame.t > shape.length() + 20.0F) {
            return;
        }
        Matrix4f pose = poseStack.last().pose();
        Vector3f eye = PrimordialPaint.eye(pose);
        VertexConsumer out = DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.deep());
        DeepPaint paint = new DeepPaint(out, pose);
        int depth = frame.depth ? DeepPaint.DEPTH : 0;
        if (shape.sea()) {
            float level = (float) shape.level(frame.t);
            if (level > 0.3F) {
                if (!shape.still()) {
                    DeepFigures.serpent(paint, shape, frame.t);
                }
                DeepFigures.teeth(paint, frame, eye);
                sea(paint, frame, shape, depth | (shape.still() ? DeepPaint.MIRROR : 0));
                curtain(paint, frame, shape);
                shafts(frame, shape, pose, eye, DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.glow()));
            }
        } else if (shape.wall()) {
            DeepFigures.wave(paint, frame, shape);
        } else {
            DeepFigures.teeth(paint, frame, eye);
            DeepFigures.channelWater(paint, frame, shape, depth | DeepPaint.ABYSS);
        }
    }

    /** The sea's surface: rings out from the heart, every vertex on the shape's own waves. */
    private static void sea(DeepPaint paint, Frame frame, DeepShape shape, int flags) {
        float extent = (float) shape.extent(frame.t);
        if (extent < 1.0F) {
            return;
        }
        int rings = Mth.clamp((int) (extent / 3.0F), 10, 48);
        float[] ys = new float[(rings + 1) * (SEGMENTS + 1)];
        float[] crests = new float[ys.length];
        double swell = shape.swell(frame.t);
        double level = shape.level(frame.t);
        for (int i = 0; i <= rings; i++) {
            float rho = extent * ring(i, rings);
            for (int j = 0; j <= SEGMENTS; j++) {
                float a = Mth.TWO_PI * j / SEGMENTS;
                double x = Mth.cos(a) * rho;
                double z = Mth.sin(a) * rho;
                double wave = swell > 0.0D ? shape.wave(x, z, frame.t) : 0.0D;
                ys[i * (SEGMENTS + 1) + j] = (float) (level + wave * swell);
                crests[i * (SEGMENTS + 1) + j] = (float) (Math.max(0.0D, wave / DeepShape.WAVE_AMP - 0.5D) * 2.0D * swell);
            }
        }
        paint.kind(DeepPaint.SURFACE, flags).colour(frame.skyR, frame.skyG, frame.skyB, 1.0F);
        for (int i = 0; i < rings; i++) {
            float r0 = extent * ring(i, rings);
            float r1 = extent * ring(i + 1, rings);
            for (int j = 0; j < SEGMENTS; j++) {
                float a0 = Mth.TWO_PI * j / SEGMENTS;
                float a1 = Mth.TWO_PI * (j + 1) / SEGMENTS;
                seaVertex(paint, ys, crests, i, j, r0, a0, extent);
                seaVertex(paint, ys, crests, i + 1, j, r1, a0, extent);
                seaVertex(paint, ys, crests, i + 1, j + 1, r1, a1, extent);
                seaVertex(paint, ys, crests, i, j + 1, r0, a1, extent);
            }
        }
    }

    /** Rings packed toward the rim, where the foam and the eye's attention are. */
    private static float ring(int i, int rings) {
        float s = (float) i / rings;
        return 1.0F - (1.0F - s) * (1.0F - s);
    }

    private static void seaVertex(DeepPaint paint, float[] ys, float[] crests, int i, int j, float rho, float a, float extent) {
        float x = Mth.cos(a) * rho;
        float z = Mth.sin(a) * rho;
        int k = i * (SEGMENTS + 1) + j;
        paint.vertex(x, ys[k], z, x, z, rho / extent, crests[k]);
    }

    /** The side of the sea, from under the ground to the surface at the rim. */
    private static void curtain(DeepPaint paint, Frame frame, DeepShape shape) {
        float extent = (float) shape.extent(frame.t);
        if (extent < 2.0F) {
            return;
        }
        float foot = -8.0F;
        paint.kind(DeepPaint.CURTAIN, 0).colour(frame.skyR, frame.skyG, frame.skyB, 1.0F);
        for (int j = 0; j < SEGMENTS; j++) {
            float a0 = Mth.TWO_PI * j / SEGMENTS;
            float a1 = Mth.TWO_PI * (j + 1) / SEGMENTS;
            float x0 = Mth.cos(a0) * extent;
            float z0 = Mth.sin(a0) * extent;
            float x1 = Mth.cos(a1) * extent;
            float z1 = Mth.sin(a1) * extent;
            float top0 = (float) shape.surface(x0, z0, frame.t);
            float top1 = (float) shape.surface(x1, z1, frame.t);
            float u0 = a0 * extent;
            float u1 = a1 * extent;
            paint.vertex(x0, foot, z0, u0, 0.0F, 0.0F, 0.0F);
            paint.vertex(x1, foot, z1, u1, 0.0F, 0.0F, 0.0F);
            paint.vertex(x1, top1, z1, u1, 1.0F, 0.0F, 0.0F);
            paint.vertex(x0, top0, z0, u0, 1.0F, 0.0F, 0.0F);
        }
    }

    /** Shafts of light down through the sea, each coming and going on its own cycle. */
    private static void shafts(Frame frame, DeepShape shape, Matrix4f pose, Vector3f eye, VertexConsumer out) {
        float level = (float) shape.level(frame.t);
        float extent = (float) shape.extent(frame.t);
        float day = Mth.clamp((frame.skyR * 0.3F + frame.skyG * 0.5F + frame.skyB * 0.2F) * 1.6F, 0.15F, 1.0F);
        for (int i = 0; i < SHAFTS; i++) {
            float run = frame.t + DoomRenderer.hash(i * 613 + 7) * SHAFT_CYCLE;
            int cycle = (int) Math.floor(run / SHAFT_CYCLE);
            float phase = (run - cycle * SHAFT_CYCLE) / SHAFT_CYCLE;
            int key = i * 7919 + cycle * 104729;
            float angle = DoomRenderer.hash(key) * Mth.TWO_PI;
            float dist = (0.1F + 0.75F * DoomRenderer.hash(key + 1)) * extent;
            float x = Mth.cos(angle) * dist;
            float z = Mth.sin(angle) * dist;
            float life = Mth.sin(phase * Mth.PI);
            float alpha = 0.07F * day * life * life;
            if (alpha < 0.003F) {
                continue;
            }
            Vector3f top = new Vector3f(x, level, z);
            Vector3f floor = new Vector3f(x + 3.0F, 0.0F, z + 2.0F);
            PrimordialPaint.beam(out, pose, eye, top, floor, 2.2F + 2.0F * DoomRenderer.hash(key + 2), PrimordialPaint.SHAFT,
                    SHAFT[0], SHAFT[1], SHAFT[2], alpha);
        }
    }
}

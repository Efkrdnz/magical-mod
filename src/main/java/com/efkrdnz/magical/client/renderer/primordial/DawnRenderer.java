package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DawnShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Dawn as the client sees it, read off {@link DawnShape} at this moment so it is the sun the server
 * measures shade from.
 *
 * <ul>
 *   <li>The sun: a disc of granulated light with sunspots, prominences and a corona of streamers
 *       (rendertype_primordial_sun), a spark in the omen that swells as the law begins. Black Sun is
 *       the same body eclipsed: a black disc in a white corona.</li>
 *   <li>Shafts of light from the sun to the ground, turning slowly, coming and going.</li>
 *   <li>Its light on the ground: every face within the reach brightened in the sun's colour by how
 *       squarely it faces it, multiplied in so the texture and the light already there show through.</li>
 *   <li>The burn: a ragged white-gold front running out over the terrain from under the sun, embers
 *       glowing in the cracks behind it, and a warm wash on everything inside the reach.</li>
 * </ul>
 */
public final class DawnRenderer {
    /** Half the billboard, in sun radii; the shader fades the corona out before it. */
    public static final float EXTENT = 4.4F;
    private static final int SHAFTS = 9;
    private static final float SHAFT_CYCLE = 140.0F;
    private static final float[] GOLD = {1.0F, 0.72F, 0.36F};
    private static final float[] SHAFT = {1.0F, 0.80F, 0.48F};

    private DawnRenderer() {}

    /** What a frame of Dawn needs, copied out of the entity. */
    public static final class Frame {
        DawnShape shape;
        float t;
        boolean depth;
        float sunX;
        float sunY;
        float sunZ;
        float vis;
        float scale;
        float low;
        float floor;
    }

    public static DawnShape shape(PrimordialEntity cast) {
        return DawnShape.of(cast.perk(), cast.radius(), cast.duration());
    }

    /** Everything a Dawn may draw on: the reach of its burn and the corona of its sun at the top of its arc. */
    public static AABB reach(PrimordialEntity cast) {
        DawnShape shape = shape(cast);
        double corona = shape.sunRadius() * EXTENT;
        double across = shape.radius() * 1.08D + corona + 4.0D;
        double up = DawnShape.PEAK + corona;
        Vec3 at = cast.position();
        return new AABB(at.x - across, at.y - 48.0D, at.z - across, at.x + across, at.y + up, at.z + across);
    }

    /** The law time this client is at, including the omen as negative ticks. */
    public static float time(PrimordialEntity cast, float partial) {
        return cast.ageAt(cast.level().getGameTime()) + partial;
    }

    /** Where the sun stands at {@code t}, relative to the cast; through the omen it waits where it will rise. */
    public static Vec3 sunOffset(DawnShape shape, float t) {
        float s = Math.max(0.0F, t);
        return new Vec3(shape.sunX(s), shape.sunY(s), shape.sunZ(s));
    }

    /** How much of the sun is there: a spark kindling through the omen, the law's own light after. */
    public static float visibility(DawnShape shape, float t) {
        if (t < 0.0F) {
            float omen = Mth.clamp(1.0F + t / PrimordialEntity.OMEN, 0.0F, 1.0F);
            return 0.15F + 0.6F * omen * omen;
        }
        return Math.max((float) shape.intensity(t), t < DawnShape.FADE_TICKS ? 0.75F : 0.0F);
    }

    /** How big the sun is drawn, as a share of its full radius: a spark in the omen, swelling as it rises. */
    public static float scale(float t) {
        if (t < 0.0F) {
            float omen = Mth.clamp(1.0F + t / PrimordialEntity.OMEN, 0.0F, 1.0F);
            return 0.12F + 0.2F * omen;
        }
        float k = Mth.clamp(t / 40.0F, 0.0F, 1.0F);
        return Mth.lerp(k * k * (3.0F - 2.0F * k), 0.32F, 1.0F);
    }

    public static void extract(PrimordialEntity cast, Frame frame, float partial) {
        DawnShape shape = shape(cast);
        frame.shape = shape;
        frame.t = time(cast, partial);
        frame.depth = PrimordialDepth.valid();
        Vec3 sun = sunOffset(shape, frame.t);
        frame.sunX = (float) sun.x;
        frame.sunY = (float) sun.y;
        frame.sunZ = (float) sun.z;
        frame.vis = visibility(shape, frame.t);
        frame.scale = scale(frame.t);
        frame.low = Mth.clamp(1.0F - frame.sunY / 45.0F, 0.0F, 1.0F);
        frame.floor = (float) Math.max(16.0D, Math.min(64.0D, cast.getY() - cast.level().getMinY()));
    }

    public static void render(Frame frame, PoseStack poseStack, MultiBufferSource buffers) {
        DawnShape shape = frame.shape;
        if (shape == null || frame.vis <= 0.0F) {
            return;
        }
        Matrix4f pose = poseStack.last().pose();
        Vector3f eye = PrimordialPaint.eye(pose);
        float light = frame.t < 0.0F ? 0.0F : (float) shape.intensity(frame.t);
        if (frame.depth && !shape.black() && light > 0.0F) {
            sunlight(frame, shape, pose, light, DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.sunlight()));
            burn(frame, shape, pose, light, DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.decal()));
        }
        if (!shape.black() && light > 0.0F) {
            shafts(frame, shape, pose, eye, light, DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.glow()));
        }
        VertexConsumer sun = DeferredWorldShaders.buffer(buffers, PrimordialRenderTypes.sun());
        float radius = (float) shape.sunRadius() * frame.scale;
        PrimordialPaint.billboardUp(sun, pose, eye, new Vector3f(frame.sunX, frame.sunY, frame.sunZ), radius * EXTENT, EXTENT, 0.0F,
                shape.black() ? 1.0F : 0.0F, frame.vis, frame.low, 1.0F);
    }

    /** The sun's light laid on the ground, each face lit by how squarely it faces the sun. */
    private static void sunlight(Frame frame, DawnShape shape, Matrix4f pose, float light, VertexConsumer out) {
        float reach = (float) shape.radius();
        float half = reach * 1.18F + 2.0F;
        float r = 0.5F + frame.sunX / (2.0F * reach);
        float g = frame.sunY / 130.0F;
        float b = 0.5F + frame.sunZ / (2.0F * reach);
        PrimordialPaint.decal(out, pose, new Vector3f(), new Vector3f(-half, -frame.floor, -half), new Vector3f(half, 48.0F, half),
                PrimordialPaint.SUNLIGHT, reach, 0.0F, r, g, b, light);
    }

    /** The burn over the ground: the front, the embers behind it, the wash. */
    private static void burn(Frame frame, DawnShape shape, Matrix4f pose, float light, VertexConsumer out) {
        float reach = (float) shape.radius();
        float half = reach * 1.08F + 2.0F;
        float front = (float) (shape.front(Math.max(0.0F, frame.t)) / reach);
        Vector3f centre = new Vector3f(0.0F, 0.0F, 0.0F);
        PrimordialPaint.decal(out, pose, centre, new Vector3f(-half, -frame.floor, -half), new Vector3f(half, 40.0F, half),
                PrimordialPaint.HEAT, reach, front, GOLD[0], GOLD[1], GOLD[2], light);
    }

    /** Shafts of light from the sun down to the ground, each coming and going on its own cycle. */
    private static void shafts(Frame frame, DawnShape shape, Matrix4f pose, Vector3f eye, float light, VertexConsumer out) {
        Vector3f sun = new Vector3f(frame.sunX, frame.sunY, frame.sunZ);
        float reach = (float) shape.radius();
        float width = (float) shape.sunRadius() * frame.scale * 1.4F;
        for (int i = 0; i < SHAFTS; i++) {
            float run = frame.t + DoomRenderer.hash(i * 977 + 13) * SHAFT_CYCLE;
            int cycle = (int) Math.floor(run / SHAFT_CYCLE);
            float phase = (run - cycle * SHAFT_CYCLE) / SHAFT_CYCLE;
            int key = i * 7919 + cycle * 104729;
            float angle = DoomRenderer.hash(key) * Mth.TWO_PI + frame.t * 0.002F;
            float dist = (0.15F + 0.75F * DoomRenderer.hash(key + 1)) * reach;
            Vector3f ground = new Vector3f(Mth.cos(angle) * dist, 0.0F, Mth.sin(angle) * dist);
            float life = Mth.sin(phase * Mth.PI);
            float alpha = 0.1F * light * life * life;
            if (alpha < 0.004F) {
                continue;
            }
            PrimordialPaint.beam(out, pose, eye, sun, ground, width * (0.7F + 0.6F * DoomRenderer.hash(key + 2)), PrimordialPaint.SHAFT,
                    SHAFT[0], SHAFT[1], SHAFT[2], alpha);
        }
    }
}

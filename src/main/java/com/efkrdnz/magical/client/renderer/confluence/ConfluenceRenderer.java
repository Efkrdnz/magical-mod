package com.efkrdnz.magical.client.renderer.confluence;

import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.Emission;
import com.efkrdnz.magical.client.renderer.confluence.ConfluenceMotion.Lane;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.ConfluenceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws a Confluence from {@link ConfluenceMotion} at this moment, in a unit drawing scaled by the
 * entity's Size, all on the additive {@code confluence()} render type. Spheres are billboards the
 * shader shades as spheres; trails and jets are ribbons turned to the eye. Each quad names its kind
 * in the whole part of its u and a seed in the whole part of its v (rendertype_confluence.fsh).
 */
public final class ConfluenceRenderer extends EntityRenderer<ConfluenceEntity, ConfluenceRenderer.State> {
    // Where each kind's u starts (kind times two); the shader reads it back with floor(u / 2).
    private static final float ORB = 0.0F;
    private static final float CORE = 2.0F;
    private static final float TRAIL = 4.0F;
    private static final float SHELL = 6.0F;
    private static final float FLASH = 8.0F;
    private static final float JET = 10.0F;

    /** One colour per lane: cyan, violet, rose, sea green, azure. */
    private static final int[][] LANE_TINTS = {
        {90, 220, 255}, {185, 120, 255}, {255, 120, 205}, {80, 255, 195}, {120, 160, 255}};
    private static final int[] HEART = {255, 225, 170};

    /** Half a sphere billboard is this many times the sphere's radius, so its glow has room. */
    private static final float ORB_QUAD = 2.4F;
    private static final float CORE_QUAD = 2.2F;
    private static final float SHELL_QUAD = 1.08F;
    private static final int TRAIL_SAMPLES = 9;
    private static final float TRAIL_STEP = 0.02F;
    private static final float JET_WIDTH = 0.17F;
    /** Ticks a new pair takes to fade in at the start of its fall, so it never pops. */
    private static final float FADE_IN_TICKS = 10.0F;

    public ConfluenceRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(ConfluenceEntity entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        return entity.shouldRender(cameraX, cameraY, cameraZ) && frustum.isVisible(entity.cullingBounds());
    }

    @Override
    public void extractRenderState(ConfluenceEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.size = entity.size();
        // A whole number of periods, so the wrap never jumps an orb mid-fall.
        state.time = (entity.level().getGameTime() % 960000L) + partialTick;
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float time = state.time;
        poseStack.pushPose();
        poseStack.scale(state.size, state.size, state.size);
        Matrix4f pose = poseStack.last().pose();
        Vector3f eye = new Matrix4f(pose).invert().transformPosition(new Vector3f());
        Painter paint = new Painter(DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.confluence()), pose, eye);

        for (int i = 0; i < ConfluenceMotion.LANES; i++) {
            Emission emission = ConfluenceMotion.emission(i, time);
            if (emission != null) {
                emit(paint, emission, LANE_TINTS[i], i);
            }
        }
        float heart = ConfluenceMotion.CORE_RADIUS * (1.0F + ConfluenceMotion.swell(time));
        paint.billboard(new Vector3f(), heart * CORE_QUAD, CORE, 0, HEART, 1.0F);
        for (int i = 0; i < ConfluenceMotion.LANES; i++) {
            fall(paint, ConfluenceMotion.lane(i, time), LANE_TINTS[i]);
        }
        poseStack.popPose();
        super.render(state, poseStack, buffer, packedLight);
    }

    /** The shell running out from the heart and, while it is young, the two jets along its axis. */
    private static void emit(Painter paint, Emission emission, int[] tint, int lane) {
        float age = emission.age();
        float fade = (float) Math.pow(1.0F - age / ConfluenceMotion.SHELL_TICKS, 1.5);
        paint.billboard(new Vector3f(), ConfluenceMotion.shellRadius(age) * SHELL_QUAD, SHELL, lane, tint, 0.9F * fade);
        if (age < ConfluenceMotion.JET_TICKS) {
            float k = age / ConfluenceMotion.JET_TICKS;
            float length = ConfluenceMotion.JET_LENGTH * Math.min(1.0F, age / 4.0F + 0.15F);
            float width = JET_WIDTH * (1.0F - k * 0.7F);
            Vector3f base = new Vector3f(emission.axis()).mul(ConfluenceMotion.CORE_RADIUS * 0.8F);
            Vector3f tip = new Vector3f(emission.axis()).mul(length);
            paint.ribbon(base, tip, width, width * 0.3F, JET, 0.0F, 1.0F, lane, tint, 1.0F - k);
            paint.ribbon(base.negate(new Vector3f()), tip.negate(new Vector3f()), width, width * 0.3F, JET, 0.0F, 1.0F, lane, tint, 1.0F - k);
        }
    }

    /** One lane's pair - or the orb it became - with the trails behind them and the flash of their merging. */
    private static void fall(Painter paint, Lane lane, int[] tint) {
        float fadeIn = Math.min(1.0F, lane.age() / FADE_IN_TICKS);
        float progress = lane.progress();
        for (int which = 0; which < 2; which++) {
            trail(paint, lane, which, tint, fadeIn);
        }
        int seed = lane.lane() * 3;
        paint.billboard(ConfluenceMotion.orb(lane, progress, 0), lane.orbRadius() * ORB_QUAD, ORB, seed, tint, fadeIn);
        if (!lane.merged()) {
            paint.billboard(ConfluenceMotion.orb(lane, progress, 1), lane.orbRadius() * ORB_QUAD, ORB, seed + 1, tint, fadeIn);
        }
        float flash = ConfluenceMotion.mergeFlash(lane);
        if (flash > 0.02F) {
            paint.billboard(ConfluenceMotion.centre(lane, progress), 0.2F + 0.5F * flash, FLASH, seed + 2, tint, flash);
        }
    }

    /** The path one orb has just come along, as a ribbon narrowing to nothing behind it. */
    private static void trail(Painter paint, Lane lane, int which, int[] tint, float fadeIn) {
        float width = lane.orbRadius() * 0.8F;
        Vector3f previous = ConfluenceMotion.orb(lane, lane.progress(), which);
        for (int j = 1; j < TRAIL_SAMPLES; j++) {
            float at = lane.progress() - j * TRAIL_STEP;
            if (at < 0.0F) {
                return;
            }
            Vector3f next = ConfluenceMotion.orb(lane, at, which);
            float u0 = (j - 1) / (float) (TRAIL_SAMPLES - 1);
            float u1 = j / (float) (TRAIL_SAMPLES - 1);
            paint.ribbon(previous, next, width * (1.0F - u0), width * (1.0F - u1), TRAIL, u0, u1, lane.lane(), tint, 0.7F * fadeIn);
            previous = next;
        }
    }

    /** Writes quads in the pose's frame, every one turned to the eye. */
    private record Painter(VertexConsumer out, Matrix4f pose, Vector3f eye) {
        /** A square of half-side {@code half} at {@code at}, facing the eye. */
        void billboard(Vector3f at, float half, float kind, int seed, int[] rgb, float strength) {
            Vector3f toEye = new Vector3f(eye).sub(at);
            if (toEye.lengthSquared() < 1.0E-10F) {
                return;
            }
            toEye.normalize();
            Vector3f helper = Math.abs(toEye.y) < 0.99F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
            Vector3f right = helper.cross(toEye, new Vector3f()).normalize(half);
            Vector3f up = new Vector3f(toEye).cross(right).normalize(half);
            float v = seed * 2.0F;
            vertex(new Vector3f(at).sub(right).sub(up), kind, v, rgb, strength);
            vertex(new Vector3f(at).add(right).sub(up), kind + 1.0F, v, rgb, strength);
            vertex(new Vector3f(at).add(right).add(up), kind + 1.0F, v + 1.0F, rgb, strength);
            vertex(new Vector3f(at).sub(right).add(up), kind, v + 1.0F, rgb, strength);
        }

        /** A strip from {@code a} to {@code b}, {@code widthA} and {@code widthB} across, turned to the eye. */
        void ribbon(Vector3f a, Vector3f b, float widthA, float widthB, float kind, float u0, float u1, int seed, int[] rgb, float strength) {
            Vector3f along = new Vector3f(b).sub(a);
            Vector3f middle = new Vector3f(a).add(b).mul(0.5F);
            Vector3f side = along.cross(new Vector3f(eye).sub(middle), new Vector3f());
            if (side.lengthSquared() < 1.0E-12F) {
                return;
            }
            side.normalize();
            float v = seed * 2.0F;
            vertex(new Vector3f(a).sub(new Vector3f(side).mul(widthA)), kind + u0, v, rgb, strength);
            vertex(new Vector3f(b).sub(new Vector3f(side).mul(widthB)), kind + u1, v, rgb, strength);
            vertex(new Vector3f(b).add(new Vector3f(side).mul(widthB)), kind + u1, v + 1.0F, rgb, strength);
            vertex(new Vector3f(a).add(new Vector3f(side).mul(widthA)), kind + u0, v + 1.0F, rgb, strength);
        }

        private void vertex(Vector3f at, float u, float v, int[] rgb, float strength) {
            int alpha = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, strength)));
            out.addVertex(pose, at.x, at.y, at.z).setUv(u, v).setColor(rgb[0], rgb[1], rgb[2], alpha);
        }
    }

    public static final class State extends EntityRenderState {
        private float size = ConfluenceEntity.DEFAULT_SIZE;
        private float time;
    }
}

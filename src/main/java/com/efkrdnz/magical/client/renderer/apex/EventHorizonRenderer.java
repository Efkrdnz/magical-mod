package com.efkrdnz.magical.client.renderer.apex;

import com.efkrdnz.magical.entity.apex.EventHorizonEntity;
import com.efkrdnz.magical.magic.apex.EventHorizon;
import com.efkrdnz.magical.magic.apex.GravityWell;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Event Horizon's core: a black sphere on vanilla's {@code RenderType.endGateway()} - the end
 * gateway's starfield, which is black wherever there is no star - with a thin bright rim round its
 * silhouette and an accretion disc out to {@link #DISC_SHARE} of the field's reach, both on
 * {@code RenderType.lightning()}. No shader of its own and no lensing; the matter falling in (dust,
 * portal motes, crumbs, the masses) is the server's particles and effects, and the ring of motes at
 * the field's edge is each client's ({@code ApexFx}).
 *
 * <p>The sphere is the core that pins, a little smaller; it and the disc grow through the Lensing,
 * breathe through the Fall and collapse at the Implosion. The disc turns faster near its middle, as
 * matter round a well does, and is tipped a little so it reads as a disc from the ground.
 */
public final class EventHorizonRenderer extends EntityRenderer<EventHorizonEntity, EventHorizonRenderer.State> {
    private static final int RIM_COLOUR = 0xE6D6FF;
    private static final int DISC_HOT = 0xF2E8FF;
    private static final int DISC_COOL = 0x7A4CFF;
    private static final int LATITUDES = 12;
    private static final int LONGITUDES = 24;
    private static final int RIM_SEGMENTS = 48;
    private static final int DISC_RINGS = 8;
    private static final int DISC_SEGMENTS = 64;
    /** The disc reaches this share of the field's reach, and starts this far out from the sphere. */
    public static final float DISC_SHARE = 0.35F;
    private static final float DISC_INNER = 1.4F;
    /** How far the disc is tipped off level, in degrees. */
    private static final float DISC_TILT = 14.0F;
    /** The sphere against the core that pins. */
    private static final float SPHERE_SHARE = 0.8F;
    /** Ticks the sphere and the disc take to collapse at the Implosion. */
    private static final float COLLAPSE = 8.0F;

    public EventHorizonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(EventHorizonEntity entity) {
        // the disc and the matter falling in fill the field; the field is R every way
        return entity.getBoundingBox().inflate(entity.radius());
    }

    @Override
    public void extractRenderState(EventHorizonEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.time = entity.tickAt(entity.level().getGameTime()) + partialTick;
        state.settle = entity.settleStart();
        state.sphere = (float) entity.coreRadius() * SPHERE_SHARE;
        state.disc = (float) entity.radius() * DISC_SHARE;
    }

    /** How much of its size the core stands at: grown through the Lensing, whole in the Fall, gone over the collapse. */
    static float growth(float time, int settle) {
        if (time < EventHorizon.LENSING_END) {
            return 0.08F + 0.92F * time / EventHorizon.LENSING_END;
        }
        if (time < settle) {
            return 1.0F;
        }
        return Math.max(0.0F, 1.0F - (time - settle) / COLLAPSE);
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        float grown = growth(state.time, state.settle);
        float r = state.sphere * grown * (state.time < state.settle && state.time >= EventHorizon.LENSING_END
                ? 1.0F + 0.06F * Mth.sin(state.time * 0.35F) : 1.0F);
        if (r > 0.01F) {
            sphere(buffer.getBuffer(RenderType.endGateway()), pose, r);
            VertexConsumer light = buffer.getBuffer(RenderType.lightning());
            disc(light, pose, r * DISC_INNER, Math.max(r * DISC_INNER, state.disc * grown), state.time);
            pose.pushPose();
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            float flare = state.time >= state.settle ? 1.0F + (state.time - state.settle) / COLLAPSE : 1.0F;
            rim(light, pose, r * 1.02F, r * (1.12F + 0.1F * flare), 210);
            rim(light, pose, r * 1.12F, r * 1.5F, 40);
            pose.popPose();
        }
        super.render(state, pose, buffer, packedLight);
    }

    /** A closed sphere of quads facing out; the end gateway's format is position only. */
    private static void sphere(VertexConsumer consumer, PoseStack pose, float r) {
        for (int i = 0; i < LATITUDES; i++) {
            float a0 = Mth.PI * i / LATITUDES - Mth.HALF_PI;
            float a1 = Mth.PI * (i + 1) / LATITUDES - Mth.HALF_PI;
            float y0 = Mth.sin(a0) * r;
            float y1 = Mth.sin(a1) * r;
            float c0 = Mth.cos(a0) * r;
            float c1 = Mth.cos(a1) * r;
            for (int j = 0; j < LONGITUDES; j++) {
                float b0 = Mth.TWO_PI * j / LONGITUDES;
                float b1 = Mth.TWO_PI * (j + 1) / LONGITUDES;
                consumer.addVertex(pose.last(), Mth.cos(b0) * c0, y0, Mth.sin(b0) * c0);
                consumer.addVertex(pose.last(), Mth.cos(b0) * c1, y1, Mth.sin(b0) * c1);
                consumer.addVertex(pose.last(), Mth.cos(b1) * c1, y1, Mth.sin(b1) * c1);
                consumer.addVertex(pose.last(), Mth.cos(b1) * c0, y0, Mth.sin(b1) * c0);
            }
        }
    }

    /**
     * The accretion disc: concentric bands from hot near the sphere to cool at the edge, each brighter
     * along a few spiral arms that run round faster the nearer the middle they are, faded to nothing at
     * the outer edge. Wound both ways, so culling never decides which face shows.
     */
    private static void disc(VertexConsumer consumer, PoseStack pose, float inner, float outer, float time) {
        if (outer <= inner + 0.05F) {
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(DISC_TILT));
        for (int ring = 0; ring < DISC_RINGS; ring++) {
            float f0 = (float) ring / DISC_RINGS;
            float f1 = (float) (ring + 1) / DISC_RINGS;
            float r0 = Mth.lerp(f0, inner, outer);
            float r1 = Mth.lerp(f1, inner, outer);
            int colour = blend(DISC_HOT, DISC_COOL, (f0 + f1) * 0.5F);
            float spin = time * 0.12F / (0.35F + f0);
            for (int j = 0; j < DISC_SEGMENTS; j++) {
                float a = Mth.TWO_PI * j / DISC_SEGMENTS;
                float b = Mth.TWO_PI * (j + 1) / DISC_SEGMENTS;
                int alphaA0 = discAlpha(f0, a, spin, ring);
                int alphaA1 = discAlpha(f1, a, spin, ring);
                int alphaB0 = discAlpha(f0, b, spin, ring);
                int alphaB1 = discAlpha(f1, b, spin, ring);
                quad(consumer, pose, colour, a, b, r0, r1, alphaA0, alphaA1, alphaB0, alphaB1);
            }
        }
        pose.popPose();
    }

    private static int discAlpha(float f, float angle, float spin, int ring) {
        float arms = 0.55F + 0.45F * Mth.sin(3.0F * angle - spin + ring * 0.6F);
        float edge = 1.0F - f;
        return (int) (150.0F * edge * edge * arms);
    }

    private static void quad(VertexConsumer consumer, PoseStack pose, int colour, float a, float b, float r0, float r1,
            int alphaA0, int alphaA1, int alphaB0, int alphaB1) {
        int red = colour >> 16 & 255;
        int green = colour >> 8 & 255;
        int blue = colour & 255;
        float ca = Mth.cos(a);
        float sa = Mth.sin(a);
        float cb = Mth.cos(b);
        float sb = Mth.sin(b);
        consumer.addVertex(pose.last(), ca * r0, 0.0F, sa * r0).setColor(red, green, blue, alphaA0);
        consumer.addVertex(pose.last(), ca * r1, 0.0F, sa * r1).setColor(red, green, blue, alphaA1);
        consumer.addVertex(pose.last(), cb * r1, 0.0F, sb * r1).setColor(red, green, blue, alphaB1);
        consumer.addVertex(pose.last(), cb * r0, 0.0F, sb * r0).setColor(red, green, blue, alphaB0);
        consumer.addVertex(pose.last(), cb * r0, 0.0F, sb * r0).setColor(red, green, blue, alphaB0);
        consumer.addVertex(pose.last(), cb * r1, 0.0F, sb * r1).setColor(red, green, blue, alphaB1);
        consumer.addVertex(pose.last(), ca * r1, 0.0F, sa * r1).setColor(red, green, blue, alphaA1);
        consumer.addVertex(pose.last(), ca * r0, 0.0F, sa * r0).setColor(red, green, blue, alphaA0);
    }

    private static int blend(int from, int to, float f) {
        int red = (int) Mth.lerp(f, from >> 16 & 255, to >> 16 & 255);
        int green = (int) Mth.lerp(f, from >> 8 & 255, to >> 8 & 255);
        int blue = (int) Mth.lerp(f, from & 255, to & 255);
        return red << 16 | green << 8 | blue;
    }

    /** A flat annulus square to the camera, faded to nothing at its outer edge. */
    private static void rim(VertexConsumer consumer, PoseStack pose, float inner, float outer, int alpha) {
        int red = RIM_COLOUR >> 16 & 255;
        int green = RIM_COLOUR >> 8 & 255;
        int blue = RIM_COLOUR & 255;
        for (int i = 0; i < RIM_SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / RIM_SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / RIM_SEGMENTS;
            consumer.addVertex(pose.last(), Mth.cos(a) * inner, Mth.sin(a) * inner, 0.0F).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), Mth.cos(a) * outer, Mth.sin(a) * outer, 0.0F).setColor(red, green, blue, 0);
            consumer.addVertex(pose.last(), Mth.cos(b) * outer, Mth.sin(b) * outer, 0.0F).setColor(red, green, blue, 0);
            consumer.addVertex(pose.last(), Mth.cos(b) * inner, Mth.sin(b) * inner, 0.0F).setColor(red, green, blue, alpha);
            // and wound the other way, so culling never decides which side of the billboard shows
            consumer.addVertex(pose.last(), Mth.cos(b) * inner, Mth.sin(b) * inner, 0.0F).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), Mth.cos(b) * outer, Mth.sin(b) * outer, 0.0F).setColor(red, green, blue, 0);
            consumer.addVertex(pose.last(), Mth.cos(a) * outer, Mth.sin(a) * outer, 0.0F).setColor(red, green, blue, 0);
            consumer.addVertex(pose.last(), Mth.cos(a) * inner, Mth.sin(a) * inner, 0.0F).setColor(red, green, blue, alpha);
        }
    }

    public static final class State extends EntityRenderState {
        private float time;
        private int settle = GravityWell.SETTLE_START;
        private float sphere = (float) GravityWell.CORE_RADIUS * SPHERE_SHARE;
        private float disc;
    }
}

package com.efkrdnz.magical.client.renderer.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.CelestialMeridianEntity;
import com.efkrdnz.magical.magic.apex.Meridian;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Celestial Meridian's light: the meridian itself, a vertical great circle of radius R drawn as a
 * see-through band with a dark lip at both edges, on the face the camera is on - gold from the Day,
 * pale blue from the Night - with 24 notches and the twelve hour glyphs round it; a faint equator at
 * R; and a sun over the Day and a moon over the Night. It used to be two faces on
 * {@code RenderType.lightning()}, which adds, and at noon added gold and blue alike into a thin white
 * line. No shader of its own: the band, the glyphs, the sun and the moon are generated sprites
 * ({@code scripts/meridian-art.py}, the sun and the moon outlined dark so they read on any sky) on
 * {@link ApexSkyRenderType} (vanilla's fogless {@code position_tex_color}), tinted, because they stand a
 * hundred blocks out where fog would wash them to the sky. The circle turns with the cast, read off the same
 * {@link Meridian#angle} the server sorts bodies by.
 */
public final class MeridianRenderer extends EntityRenderer<CelestialMeridianEntity, MeridianRenderer.State> {
    private static final int DAY = 0xFFB347;
    private static final int NIGHT = 0x9ED8FF;
    private static final int EQUATOR = 0xFFF2D6;
    private static final ResourceLocation SUN = texture("sun");
    private static final ResourceLocation MOON = texture("moon");
    private static final ResourceLocation GLYPHS = texture("glyphs");
    private static final ResourceLocation BAND = texture("band");
    private static final int SEGMENTS = 96;
    private static final float HALF_WIDTH = 1.4F;
    /** The two faces stand this far apart, so neither ever fights the other for a pixel. */
    private static final float FACE_GAP = 0.03F;
    private static final int NOTCHES = 24;
    private static final int GLYPHS_ROUND = 12;
    private static final int GLYPH_COLUMNS = 4;
    private static final int GLYPH_ROWS = 3;
    /** The sun and the moon: how far out along the Day's normal, how high, and how wide, per R. */
    private static final float BODY_OUT = 0.55F;
    private static final float BODY_UP = 0.35F;
    private static final float BODY_SIZE = 0.10F;
    /** The light comes up over the first ticks of the Dawn and goes down over the Dusk. */
    private static final float FADE_IN = 20.0F;

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/apex/meridian_" + name + ".png");
    }

    public MeridianRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(CelestialMeridianEntity entity) {
        return entity.getBoundingBox().inflate(entity.radius() + 4.0D);
    }

    @Override
    public void extractRenderState(CelestialMeridianEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        float time = entity.tickAt(entity.level().getGameTime()) + partialTick;
        state.time = time;
        state.radius = (float) entity.radius();
        state.angle = (float) entity.angleAt(time);
        Vec3 camera = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTick));
        state.cameraDay = camera.x * Mth.cos(state.angle) + camera.z * Mth.sin(state.angle) > 0.0D;
    }

    /** How much of its light the sphere shows: rising through the Dawn, whole through the Turning, setting through the Dusk. */
    static float fade(float time) {
        if (time < FADE_IN) {
            return Mth.clamp(time / FADE_IN, 0.0F, 1.0F);
        }
        if (time > Meridian.TURNING_END) {
            return Mth.clamp(1.0F - (time - Meridian.TURNING_END) / (Meridian.TOTAL - Meridian.TURNING_END), 0.0F, 1.0F);
        }
        return 1.0F;
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        float fade = fade(state.time);
        if (fade > 0.0F) {
            Vector3f n = new Vector3f(Mth.cos(state.angle), 0.0F, Mth.sin(state.angle));
            Vector3f u = new Vector3f(-Mth.sin(state.angle), 0.0F, Mth.cos(state.angle));
            equator(buffer.getBuffer(RenderType.lightning()), pose, state.radius, fade);
            // one buffer per drawing, asked for only after the last is done with
            VertexConsumer band = buffer.getBuffer(ApexSkyRenderType.of(BAND));
            ribbon(band, pose, state, n, u, fade);
            notches(band, pose, state, n, u, fade);
            glyphs(buffer.getBuffer(ApexSkyRenderType.of(GLYPHS)), pose, state, n, u, fade);
            body(buffer.getBuffer(ApexSkyRenderType.of(SUN)), pose, state, n, 1.0F, DAY, fade);
            body(buffer.getBuffer(ApexSkyRenderType.of(MOON)), pose, state, n, -1.0F, NIGHT, fade);
        }
        super.render(state, pose, buffer, packedLight);
    }

    /** A point on the circle at {@code phi}, {@code reach} out, nudged {@code side} along the Day's normal. */
    private static Vector3f at(Vector3f n, Vector3f u, float phi, float reach, float side) {
        float c = Mth.cos(phi) * reach;
        float s = Mth.sin(phi) * reach;
        return new Vector3f(u.x * c + n.x * side, s, u.z * c + n.z * side);
    }

    /** The ribbon: one see-through band round the circle, on the camera's side of it, in that side's colour. */
    private static void ribbon(VertexConsumer consumer, PoseStack pose, State state, Vector3f n, Vector3f u, float fade) {
        int colour = state.cameraDay ? DAY : NIGHT;
        int alpha = PrismCircleMesh.alpha(235, fade);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            band(consumer, pose, n, u, a, b, state.radius - HALF_WIDTH, state.radius + HALF_WIDTH, colour, alpha, state.cameraDay);
        }
    }

    /** Twenty-four notches standing out from the ribbon, every other one longer, on the same side. */
    private static void notches(VertexConsumer consumer, PoseStack pose, State state, Vector3f n, Vector3f u, float fade) {
        int colour = state.cameraDay ? DAY : NIGHT;
        int alpha = PrismCircleMesh.alpha(245, fade);
        float half = 0.3F / state.radius;
        for (int i = 0; i < NOTCHES; i++) {
            float phi = Mth.TWO_PI * i / NOTCHES;
            float reach = state.radius + HALF_WIDTH + (i % 2 == 0 ? 3.0F : 2.0F);
            band(consumer, pose, n, u, phi - half, phi + half, state.radius + HALF_WIDTH, reach, colour, alpha, state.cameraDay);
        }
    }

    /**
     * One quad of a band in the circle's plane, between two angles and two reaches, a hair off the
     * plane toward the Day or the Night: v runs across it from the inner reach to the outer, where the
     * texture keeps its dark lips.
     */
    private static void band(VertexConsumer consumer, PoseStack pose, Vector3f n, Vector3f u, float a, float b,
            float inner, float outer, int colour, int alpha, boolean day) {
        float side = day ? FACE_GAP : -FACE_GAP;
        Vector3f p0 = at(n, u, a, inner, side);
        Vector3f p1 = at(n, u, a, outer, side);
        Vector3f p2 = at(n, u, b, outer, side);
        Vector3f p3 = at(n, u, b, inner, side);
        int red = colour >> 16 & 255;
        int green = colour >> 8 & 255;
        int blue = colour & 255;
        consumer.addVertex(pose.last(), p0.x, p0.y, p0.z).setUv(0.0F, 0.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), p1.x, p1.y, p1.z).setUv(0.0F, 1.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), p2.x, p2.y, p2.z).setUv(1.0F, 1.0F).setColor(red, green, blue, alpha);
        consumer.addVertex(pose.last(), p3.x, p3.y, p3.z).setUv(1.0F, 0.0F).setColor(red, green, blue, alpha);
    }

    /** A faint level ring at R round the centre, wound both ways. */
    private static void equator(VertexConsumer consumer, PoseStack pose, float radius, float fade) {
        int red = EQUATOR >> 16 & 255;
        int green = EQUATOR >> 8 & 255;
        int blue = EQUATOR & 255;
        int alpha = PrismCircleMesh.alpha(70, fade);
        float in = radius - 0.25F;
        float out = radius + 0.25F;
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float ca = Mth.cos(a);
            float sa = Mth.sin(a);
            float cb = Mth.cos(b);
            float sb = Mth.sin(b);
            consumer.addVertex(pose.last(), ca * in, 0.0F, sa * in).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), ca * out, 0.0F, sa * out).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), cb * out, 0.0F, sb * out).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), cb * in, 0.0F, sb * in).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), cb * in, 0.0F, sb * in).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), cb * out, 0.0F, sb * out).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), ca * out, 0.0F, sa * out).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), ca * in, 0.0F, sa * in).setColor(red, green, blue, alpha);
        }
    }

    /**
     * The twelve hours round the outside of the ribbon, upright along the radius, on the face the
     * camera is on - gold from the Day, blue from the Night - and never mirrored, because each is laid
     * out for the side it is read from.
     */
    private static void glyphs(VertexConsumer consumer, PoseStack pose, State state, Vector3f n, Vector3f u, float fade) {
        float sign = state.cameraDay ? 1.0F : -1.0F;
        Vector3f facing = new Vector3f(n).mul(sign);
        int colour = state.cameraDay ? DAY : NIGHT;
        int red = colour >> 16 & 255;
        int green = colour >> 8 & 255;
        int blue = colour & 255;
        int alpha = PrismCircleMesh.alpha(235, fade);
        float half = 2.4F * state.radius / (float) Meridian.RADIUS_BASE;
        float reach = state.radius + HALF_WIDTH + 2.6F + half;
        for (int k = 0; k < GLYPHS_ROUND; k++) {
            float phi = Mth.TWO_PI * (k + 0.5F) / GLYPHS_ROUND;
            Vector3f centre = at(n, u, phi, reach, sign * FACE_GAP * 2.0F);
            Vector3f up = at(n, u, phi, 1.0F, 0.0F);
            Vector3f right = new Vector3f(up).cross(facing);
            float u0 = (k % GLYPH_COLUMNS) / (float) GLYPH_COLUMNS;
            float v0 = (k / GLYPH_COLUMNS) / (float) GLYPH_ROWS;
            float u1 = u0 + 1.0F / GLYPH_COLUMNS;
            float v1 = v0 + 1.0F / GLYPH_ROWS;
            corner(consumer, pose, centre, right, up, -half, -half, u0, v1, red, green, blue, alpha, facing);
            corner(consumer, pose, centre, right, up, half, -half, u1, v1, red, green, blue, alpha, facing);
            corner(consumer, pose, centre, right, up, half, half, u1, v0, red, green, blue, alpha, facing);
            corner(consumer, pose, centre, right, up, -half, half, u0, v0, red, green, blue, alpha, facing);
        }
    }

    private static void corner(VertexConsumer consumer, PoseStack pose, Vector3f centre, Vector3f right, Vector3f up,
            float x, float y, float tu, float tv, int red, int green, int blue, int alpha, Vector3f normal) {
        consumer.addVertex(pose.last(), centre.x + right.x * x + up.x * y, centre.y + right.y * x + up.y * y,
                        centre.z + right.z * x + up.z * y)
                .setColor(red, green, blue, alpha).setUv(tu, tv).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), normal.x, normal.y, normal.z);
    }

    /** The sun over the Day ({@code side} 1) or the moon over the Night ({@code side} -1): a billboard, full bright. */
    private void body(VertexConsumer consumer, PoseStack pose, State state, Vector3f n, float side, int colour, float fade) {
        float out = BODY_OUT * state.radius * side;
        float half = BODY_SIZE * state.radius * 0.5F;
        pose.pushPose();
        pose.translate(n.x * out, BODY_UP * state.radius, n.z * out);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        int red = colour >> 16 & 255;
        int green = colour >> 8 & 255;
        int blue = colour & 255;
        int alpha = PrismCircleMesh.alpha(245, fade);
        Vector3f facing = new Vector3f(0.0F, 0.0F, 1.0F);
        Vector3f centre = new Vector3f();
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
        corner(consumer, pose, centre, right, up, -half, -half, 0.0F, 1.0F, red, green, blue, alpha, facing);
        corner(consumer, pose, centre, right, up, half, -half, 1.0F, 1.0F, red, green, blue, alpha, facing);
        corner(consumer, pose, centre, right, up, half, half, 1.0F, 0.0F, red, green, blue, alpha, facing);
        corner(consumer, pose, centre, right, up, -half, half, 0.0F, 0.0F, red, green, blue, alpha, facing);
        pose.popPose();
    }

    public static final class State extends EntityRenderState {
        private float time;
        private float radius = (float) Meridian.RADIUS_BASE;
        private float angle;
        private boolean cameraDay = true;
    }
}

package com.efkrdnz.magical.client.renderer.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.TenThousandYearsEntity;
import com.efkrdnz.magical.magic.apex.TenThousandYears;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Ten Thousand Years' light, and all of it is the waves. Each running wave is a band lying on the
 * ground at its front, dark lip inside (where the land has just aged) and pale dust ahead, with a
 * curtain of the same dust standing on it, so a wave reads from the ground as a wall coming at you
 * and from the air as a ring. The first wave is the fresh green-grey of the lettering, the last the
 * brown of dust. While the age gathers a small ring turns over the centre and a faint dashed ring
 * marks the rim the waves will stop at. No shader of its own: one generated strip
 * ({@code scripts/ages-art.py}) on {@link ApexSkyRenderType}, tinted, read off the same
 * {@link TenThousandYears.Times#front} the server ages the ground by.
 */
public final class TenThousandYearsRenderer extends EntityRenderer<TenThousandYearsEntity, TenThousandYearsRenderer.State> {
    private static final ResourceLocation WAVE = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID,
            "textures/entity/apex/ten_thousand_years_wave.png");
    private static final int FRESH = 0xB7C9A6;
    private static final int DUST = 0xD8B994;
    /** The band lies this deep behind its front and this far ahead of it. */
    private static final float BAND_BEHIND = 3.5F;
    private static final float BAND_AHEAD = 0.8F;
    /** The curtain stands from a block under the centre's level to this high over it. */
    private static final float CURTAIN_BELOW = 1.0F;
    private static final float CURTAIN_HEIGHT = 6.0F;
    /** A wave that has reached the rim fades over this many ticks; so does the whole cast coming up. */
    private static final float RIM_FADE = 20.0F;
    private static final int MIN_SEGMENTS = 24;
    private static final int MAX_SEGMENTS = 128;
    private static final float BLOCKS_PER_SEGMENT = 4.0F;
    private static final int RIM_DASHES = 48;

    public TenThousandYearsRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(TenThousandYearsEntity entity) {
        return entity.getBoundingBox().inflate(entity.radius() + 8.0D);
    }

    @Override
    public void extractRenderState(TenThousandYearsEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.time = entity.tickAt(entity.level().getGameTime()) + partialTick;
        state.times = entity.times();
    }

    /** How much of its light the cast shows: up over the first ticks, whole through the ages, down through the settling. */
    static float fade(TenThousandYears.Times times, float time) {
        if (time < RIM_FADE) {
            return Mth.clamp(time / RIM_FADE, 0.0F, 1.0F);
        }
        if (time > times.agesEnd()) {
            return Mth.clamp(1.0F - (time - times.agesEnd()) / (float) (times.total() - times.agesEnd()), 0.0F, 1.0F);
        }
        return 1.0F;
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        TenThousandYears.Times times = state.times;
        float fade = times == null ? 0.0F : fade(times, state.time);
        if (fade > 0.0F) {
            VertexConsumer consumer = buffer.getBuffer(ApexSkyRenderType.of(WAVE));
            float radius = (float) times.radius();
            if (state.time < TenThousandYears.GATHER + RIM_FADE) {
                gathering(consumer, pose, state.time, radius, fade);
            }
            for (int k = 0; k < TenThousandYears.WAVES; k++) {
                float front = (float) times.front(k, state.time);
                if (front < 0.0F) {
                    continue;
                }
                float reached = state.time - (times.launch(k) + times.travel());
                float waveFade = fade * (reached <= 0.0F ? Mth.clamp(front / 2.0F, 0.0F, 1.0F) : 1.0F - reached / RIM_FADE);
                if (waveFade <= 0.0F) {
                    continue;
                }
                int colour = blend(FRESH, DUST, k / (float) (TenThousandYears.WAVES - 1));
                band(consumer, pose, front, colour, PrismCircleMesh.alpha(225, waveFade));
                curtain(consumer, pose, front, colour, PrismCircleMesh.alpha(170, waveFade));
            }
        }
        super.render(state, pose, buffer, packedLight);
    }

    /** A small ring growing over the centre while the age gathers, and the rim dashed where the waves will stop. */
    private static void gathering(VertexConsumer consumer, PoseStack pose, float time, float radius, float fade) {
        float grow = Mth.clamp(time / TenThousandYears.GATHER, 0.0F, 1.0F);
        float after = Mth.clamp(1.0F - (time - TenThousandYears.GATHER) / RIM_FADE, 0.0F, 1.0F);
        int alpha = PrismCircleMesh.alpha(200, fade * after);
        float r = 1.5F + 4.0F * grow;
        flatArc(consumer, pose, 0.0F, Mth.TWO_PI, r - 1.2F, r + 0.4F, 0.3F + grow * 1.2F, FRESH, alpha, MIN_SEGMENTS);
        int rimAlpha = PrismCircleMesh.alpha(110, fade * grow * after);
        for (int i = 0; i < RIM_DASHES; i++) {
            float a = Mth.TWO_PI * i / RIM_DASHES;
            flatArc(consumer, pose, a, a + Mth.TWO_PI / RIM_DASHES * 0.5F, radius - 1.0F, radius + 0.6F, 0.15F, DUST, rimAlpha, 1);
        }
    }

    /** The band lying at the front, v from behind (the dark lip) to ahead. */
    private static void band(VertexConsumer consumer, PoseStack pose, float front, int colour, int alpha) {
        float inner = Math.max(0.0F, front - BAND_BEHIND);
        flatArc(consumer, pose, 0.0F, Mth.TWO_PI, inner, front + BAND_AHEAD, 0.2F, colour, alpha, segments(front));
    }

    /** The dust curtain standing on the front, v from the ground up. */
    private static void curtain(VertexConsumer consumer, PoseStack pose, float front, int colour, int alpha) {
        int segments = segments(front);
        int red = colour >> 16 & 255;
        int green = colour >> 8 & 255;
        int blue = colour & 255;
        float bottom = -CURTAIN_BELOW;
        float top = CURTAIN_HEIGHT * Mth.clamp(front / 8.0F, 0.25F, 1.0F);
        for (int i = 0; i < segments; i++) {
            float a = Mth.TWO_PI * i / segments;
            float b = Mth.TWO_PI * (i + 1) / segments;
            float ax = Mth.cos(a) * front;
            float az = Mth.sin(a) * front;
            float bx = Mth.cos(b) * front;
            float bz = Mth.sin(b) * front;
            float u0 = i / (float) segments * 8.0F;
            float u1 = (i + 1) / (float) segments * 8.0F;
            consumer.addVertex(pose.last(), ax, bottom, az).setUv(u0, 0.0F).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), ax, top, az).setUv(u0, 1.0F).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), bx, top, bz).setUv(u1, 1.0F).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), bx, bottom, bz).setUv(u1, 0.0F).setColor(red, green, blue, alpha);
        }
    }

    /** An annular arc lying level at {@code y}, v running from the inner reach (0) to the outer (1). */
    private static void flatArc(VertexConsumer consumer, PoseStack pose, float from, float to, float inner, float outer, float y,
            int colour, int alpha, int segments) {
        int red = colour >> 16 & 255;
        int green = colour >> 8 & 255;
        int blue = colour & 255;
        for (int i = 0; i < segments; i++) {
            float a = from + (to - from) * i / segments;
            float b = from + (to - from) * (i + 1) / segments;
            float ca = Mth.cos(a);
            float sa = Mth.sin(a);
            float cb = Mth.cos(b);
            float sb = Mth.sin(b);
            float u0 = i / (float) segments * 8.0F;
            float u1 = (i + 1) / (float) segments * 8.0F;
            consumer.addVertex(pose.last(), ca * inner, y, sa * inner).setUv(u0, 0.0F).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), ca * outer, y, sa * outer).setUv(u0, 1.0F).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), cb * outer, y, sb * outer).setUv(u1, 1.0F).setColor(red, green, blue, alpha);
            consumer.addVertex(pose.last(), cb * inner, y, sb * inner).setUv(u1, 0.0F).setColor(red, green, blue, alpha);
        }
    }

    static int segments(float front) {
        return Mth.clamp(Mth.ceil(front * Mth.TWO_PI / BLOCKS_PER_SEGMENT), MIN_SEGMENTS, MAX_SEGMENTS);
    }

    static int blend(int from, int to, float t) {
        float s = Mth.clamp(t, 0.0F, 1.0F);
        int red = Math.round(Mth.lerp(s, from >> 16 & 255, to >> 16 & 255));
        int green = Math.round(Mth.lerp(s, from >> 8 & 255, to >> 8 & 255));
        int blue = Math.round(Mth.lerp(s, from & 255, to & 255));
        return red << 16 | green << 8 | blue;
    }

    public static final class State extends EntityRenderState {
        private float time;
        private TenThousandYears.Times times;
    }
}

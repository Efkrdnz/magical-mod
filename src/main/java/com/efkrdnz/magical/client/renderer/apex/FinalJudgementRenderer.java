package com.efkrdnz.magical.client.renderer.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.FinalJudgementEntity;
import com.efkrdnz.magical.magic.apex.CircleStack;
import com.efkrdnz.magical.magic.apex.FinalJudgement;
import com.efkrdnz.magical.magic.apex.PrismCircle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Judgement's light: five seals hung under the top of the world - generated line art
 * ({@code scripts/judgement-seals.py}) on {@link ApexSkyRenderType} (fogless, real alpha), tinted with
 * the travelling prism colours deepened to full saturation and turning at their own rates inside
 * banded rims - and the pillar. No shader of its own, and nothing additive but the thin hot core:
 * every stroke carries a dark outline baked into its texture and the rims a dark lip
 * ({@code judgement_band}), both drawn with real alpha, so a seal reads against a noon sky instead of
 * clipping to white. The pillar is a narrow additive core a couple of blocks across inside a soft halo
 * ({@code judgement_beam}: fades to nothing at both edges, vertical streaks, bands running down)
 * turned to face the camera, whose edge is the core's radius - the radius that hits, which
 * {@code FinalJudgementSilhouetteTest} holds to the capsule. The column is the same vertical
 * {@link CircleStack} the server hits with.
 */
public final class FinalJudgementRenderer extends EntityRenderer<FinalJudgementEntity, FinalJudgementRenderer.State> {
    private static final int WHITE = 0xFFFFFF;
    /** The halo's tint, and the radius of the hot additive core inside it (never wider than the hit). */
    private static final int HALO = 0xFFF8E6;
    private static final float CORE_DRAWN = 1.2F;
    /** How tall one turn of the halo's texture stands, and how fast its bands run down, in blocks a tick. */
    private static final float HALO_REPEAT = 24.0F;
    private static final float HALO_FALL = 1.4F;
    /** Every prism colour is lifted to at least this saturation; a white one becomes gold. */
    private static final float SEAL_SATURATION = 0.85F;
    private static final float GOLD_HUE = 0.12F;
    private static final ResourceLocation BAND = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/apex/judgement_band.png");
    private static final ResourceLocation BEAM = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/apex/judgement_beam.png");
    private static final float[] BAND_RADIUS = {1.0F, 0.97F, 0.94F};
    private static final ResourceLocation OUTER = texture("outer");
    private static final ResourceLocation STAR = texture("star");
    private static final ResourceLocation INNER = texture("inner");
    private static final ResourceLocation CORE = texture("core");
    /** Which drawing each seal wears, top seal first. */
    private static final ResourceLocation[] ART = {OUTER, STAR, INNER, STAR, CORE};
    /** How fast each seal turns, in degrees a tick; neighbours turn against each other. */
    private static final float[] SPIN = {0.6F, -0.9F, 1.3F, -1.8F, 2.4F};

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/apex/judgement_seal_" + name + ".png");
    }

    public FinalJudgementRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(FinalJudgementEntity entity) {
        // the widest seal is R across, the column runs from under the anchor to the top
        double radius = entity.radius();
        return new AABB(entity.getX() - radius, entity.getY() - FinalJudgement.CORE_BELOW, entity.getZ() - radius,
                entity.getX() + radius, Math.max(entity.getY() + 1.0D, entity.top()), entity.getZ() + radius);
    }

    @Override
    public void extractRenderState(FinalJudgementEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.tick = entity.timelineTick();
        state.partial = partialTick;
        state.yaw = entity.casterYaw();
        state.radius = (float) entity.radius();
        state.height = (float) (entity.top() - entity.getY());
        state.times = entity.times();
        state.core = (float) entity.coreRadius(state.tick);
        // the halo turns to face the camera about the column's axis
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = entity.getPosition(partialTick);
        state.toCameraX = (float) (camera.x - at.x);
        state.toCameraZ = (float) (camera.z - at.z);
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        float time = state.tick + state.partial;
        // one buffer per drawing, each asked for only after the last is done with, never held across another
        core(buffer.getBuffer(RenderType.lightning()), pose, state, time);
        halo(buffer.getBuffer(ApexSkyRenderType.of(BEAM)), pose, state, time);
        rims(buffer.getBuffer(ApexSkyRenderType.of(BAND)), pose, state, time);
        for (int i = 0; i < FinalJudgement.SEALS; i++) {
            float fade = sealFade(state, i, time);
            if (fade > 0.0F) {
                int tint = deep(PrismCircle.colourAt(i, 0, 0, (int) time));
                PrismCircleMesh.seal(buffer.getBuffer(ApexSkyRenderType.of(ART[i])), pose,
                        (float) (CircleStack.SEAL_RADIUS[i] * state.radius), state.height - (float) CircleStack.SEAL_DROP[i],
                        state.yaw + time * SPIN[i], red(tint), green(tint), blue(tint), PrismCircleMesh.alpha(245, fade));
            }
        }
        super.render(state, pose, buffer, packedLight);
    }

    /**
     * How much of a seal stands: lit from the top down across the Verdict, standing through the
     * Sentence, broken bottom up in the Silence, one every six ticks. Zero when it is not there.
     */
    private static float sealFade(State state, int i, float time) {
        FinalJudgement.Times times = state.times;
        int broken = state.tick < times.sentenceEnd() ? 0 : (state.tick - times.sentenceEnd()) / 6 + 1;
        if (i >= times.sealsLit(state.tick) || FinalJudgement.SEALS - 1 - i < broken) {
            return 0.0F;
        }
        float born = i * times.verdict() / (float) FinalJudgement.SEALS;
        return Mth.clamp((time - born) / 6.0F, 0.0F, 1.0F);
    }

    /** The banded rims round each seal, in the travelling prism colours deepened, each with its dark lip. */
    private static void rims(VertexConsumer consumer, PoseStack pose, State state, float time) {
        int colourTime = (int) time;
        for (int i = 0; i < FinalJudgement.SEALS; i++) {
            float fade = sealFade(state, i, time);
            if (fade <= 0.0F) {
                continue;
            }
            float y = state.height - (float) CircleStack.SEAL_DROP[i];
            float radius = (float) (CircleStack.SEAL_RADIUS[i] * state.radius);
            int seal = i;
            for (int band = 0; band < PrismCircle.SECTORS.length; band++) {
                int b = band;
                PrismCircleMesh.texturedRing(consumer, pose, radius * BAND_RADIUS[band], 0.4F + radius / 80.0F, y,
                        PrismCircle.SECTORS[band], sector -> deep(PrismCircle.colourAt(seal, b, sector, colourTime)), PrismCircleMesh.alpha(230, fade));
            }
        }
    }

    /** How much of the pillar stands and from where to where, or null before the Descent and once it has thinned away. */
    private static float[] column(State state, float time) {
        FinalJudgement.Times times = state.times;
        if (state.tick < times.verdict()) {
            return null;
        }
        float top = state.height;
        float bottom = -2.0F;
        if (state.tick < times.impact()) {
            float descent = Mth.clamp((time - times.verdict()) / FinalJudgement.DESCENT, 0.0F, 1.0F);
            bottom = Mth.lerp(descent, top, -2.0F);
        }
        float width = state.tick < times.sentenceEnd() ? 1.0F
                : Mth.clamp(1.0F - (time - times.sentenceEnd()) / 12.0F, 0.0F, 1.0F);
        return width <= 0.0F ? null : new float[] {bottom, top, width};
    }

    /** The hot core: a thin white prism, the one additive thing in the drawing, a couple of blocks across. */
    private static void core(VertexConsumer consumer, PoseStack pose, State state, float time) {
        float[] column = column(state, time);
        if (column == null) {
            return;
        }
        float radius = Math.min(CORE_DRAWN, state.core) * column[2];
        PrismCircleMesh.prism(consumer, pose, FinalJudgement.PRISM_SIDES, radius, column[0], column[1], WHITE, PrismCircleMesh.alpha(170, column[2]));
        PrismCircleMesh.prism(consumer, pose, 6, radius * 0.45F, column[0], column[1], WHITE, PrismCircleMesh.alpha(230, column[2]));
    }

    /**
     * The halo: two soft ribbons turned to the camera about the axis, the wide one out to the core's
     * radius - where its texture has faded to nothing - and a brighter one half as wide, their bands
     * running down at different speeds so the light reads as moving.
     */
    private static void halo(VertexConsumer consumer, PoseStack pose, State state, float time) {
        float[] column = column(state, time);
        if (column == null) {
            return;
        }
        float length = Mth.sqrt(state.toCameraX * state.toCameraX + state.toCameraZ * state.toCameraZ);
        float sideX = length < 0.5F ? 1.0F : -state.toCameraZ / length;
        float sideZ = length < 0.5F ? 0.0F : state.toCameraX / length;
        float radius = state.core * column[2];
        PrismCircleMesh.ribbon(consumer, pose, sideX, sideZ, radius, column[0], column[1], HALO_REPEAT,
                time * HALO_FALL / HALO_REPEAT, red(HALO), green(HALO), blue(HALO), PrismCircleMesh.alpha(200, column[2]));
        PrismCircleMesh.ribbon(consumer, pose, sideX, sideZ, radius * 0.5F, column[0], column[1], HALO_REPEAT * 0.6F,
                time * HALO_FALL * 1.7F / HALO_REPEAT + 0.37F, red(HALO), green(HALO), blue(HALO), PrismCircleMesh.alpha(160, column[2]));
    }

    /** A prism colour at full strength: saturation lifted to {@link #SEAL_SATURATION}, value to 1, a white one made gold. */
    static int deep(int colour) {
        float saturation = saturation(colour);
        float hue = saturation < 0.05F ? GOLD_HUE : hue(colour);
        return Mth.hsvToRgb(hue, Math.max(SEAL_SATURATION, saturation), 1.0F) & 0xFFFFFF;
    }

    /**
     * HSB saturation, 0..1, computed exactly as {@code java.awt.Color.RGBtoHSB} does. Done by hand
     * because loading AWT inside the game's window is a risk on macOS, where GLFW owns the main thread.
     */
    static float saturation(int colour) {
        int max = Math.max(red(colour), Math.max(green(colour), blue(colour)));
        int min = Math.min(red(colour), Math.min(green(colour), blue(colour)));
        return max == 0 ? 0.0F : (float) (max - min) / (float) max;
    }

    /** HSB hue, 0..1 (0 for a grey), computed exactly as {@code java.awt.Color.RGBtoHSB} does. */
    static float hue(int colour) {
        int r = red(colour);
        int g = green(colour);
        int b = blue(colour);
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        if (max == min) {
            return 0.0F;
        }
        float span = max - min;
        float redc = (max - r) / span;
        float greenc = (max - g) / span;
        float bluec = (max - b) / span;
        float hue;
        if (r == max) {
            hue = bluec - greenc;
        } else if (g == max) {
            hue = 2.0F + redc - bluec;
        } else {
            hue = 4.0F + greenc - redc;
        }
        hue = hue / 6.0F;
        return hue < 0.0F ? hue + 1.0F : hue;
    }

    private static int red(int colour) {
        return colour / 65536 % 256;
    }

    private static int green(int colour) {
        return colour / 256 % 256;
    }

    private static int blue(int colour) {
        return colour % 256;
    }

    public static final class State extends EntityRenderState {
        private int tick;
        private float partial;
        private float yaw;
        private float radius = (float) FinalJudgement.RADIUS_BASE;
        private float height;
        private float core;
        private float toCameraX;
        private float toCameraZ;
        private FinalJudgement.Times times = FinalJudgement.DEFAULT;
    }
}

package com.efkrdnz.magical.client.renderer.blast;

import com.efkrdnz.magical.client.blast.BlastMemo;
import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.efkrdnz.magical.magic.blast.BlastLook;
import com.efkrdnz.magical.magic.blast.BlastLook.Feature;
import com.efkrdnz.magical.magic.blast.BlastShape;
import com.efkrdnz.magical.magic.blast.BlastShape.Piece;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import com.efkrdnz.magical.magic.blast.BlastTimeline;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws a magical explosion from its spec and its age alone, in two passes: the light (flash,
 * fireball lobes with a white heart and a halo, the shock front, the ring on the ground, rays,
 * glyph rings, a pillar) on the additive {@code blastGlow()} type, and then the matter (cloud,
 * spray dome, shadow, dust skirt, mushroom stem) on the alpha-blended {@code blastSmoke()} type,
 * which is the only part that may be dark. The refraction of the air is a separate pass over the
 * finished frame ({@link BlastShock}); the thrown matter is particles ({@code BlastParticles}).
 *
 * <p>All light is written before any smoke, because both types share the buffer source and a type
 * is flushed the moment another is asked for.
 */
public final class MagicExplosionRenderer extends EntityRenderer<MagicExplosionEntity, MagicExplosionRenderer.State> {
    // Glow kinds, rendertype_blast_glow.fsh.
    static final int FLASH = 0;
    static final int BODY = 1;
    static final int CORE = 2;
    static final int HALO = 3;
    static final int SHOCK = 4;
    static final int GROUND = 5;
    static final int RAY = 6;
    static final int RUNES = 7;
    static final int PILLAR = 8;
    // Smoke kinds, rendertype_blast_smoke.fsh.
    static final int PUFF = 0;
    static final int DOME = 1;
    static final int DUST = 2;
    static final int STEM = 3;

    /** A lobe's sphere fills 1/1.3 of its quad (SPHERE in the shader). */
    private static final float LOBE_QUAD = 1.3F;
    private static final float PUFF_QUAD = 1.15F;
    private static final float SHOCK_QUAD = 1.08F;
    private static final int GLITCH_RED = 0xFF3C64;
    private static final int GLITCH_CYAN = 0x3CFFE6;
    /** Ticks in a glitch window, and of them the ticks the ghosts show. */
    private static final int GLITCH_WINDOW = 9;
    private static final int GLITCH_PULSE = 3;

    public MagicExplosionRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(MagicExplosionEntity entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        return entity.shouldRender(cameraX, cameraY, cameraZ) && frustum.isVisible(entity.cullingBounds());
    }

    @Override
    public void extractRenderState(MagicExplosionEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.spec = entity.spec();
        state.timeline = entity.timeline();
        state.age = entity.age(partialTick);
        state.seed = entity.seed();
        state.groundDrop = BlastMemo.of(entity).groundDrop;
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (state.spec == null) {
            return;
        }
        Matrix4f pose = poseStack.last().pose();
        Vector3f eye = new Matrix4f(pose).invert().transformPosition(new Vector3f());
        BlastLook look = BlastLook.of(state.spec.attribute());
        BlastPainter glow = new BlastPainter(DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.blastGlow()), pose, eye);
        light(glow, state, look);
        if (look.smokeDensity() > 0.0F || look.has(Feature.DOME) || look.has(Feature.INVERTED)) {
            BlastPainter smoke = new BlastPainter(DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.blastSmoke()), pose, eye);
            matter(smoke, state, look);
        }
        super.render(state, poseStack, buffer, packedLight);
    }

    // ---- the light ----

    private static void light(BlastPainter paint, State s, BlastLook look) {
        BlastTimeline t = s.timeline;
        float size = s.spec.visualSize();
        float age = s.age;
        if (age < 0.0F) {
            if (t.chargeTicks() > 0) {
                charge(paint, s, look);
            }
            return;
        }
        float radius = t.fireballRadius(age);
        float heat = t.heat(age);
        float fade = t.fireballFade(age);
        Vector3f middle = new Vector3f(0.0F, lift(s, look), 0.0F);

        paint.billboard(new Vector3f(), size * (2.0F + 1.2F * t.flash(age)), FLASH, s.seed & 15, 0.0F, look.core(), t.flash(age));

        boolean inverted = look.has(Feature.INVERTED);
        for (int i = 0; i < BlastShape.LOBES; i++) {
            Piece lobe = BlastShape.lobe(s.seed, i);
            Vector3f at = new Vector3f(lobe.x(), lobe.y(), lobe.z()).mul(radius).add(middle);
            float r = lobe.size() * radius;
            // Lobes on the outside cool first, so the heart stays bright longest.
            float lobeHeat = i == 0 ? heat : heat * (0.75F + 0.25F * heat);
            int seed = (s.seed + i * 5) & 15;
            if (inverted) {
                paint.billboard(at, r * LOBE_QUAD * 1.45F, HALO, seed, lobeHeat, look.flame(), fade);
                paint.billboard(at, r * LOBE_QUAD * 0.5F, CORE, seed, lobeHeat, look.core(), fade * heat);
            } else {
                paint.billboard(at, r * LOBE_QUAD * 1.2F, HALO, seed, lobeHeat, look.rim(), fade);
                paint.billboard(at, r * LOBE_QUAD, BODY, seed, lobeHeat, look.flame(), fade);
                paint.billboard(at, r * LOBE_QUAD * 0.8F, CORE, seed, lobeHeat, look.core(), fade);
            }
        }
        if (look.has(Feature.GLITCH) && glitching(s.seed, age)) {
            float shift = radius * 0.22F;
            Vector3f side = sideways(paint, middle).mul(shift);
            paint.billboard(new Vector3f(middle).add(side), radius * LOBE_QUAD, BODY, (s.seed + 3) & 15, heat, GLITCH_RED, fade * 0.55F);
            paint.billboard(new Vector3f(middle).sub(side), radius * LOBE_QUAD, BODY, (s.seed + 9) & 15, heat, GLITCH_CYAN, fade * 0.55F);
        }

        float shock = t.shockRadius(age);
        if (shock > 0.05F) {
            paint.billboard(new Vector3f(), shock * SHOCK_QUAD, SHOCK, s.seed & 15, 0.0F, mix(look.flame(), look.core(), 0.4F), t.shockFade(age));
        }
        if (!Float.isNaN(s.groundDrop) && s.groundDrop < size * 1.5F) {
            float ground = t.groundRadius(age);
            float near = 1.0F - s.groundDrop / (size * 1.5F);
            paint.flat(new Vector3f(0.0F, -s.groundDrop + 0.06F, 0.0F), ground, s.seed * 0.37F, GROUND, s.seed & 15, 0.0F,
                    look.flame(), t.groundFade(age) * near);
        }
        if (look.has(Feature.RAYS)) {
            rays(paint, s, look, radius);
        }
        if (look.has(Feature.RUNES)) {
            runes(paint, middle, radius, age, s.seed, look, fade);
        }
        if (look.has(Feature.PILLAR)) {
            pillar(paint, s, look, radius, fade);
        }
    }

    /** An implosion gathering: a ring closing in and a point of light growing at the heart. */
    private static void charge(BlastPainter paint, State s, BlastLook look) {
        float k = s.timeline.charge(s.age);
        float size = s.spec.visualSize();
        float ring = size * 2.6F * (1.0F - k * k) + 0.25F;
        paint.billboard(new Vector3f(), ring * SHOCK_QUAD, SHOCK, s.seed & 15, 0.0F, look.flame(), 0.35F + 0.6F * k);
        paint.billboard(new Vector3f(), size * 0.5F * k * LOBE_QUAD, CORE, s.seed & 15, 1.0F, look.core(), k);
        paint.billboard(new Vector3f(), size * (0.6F + 0.6F * k) * LOBE_QUAD, HALO, s.seed & 15, 1.0F, look.rim(), 0.5F * k);
        if (look.has(Feature.RUNES)) {
            runes(paint, new Vector3f(), size * (1.2F - 0.5F * k), s.age, s.seed, look, k);
        }
    }

    private static void rays(BlastPainter paint, State s, BlastLook look, float radius) {
        BlastTimeline t = s.timeline;
        float life = t.flashTicks() * 4.0F;
        if (s.age > life) {
            return;
        }
        float k = s.age / life;
        float size = s.spec.visualSize();
        float reach = size * (1.0F + 1.4F * (1.0F - (1.0F - k) * (1.0F - k)));
        float strength = (1.0F - k) * (1.0F - k);
        for (int i = 0; i < BlastShape.RAYS; i++) {
            float[] d = BlastShape.ray(s.seed, i);
            float length = reach * (0.6F + 0.4F * ((i * 7 + s.seed) & 7) / 7.0F);
            Vector3f from = new Vector3f(d[0], d[1], d[2]).mul(radius * 0.35F);
            Vector3f to = new Vector3f(d[0], d[1], d[2]).mul(length);
            float width = size * 0.07F * (0.6F + strength);
            paint.ribbon(from, to, width, width * 0.15F, RAY, i & 15, 0.0F, look.core(), strength);
        }
    }

    private static void runes(BlastPainter paint, Vector3f at, float radius, float age, int seed, BlastLook look, float strength) {
        paint.flat(at, radius * 1.7F, age * 0.05F, RUNES, seed & 15, 0.0F, look.flame(), 0.85F * strength);
        paint.flat(new Vector3f(at).add(0.0F, radius * 0.08F, 0.0F), radius * 2.3F, -age * 0.035F, RUNES, (seed + 7) & 15, 0.0F, look.rim(), 0.6F * strength);
    }

    private static void pillar(BlastPainter paint, State s, BlastLook look, float radius, float fade) {
        float size = s.spec.visualSize();
        float base = Float.isNaN(s.groundDrop) ? -radius : -s.groundDrop;
        float grow = Math.min(1.0F, s.age / 6.0F);
        float top = size * 6.5F * grow;
        float width = size * 0.42F * (0.35F + 0.65F * fade);
        paint.ribbon(new Vector3f(0.0F, base, 0.0F), new Vector3f(0.0F, top, 0.0F), width, width * 0.4F, PILLAR, s.seed & 15, 0.0F, look.flame(), fade);
    }

    // ---- the matter ----

    private static void matter(BlastPainter paint, State s, BlastLook look) {
        BlastTimeline t = s.timeline;
        float age = s.age;
        if (age < 0.0F) {
            return;
        }
        float size = s.spec.visualSize();
        float radius = t.fireballRadius(age);
        float heat = t.heat(age);
        float smoke = t.smoke(age) * look.smokeDensity();
        float k = Math.min(1.0F, age / t.lifeTicks());
        float rise = t.rise(age);
        Vector3f middle = new Vector3f(0.0F, lift(s, look), 0.0F);

        if (look.has(Feature.INVERTED)) {
            // A shadow where a fireball would be: the bright halo drawn before it shows round its edge.
            float hold = Math.max(t.fireballFade(age), smoke);
            for (int i = 0; i < BlastShape.LOBES; i++) {
                Piece lobe = BlastShape.lobe(s.seed, i);
                Vector3f at = new Vector3f(lobe.x(), lobe.y(), lobe.z()).mul(radius).add(middle);
                paint.billboard(at, lobe.size() * radius * PUFF_QUAD, PUFF, (s.seed + i * 3) & 15, 0.0F, look.smoke(), 0.92F * hold);
            }
        }
        if (look.has(Feature.DOME)) {
            float dome = radius * (1.25F + 0.5F * k);
            float strength = 0.6F * smooth(1.0F - age / (t.lifeTicks() * 0.55F)) * Math.min(1.0F, age / 2.0F);
            paint.billboard(middle, dome * PUFF_QUAD, DOME, s.seed & 15, 0.0F, look.smoke(), strength);
        }
        if (smoke > 0.003F) {
            boolean mushroom = look.has(Feature.MUSHROOM);
            float base = Float.isNaN(s.groundDrop) ? -radius * 0.5F : -s.groundDrop;
            Vector3f cap = new Vector3f(0.0F, radius * 0.3F + rise * 1.15F, 0.0F);
            for (int j = 0; j < BlastShape.PUFFS; j++) {
                Piece puff = mushroom ? BlastShape.cap(s.seed, j, k) : BlastShape.puff(s.seed, j, k);
                Vector3f at = new Vector3f(puff.x(), puff.y(), puff.z()).mul(radius);
                if (mushroom) {
                    at.add(cap);
                } else {
                    at.add(0.0F, rise * (0.55F + 0.45F * (j % 3) / 2.0F), 0.0F);
                }
                float strength = smoke * (0.6F + 0.3F * ((j * 5 + s.seed) & 3) / 3.0F);
                paint.billboard(at, puff.size() * radius * PUFF_QUAD, PUFF, (s.seed + j) & 15, heat, look.smoke(), strength);
            }
            if (mushroom) {
                float width = radius * 0.42F * (1.0F + 0.4F * k);
                paint.ribbon(new Vector3f(0.0F, base, 0.0F), cap, width * 1.3F, width, STEM, s.seed & 15, heat, look.smoke(), smoke * 0.85F);
                paint.billboard(cap, radius * 0.9F * (1.0F + 0.6F * k) * PUFF_QUAD, PUFF, (s.seed + 5) & 15, heat, look.smoke(), smoke * 0.9F);
            }
        }
        if (!Float.isNaN(s.groundDrop) && s.groundDrop < size * 1.5F) {
            float near = 1.0F - s.groundDrop / (size * 1.5F);
            float skirt = t.groundRadius(Math.min(age, t.groundTicks())) * 0.85F + size * 0.6F * k;
            float strength = smooth(1.0F - age / (t.groundTicks() * 2.2F)) * Math.min(1.0F, age / 3.0F) * near;
            int dust = mix(look.smoke(), 0x8A7C68, look.has(Feature.HEAVY_DEBRIS) ? 0.2F : 0.55F);
            paint.flat(new Vector3f(0.0F, -s.groundDrop + 0.12F, 0.0F), skirt, s.seed * 0.61F, DUST, s.seed & 15, 0.0F, dust,
                    strength * (look.has(Feature.HEAVY_DEBRIS) ? 0.9F : 0.6F));
        }
    }

    // ---- helpers ----

    /** How far the fireball itself has risen: a mushroom's climbs, the rest only lift. */
    private static float lift(State s, BlastLook look) {
        return s.timeline.rise(s.age) * (look.has(Feature.MUSHROOM) ? 0.55F : 0.2F);
    }

    /** Whether a glitch blast is showing its ghosts this tick: a short pulse in most windows. */
    static boolean glitching(int seed, float age) {
        int window = (int) Math.floor(age / GLITCH_WINDOW);
        float into = age - window * GLITCH_WINDOW;
        return into < GLITCH_PULSE && com.efkrdnz.magical.magic.blast.BlastCrater.unit(seed, window, 5, 3) < 0.75F;
    }

    private static Vector3f sideways(BlastPainter paint, Vector3f at) {
        Vector3f toEye = new Vector3f(paint.eye()).sub(at);
        Vector3f side = new Vector3f(0.0F, 1.0F, 0.0F).cross(toEye);
        return side.lengthSquared() < 1.0E-8F ? new Vector3f(1.0F, 0.0F, 0.0F) : side.normalize();
    }

    static int mix(int a, int b, float k) {
        int r = Math.round((a >> 16 & 255) * (1.0F - k) + (b >> 16 & 255) * k);
        int g = Math.round((a >> 8 & 255) * (1.0F - k) + (b >> 8 & 255) * k);
        int bl = Math.round((a & 255) * (1.0F - k) + (b & 255) * k);
        return r << 16 | g << 8 | bl;
    }

    private static float smooth(float k) {
        float x = Math.max(0.0F, Math.min(1.0F, k));
        return x * x * (3.0F - 2.0F * x);
    }

    public static final class State extends EntityRenderState {
        private BlastSpec spec;
        private BlastTimeline timeline;
        private float age;
        private int seed;
        private float groundDrop = Float.NaN;
    }
}

package com.efkrdnz.magical.client.renderer.blast;

import com.efkrdnz.magical.client.blast.BlastMemo;
import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.efkrdnz.magical.magic.blast.BlastCrater;
import com.efkrdnz.magical.magic.blast.BlastLook;
import com.efkrdnz.magical.magic.blast.BlastLook.Feature;
import com.efkrdnz.magical.magic.blast.BlastShape;
import com.efkrdnz.magical.magic.blast.BlastShape.Piece;
import com.efkrdnz.magical.magic.blast.BlastSignature.Kind;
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
 * Draws a magical explosion from its spec and its age alone, and each attribute's sequence
 * ({@code BlastSignature}) its own way: Inferno's mushroom and condensation dome, Radiance's halos
 * and pillar with no cloud at all, Collapse's cloud spiralling into a black hole with its accretion
 * disk, Deluge's travelling wall of water, the lingering clouds of Blood and the Abyss.
 *
 * <p>Three passes, because two render types share the buffer source and a type is flushed the moment
 * another is asked for: the light on the additive {@code blastGlow()}, then the matter on the
 * alpha-blended {@code blastSmoke()} - the only part that may be dark, a black hole included - and
 * then, only for a collapse, the near half of its disk and its photon ring, which pass in front of
 * the hole. The refraction of the air is a separate pass over the finished frame ({@link BlastShock});
 * the thrown matter is particles ({@code BlastParticles}). Every quad count is fixed by the shape
 * tables, so a blast of any size costs the same to draw.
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
    static final int DISK = 9;
    // Smoke kinds, rendertype_blast_smoke.fsh.
    static final int PUFF = 0;
    static final int DOME = 1;
    static final int DUST = 2;
    static final int STEM = 3;
    static final int WALL = 4;
    static final int HOLE = 5;

    /** A lobe's sphere fills 1/1.3 of its quad (SPHERE in the shader). */
    private static final float LOBE_QUAD = 1.3F;
    private static final float PUFF_QUAD = 1.15F;
    private static final float SHOCK_QUAD = 1.08F;
    /** The hole fills 0.86 of its quad (rendertype_blast_smoke.fsh). */
    private static final float HOLE_QUAD = 1.0F / 0.86F;
    /** The disk's inner edge is 0.34 of its quad; its outer, the quad's edge. */
    private static final float DISK_QUAD = 4.2F;
    private static final int GLITCH_RED = 0xFF3C64;
    private static final int GLITCH_CYAN = 0x3CFFE6;
    private static final int CONDENSATION = 0xEEF3F8;
    private static final int SNAP_LIGHT = 0xC9A6FF;
    /** Ticks in a glitch window, and of them the ticks the ghosts show. */
    private static final int GLITCH_WINDOW = 9;
    private static final int GLITCH_PULSE = 3;
    /** A blast at least this big has a condensation dome in its shock. */
    private static final float CONDENSES_FROM = 5.0F;
    private static final int WALL_PANELS = 24;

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
        if (look.smokeDensity() > 0.0F || look.has(Feature.DOME) || look.has(Feature.INVERTED) || kind(state) == Kind.DELUGE) {
            BlastPainter smoke = new BlastPainter(DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.blastSmoke()), pose, eye);
            matter(smoke, state, look);
        }
        if (state.timeline.collapses() && hole(state) > 0.0F) {
            BlastPainter front = new BlastPainter(DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.blastGlow()), pose, eye);
            holeFront(front, state, look);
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
        Kind kind = kind(s);
        float radius = t.fireballRadius(age);
        float heat = t.heat(age);
        float fade = t.fireballFade(age);
        Vector3f middle = new Vector3f(0.0F, lift(s, look), 0.0F);

        float flashScale = kind == Kind.RADIANCE ? 3.4F : 2.0F;
        paint.billboard(new Vector3f(), size * (flashScale + 1.2F * t.flash(age)), FLASH, s.seed & 15, 0.0F, look.core(), t.flash(age));

        // A collapse's fireball is a dark bloom, and it is gone once the cloud starts falling in.
        float lobeFade = kind == Kind.COLLAPSE ? fade * (1.0F - smooth(t.collapse(age) * 3.0F)) : fade;
        boolean inverted = look.has(Feature.INVERTED);
        for (int i = 0; i < BlastShape.LOBES; i++) {
            Piece lobe = BlastShape.lobe(s.seed, i);
            Vector3f at = new Vector3f(lobe.x(), lobe.y(), lobe.z()).mul(radius).add(middle);
            float r = lobe.size() * radius;
            // Lobes on the outside cool first, so the heart stays bright longest.
            float lobeHeat = i == 0 ? heat : heat * (0.75F + 0.25F * heat);
            int seed = (s.seed + i * 5) & 15;
            if (inverted) {
                paint.billboard(at, r * LOBE_QUAD * 1.45F, HALO, seed, lobeHeat, look.flame(), lobeFade);
                paint.billboard(at, r * LOBE_QUAD * 0.5F, CORE, seed, lobeHeat, look.core(), lobeFade * heat);
            } else {
                paint.billboard(at, r * LOBE_QUAD * 1.2F, HALO, seed, lobeHeat, look.rim(), lobeFade);
                paint.billboard(at, r * LOBE_QUAD, BODY, seed, lobeHeat, look.flame(), lobeFade);
                paint.billboard(at, r * LOBE_QUAD * 0.8F, CORE, seed, lobeHeat, look.core(), lobeFade);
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
        if (kind == Kind.RADIANCE) {
            halos(paint, s, look);
        }
        if (onGround(s)) {
            float ground = t.groundRadius(age);
            float near = 1.0F - s.groundDrop / (size * 1.5F);
            paint.flat(new Vector3f(0.0F, -s.groundDrop + 0.06F, 0.0F), ground, s.seed * 0.37F, GROUND, s.seed & 15, 0.0F,
                    look.flame(), t.groundFade(age) * near);
        }
        if (look.has(Feature.RAYS)) {
            rays(paint, s, look, radius, kind == Kind.BLADESTORM ? 28 : kind == Kind.RADIANCE ? 18 : BlastShape.RAYS);
        }
        if (look.has(Feature.RUNES)) {
            runes(paint, middle, radius, age, s.seed, look, fade);
        }
        if (look.has(Feature.PILLAR)) {
            pillar(paint, s, look, radius, fade, kind == Kind.RADIANCE ? 9.0F : 6.0F);
        }
        if (t.collapses()) {
            holeBack(paint, s, look);
            snap(paint, s, look);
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

    /** Radiance: rings of light running out level with the heart and up on edge, faster than the shock. */
    private static void halos(BlastPainter paint, State s, BlastLook look) {
        BlastTimeline t = s.timeline;
        float size = s.spec.visualSize();
        float life = t.shockTicks() * 2.2F;
        for (int i = 0; i < 3; i++) {
            float age = s.age - i * 2.5F;
            if (age <= 0.0F || age > life) {
                continue;
            }
            float k = age / life;
            float r = size * (1.2F + 3.0F * (1.0F - (1.0F - k) * (1.0F - k))) * (1.0F - 0.15F * i);
            float strength = (1.0F - k) * (1.0F - k) * (i == 0 ? 1.0F : 0.7F);
            paint.flat(new Vector3f(0.0F, i * size * 0.18F, 0.0F), r * SHOCK_QUAD, 0.0F, SHOCK, (s.seed + i) & 15, 0.0F,
                    i == 1 ? look.core() : look.flame(), strength);
        }
    }

    private static void rays(BlastPainter paint, State s, BlastLook look, float radius, int count) {
        BlastTimeline t = s.timeline;
        float life = t.flashTicks() * 4.0F;
        if (s.age > life) {
            return;
        }
        float k = s.age / life;
        float size = s.spec.visualSize();
        float reach = size * (1.0F + 1.4F * (1.0F - (1.0F - k) * (1.0F - k)));
        float strength = (1.0F - k) * (1.0F - k);
        float thin = count > BlastShape.RAYS ? 0.6F : 1.0F;
        for (int i = 0; i < count; i++) {
            float[] d = BlastShape.ray(s.seed, i);
            float length = reach * (0.6F + 0.4F * ((i * 7 + s.seed) & 7) / 7.0F);
            Vector3f from = new Vector3f(d[0], d[1], d[2]).mul(radius * 0.35F);
            Vector3f to = new Vector3f(d[0], d[1], d[2]).mul(length);
            float width = size * 0.07F * (0.6F + strength) * thin;
            paint.ribbon(from, to, width, width * 0.15F, RAY, i & 15, 0.0F, look.core(), strength);
        }
    }

    private static void runes(BlastPainter paint, Vector3f at, float radius, float age, int seed, BlastLook look, float strength) {
        paint.flat(at, radius * 1.7F, age * 0.05F, RUNES, seed & 15, 0.0F, look.flame(), 0.85F * strength);
        paint.flat(new Vector3f(at).add(0.0F, radius * 0.08F, 0.0F), radius * 2.3F, -age * 0.035F, RUNES, (seed + 7) & 15, 0.0F, look.rim(), 0.6F * strength);
    }

    private static void pillar(BlastPainter paint, State s, BlastLook look, float radius, float fade, float height) {
        float size = s.spec.visualSize();
        float base = Float.isNaN(s.groundDrop) ? -radius : -s.groundDrop;
        float grow = Math.min(1.0F, s.age / 6.0F);
        float top = size * height * grow;
        float width = size * 0.42F * (0.35F + 0.65F * fade);
        paint.ribbon(new Vector3f(0.0F, base, 0.0F), new Vector3f(0.0F, top, 0.0F), width, width * 0.4F, PILLAR, s.seed & 15, 0.0F, look.flame(), fade);
    }

    // ---- the black hole ----

    /** The hole's radius now: growing as it eats, shrinking to nothing after the snap. */
    static float hole(State s) {
        BlastTimeline t = s.timeline;
        float size = s.spec.visualSize();
        float c = t.collapse(s.age);
        if (c <= 0.0F) {
            return 0.0F;
        }
        float r = size * (0.08F + 0.3F * smooth(c));
        if (s.age >= t.snapAge()) {
            float after = 1.0F - (s.age - t.snapAge()) / 5.0F;
            r *= Math.max(0.0F, after);
        }
        return r;
    }

    /** The disk round the hole, tilted by the seed; its axes put v running away from the eye. */
    private static Vector3f[] diskAxes(BlastPainter paint, int seed, Vector3f at) {
        float tilt = 0.25F + 0.3F * BlastCrater.unit(seed, 2, 4, 6);
        float turn = BlastCrater.unit(seed, 8, 10, 12) * 6.2832F;
        Vector3f normal = new Vector3f((float) (Math.sin(tilt) * Math.cos(turn)), (float) Math.cos(tilt), (float) (Math.sin(tilt) * Math.sin(turn)));
        Vector3f toEye = new Vector3f(paint.eye()).sub(at);
        Vector3f away = toEye.sub(new Vector3f(normal).mul(toEye.dot(normal))).negate();
        if (away.lengthSquared() < 1.0E-6F) {
            away = new Vector3f(1.0F, 0.0F, 0.0F).sub(new Vector3f(normal).mul(normal.x));
        }
        away.normalize();
        Vector3f across = new Vector3f(normal).cross(away).normalize();
        return new Vector3f[] {across, away};
    }

    private static float diskStrength(State s) {
        BlastTimeline t = s.timeline;
        float c = t.collapse(s.age);
        float after = s.age >= t.snapAge() ? Math.max(0.0F, 1.0F - (s.age - t.snapAge()) / 5.0F) : 1.0F;
        return smooth(Math.min(1.0F, c * 2.5F)) * after;
    }

    /** The whole disk behind the hole: the hole is drawn over it, and the near half again after. */
    private static void holeBack(BlastPainter paint, State s, BlastLook look) {
        float r = hole(s);
        if (r <= 0.0F) {
            return;
        }
        Vector3f[] axes = diskAxes(paint, s.seed, new Vector3f());
        paint.plane(new Vector3f(), r * DISK_QUAD, axes[0], axes[1], DISK, s.seed & 15, 0.0F, look.flame(), diskStrength(s));
    }

    /** The near half of the disk and the thin ring of light at the hole's edge, both in front of the hole. */
    private static void holeFront(BlastPainter paint, State s, BlastLook look) {
        float r = hole(s);
        Vector3f[] axes = diskAxes(paint, s.seed, new Vector3f());
        paint.plane(new Vector3f(), r * DISK_QUAD, axes[0], axes[1], DISK, s.seed & 15, 1.0F, look.flame(), diskStrength(s));
        paint.billboard(new Vector3f(), r * 1.04F * SHOCK_QUAD, SHOCK, (s.seed + 1) & 15, 0.0F, look.core(), 0.8F * diskStrength(s));
    }

    /** The collapse shut: a flash at the heart and a ring of pale violet thrown out. */
    private static void snap(BlastPainter paint, State s, BlastLook look) {
        BlastTimeline t = s.timeline;
        if (s.age < t.snapAge()) {
            return;
        }
        float flash = t.snap(s.age);
        float since = s.age - t.snapAge();
        float size = s.spec.visualSize();
        float k = Math.min(1.0F, since / (6.0F + 3.0F * t.tempo()));
        float ring = size * (0.4F + 3.0F * (1.0F - (1.0F - k) * (1.0F - k)));
        paint.billboard(new Vector3f(), size * 1.6F, FLASH, s.seed & 15, 0.0F, SNAP_LIGHT, flash);
        paint.billboard(new Vector3f(), ring * SHOCK_QUAD, SHOCK, (s.seed + 5) & 15, 0.0F, SNAP_LIGHT, (1.0F - k) * (1.0F - k));
    }

    // ---- the matter ----

    private static void matter(BlastPainter paint, State s, BlastLook look) {
        BlastTimeline t = s.timeline;
        float age = s.age;
        if (age < 0.0F) {
            return;
        }
        Kind kind = kind(s);
        float size = s.spec.visualSize();
        float radius = t.fireballRadius(age);
        float heat = t.heat(age);
        float smoke = t.smoke(age) * look.smokeDensity();
        float k = Math.min(1.0F, age / t.lifeTicks());
        float rise = t.rise(age);
        Vector3f middle = new Vector3f(0.0F, lift(s, look), 0.0F);

        if (look.has(Feature.INVERTED) && kind != Kind.COLLAPSE) {
            // A shadow where a fireball would be: the bright halo drawn before it shows round its edge.
            float hold = Math.max(t.fireballFade(age), smoke);
            shadow(paint, s, look, radius, middle, 0.92F * hold);
        }
        if (look.has(Feature.DOME)) {
            float dome = radius * (1.25F + 0.5F * k);
            float strength = 0.6F * smooth(1.0F - age / (t.lifeTicks() * 0.55F)) * Math.min(1.0F, age / 2.0F);
            paint.billboard(middle, dome * PUFF_QUAD, DOME, s.seed & 15, 0.0F, look.smoke(), strength);
        }
        if (kind == Kind.INFERNO && size >= CONDENSES_FROM && age > 1.0F) {
            // The condensation dome: the shock's own cloud, a white shell racing out and gone in a breath.
            paint.billboard(new Vector3f(), t.shockRadius(age) * 0.92F * PUFF_QUAD, DOME, (s.seed + 2) & 15, 0.0F, CONDENSATION,
                    0.45F * t.shockFade(age));
        }
        if (kind == Kind.COLLAPSE) {
            collapseCloud(paint, s, look);
        } else if (smoke > 0.003F) {
            cloud(paint, s, look, kind, radius, heat, smoke, k, rise);
        }
        if (kind == Kind.DELUGE) {
            wall(paint, s, look);
        }
        if (onGround(s)) {
            float near = 1.0F - s.groundDrop / (size * 1.5F);
            float skirt = t.groundRadius(Math.min(age, t.groundTicks())) * 0.85F + size * 0.6F * k;
            float strength = smooth(1.0F - age / (t.groundTicks() * 2.2F)) * Math.min(1.0F, age / 3.0F) * near;
            boolean heavy = look.has(Feature.HEAVY_DEBRIS) || kind == Kind.INFERNO;
            int dust = mix(look.smoke(), 0x8A7C68, heavy ? 0.2F : 0.55F);
            if (kind == Kind.RADIANCE) {
                dust = 0xE8E2CF;
                strength *= 0.4F;
            }
            paint.flat(new Vector3f(0.0F, -s.groundDrop + 0.12F, 0.0F), skirt, s.seed * 0.61F, DUST, s.seed & 15, 0.0F, dust,
                    strength * (heavy ? 0.9F : 0.6F));
        }
        if (t.collapses()) {
            float r = hole(s);
            if (r > 0.0F) {
                paint.billboard(new Vector3f(), r * HOLE_QUAD, HOLE, s.seed & 15, 0.0F, 0x000000, 1.0F);
            }
        }
    }

    private static void shadow(BlastPainter paint, State s, BlastLook look, float radius, Vector3f middle, float strength) {
        for (int i = 0; i < BlastShape.LOBES; i++) {
            Piece lobe = BlastShape.lobe(s.seed, i);
            Vector3f at = new Vector3f(lobe.x(), lobe.y(), lobe.z()).mul(radius).add(middle);
            paint.billboard(at, lobe.size() * radius * PUFF_QUAD, PUFF, (s.seed + i * 3) & 15, 0.0F, look.smoke(), strength);
        }
    }

    /** The cloud of every blast but a collapse: puffs drifting out and up, a mushroom's cap and stem, a lingering pall. */
    private static void cloud(BlastPainter paint, State s, BlastLook look, Kind kind, float radius, float heat, float smoke, float k, float rise) {
        BlastTimeline t = s.timeline;
        boolean mushroom = look.has(Feature.MUSHROOM);
        boolean lingers = t.lingerLength() > 0;
        // A lingering cloud spreads low and wide over the ground it keeps biting.
        float spread = lingers ? t.cloudRadius(s.age) / Math.max(0.5F, radius) : 1.0F;
        float lifted = lingers ? 0.25F : 1.0F;
        float base = Float.isNaN(s.groundDrop) ? -radius * 0.5F : -s.groundDrop;
        Vector3f cap = new Vector3f(0.0F, radius * 0.3F + rise * 1.15F, 0.0F);
        for (int j = 0; j < BlastShape.PUFFS; j++) {
            Piece puff = mushroom ? BlastShape.cap(s.seed, j, k) : BlastShape.puff(s.seed, j, k);
            Vector3f at = new Vector3f(puff.x(), puff.y() * (lingers ? 0.4F : 1.0F), puff.z()).mul(radius * spread);
            if (mushroom) {
                at.add(cap);
            } else {
                at.add(0.0F, rise * lifted * (0.55F + 0.45F * (j % 3) / 2.0F), 0.0F);
            }
            float strength = smoke * (0.6F + 0.3F * ((j * 5 + s.seed) & 3) / 3.0F);
            paint.billboard(at, puff.size() * radius * PUFF_QUAD * (lingers ? 1.3F : 1.0F), PUFF, (s.seed + j) & 15, heat, look.smoke(), strength);
        }
        if (mushroom) {
            float width = radius * 0.42F * (1.0F + 0.4F * k);
            paint.ribbon(new Vector3f(0.0F, base, 0.0F), cap, width * 1.3F, width, STEM, s.seed & 15, heat, look.smoke(), smoke * 0.85F);
            paint.billboard(cap, radius * 0.9F * (1.0F + 0.6F * k) * PUFF_QUAD, PUFF, (s.seed + 5) & 15, heat, look.smoke(), smoke * 0.9F);
        }
    }

    /** Collapse: a black cloud blooms out, stops, and spirals back into the hole, shrinking as it goes. */
    private static void collapseCloud(BlastPainter paint, State s, BlastLook look) {
        BlastTimeline t = s.timeline;
        float c = t.collapse(s.age);
        float smoke = t.smoke(s.age) * look.smokeDensity();
        if (smoke <= 0.003F) {
            return;
        }
        float bloom = t.cloudRadius(Math.min(s.age, t.collapseStart()));
        float inward = (float) Math.pow(1.0F - c, 1.3F);
        for (int j = 0; j < BlastShape.PUFFS; j++) {
            Piece puff = BlastShape.puff(s.seed, j, Math.min(1.0F, s.age / Math.max(1.0F, t.collapseStart())));
            // Inner puffs turn faster: the cloud winds up as it falls in.
            float turn = c * c * (float) Math.PI * (2.0F + (j % 3));
            float cos = (float) Math.cos(turn);
            float sin = (float) Math.sin(turn);
            float x = puff.x() * cos - puff.z() * sin;
            float z = puff.x() * sin + puff.z() * cos;
            float flatten = 1.0F - 0.6F * c;
            Vector3f at = new Vector3f(x, puff.y() * flatten, z).mul(bloom * 0.55F * inward);
            float r = puff.size() * bloom * 0.45F * (1.0F - 0.75F * c);
            paint.billboard(at, r * PUFF_QUAD, PUFF, (s.seed + j) & 15, 0.0F, look.smoke(), smoke * 0.9F);
        }
        if (c <= 0.0F) {
            shadow(paint, s, look, t.fireballRadius(s.age), new Vector3f(), 0.9F * smoke);
        }
    }

    /** Deluge: a wall of water running out with the ground ring, falling as it goes. */
    private static void wall(BlastPainter paint, State s, BlastLook look) {
        BlastTimeline t = s.timeline;
        float size = s.spec.visualSize();
        float strength = t.groundFade(s.age);
        if (strength <= 0.003F) {
            return;
        }
        float k = Math.min(1.0F, s.age / t.groundTicks());
        float r = t.groundRadius(s.age) * 0.82F + 0.3F;
        float height = size * (1.3F - 0.9F * k);
        float base = Float.isNaN(s.groundDrop) ? -size * 0.5F : -s.groundDrop;
        Vector3f previous = null;
        for (int i = 0; i <= WALL_PANELS; i++) {
            float a = i * (float) (Math.PI * 2.0D) / WALL_PANELS;
            Vector3f at = new Vector3f((float) Math.cos(a) * r, base, (float) Math.sin(a) * r);
            if (previous != null) {
                paint.panel(previous, at, height, WALL, (s.seed + i) & 15, 0.0F, look.smoke(), strength * 0.85F);
            }
            previous = at;
        }
    }

    // ---- helpers ----

    private static Kind kind(State s) {
        return s.timeline.signature().kind();
    }

    private static boolean onGround(State s) {
        return !Float.isNaN(s.groundDrop) && s.groundDrop < s.spec.visualSize() * 1.5F;
    }

    /** How far the fireball itself has risen: a mushroom's climbs, the rest only lift. */
    private static float lift(State s, BlastLook look) {
        return s.timeline.rise(s.age) * (look.has(Feature.MUSHROOM) ? 0.55F : 0.2F);
    }

    /** Whether a glitch blast is showing its ghosts this tick: a short pulse in most windows. */
    static boolean glitching(int seed, float age) {
        int window = (int) Math.floor(age / GLITCH_WINDOW);
        float into = age - window * GLITCH_WINDOW;
        return into < GLITCH_PULSE && BlastCrater.unit(seed, window, 5, 3) < 0.75F;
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

package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.renderer.primordial.DawnRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DawnShape;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a Dawn does to the screen of the client watching it.
 *
 * <p>Everyone inside its reach sees the air turn gold and shimmer over the burning ground, and anyone
 * who looks at the sun takes a flare off it - a whiteout if they stare. A victim standing in its light
 * feels the edge of their picture catch fire and creep inward as their Exposure grows (kept here the
 * way the server keeps it, from the same line to the same sun); in shade they are left an amber cast.
 * Under the Black Sun it turns over: the world goes grey, and a victim in the shade watches it rot -
 * drained, grained, flickering into its own negative. The caster gets the gold, the shimmer and a
 * softer flare, and none of the rest.
 */
final class DawnScreen {
    private static final float GAIN = 1.5F;
    private static final float COOL = 1.0F;
    private static final float[] GOLD = {1.0F, 0.62F, 0.28F};
    private static final float[] ASH = {0.34F, 0.32F, 0.36F};
    /** How near the middle of the view the sun has to be for a flare, as the cosine of the angle off it. */
    private static final float FLARE_CONE = 0.72F;
    private static float exposure;
    private static float lastClock = Float.NaN;
    private static long sightTick = Long.MIN_VALUE;
    private static boolean sightClear;

    private DawnScreen() {}

    static void contribute(PrimordialEntity cast, float partial, LocalPlayer player, Vec3 eye, ScreenMix mix) {
        DawnShape shape = DawnRenderer.shape(cast);
        float t = DawnRenderer.time(cast, partial);
        boolean spared = cast.exempts(player.getId());
        Vec3 origin = cast.getPosition(partial);
        Vec3 sun = origin.add(DawnRenderer.sunOffset(shape, t));
        float vis = DawnRenderer.visibility(shape, t);
        float light = t < 0.0F ? 0.0F : (float) shape.intensity(t);
        float reach = (float) shape.radius();
        float flat = (float) Math.hypot(eye.x - origin.x, eye.z - origin.z);
        float inside = 1.0F - smooth((flat - reach) / (reach * 0.3F));

        boolean lit = clearTo(cast, player, eye, sun);
        float dt = step(cast.level().getGameTime() + partial);

        look(shape, player, partial, eye, sun, vis, lit, spared, mix);
        air(shape, light, inside, spared, mix);
        if (t >= 0.0F && t < 14.0F) {
            ignite(t, inside, spared, mix);
        }
        if (spared || inside <= 0.3F || light <= 0.0F) {
            cool(dt);
            return;
        }
        boolean harmed = shape.black() != lit;
        exposure = Mth.clamp(exposure + dt * (harmed ? GAIN * light : -COOL), 0.0F, 100.0F);
        float e = exposure / 100.0F;
        if (shape.black()) {
            blackSun(lit, e, light, cast.level().getGameTime(), mix);
        } else {
            plainSun(lit, e, light, mix);
        }
    }

    /** The sun on the screen: a flare off it when looked at with nothing in the way, a whiteout when stared at. */
    private static void look(DawnShape shape, LocalPlayer player, float partial, Vec3 eye, Vec3 sun, float vis, boolean lit,
            boolean spared, ScreenMix mix) {
        Vec3 toSun = sun.subtract(eye).normalize();
        float facing = (float) player.getViewVector(partial).dot(toSun);
        float k = smooth((facing - FLARE_CONE) / (1.0F - FLARE_CONE));
        if (k <= 0.0F || !lit) {
            return;
        }
        if (shape.black()) {
            if (!spared) {
                mix.chroma(0.5F * k * vis);
                mix.grain(0.25F * k * vis);
            }
            return;
        }
        mix.flare(sun, (spared ? 0.55F : 0.9F) * k * vis);
        float stare = k * k * k * k * k * k;
        mix.whiteout(stare * vis * (spared ? 0.1F : 0.3F));
    }

    /** The air inside the reach: gold and shimmering over the burn, ash-grey under the Black Sun. */
    private static void air(DawnShape shape, float light, float inside, boolean spared, ScreenMix mix) {
        float a = light * inside;
        if (a <= 0.0F) {
            return;
        }
        if (shape.black()) {
            mix.fog(ASH[0], ASH[1], ASH[2], 0.55F * a);
            mix.desaturate(0.35F * a);
            return;
        }
        mix.fog(GOLD[0], GOLD[1], GOLD[2], 0.45F * a);
        mix.haze(0.55F * a);
        mix.tint(GOLD[0], GOLD[1], GOLD[2], (spared ? 0.08F : 0.12F) * a);
    }

    /** The sun catching: a flash and a shove as it kindles. */
    private static void ignite(float t, float inside, boolean spared, ScreenMix mix) {
        float k = 1.0F - t / 14.0F;
        mix.whiteout(k * k * inside * (spared ? 0.2F : 0.45F));
        mix.shake(k * inside * (spared ? 0.35F : 1.1F));
        mix.fovKick(0.05F * k * inside);
    }

    /** In the light the picture burns from the edges in; in the shade an amber cast and the shimmer. */
    private static void plainSun(boolean lit, float e, float light, ScreenMix mix) {
        if (e > 0.0F) {
            mix.edgeBurn(e * 0.95F);
            mix.tint(1.0F, 0.55F, 0.25F, 0.3F * e);
            mix.vignette(0.3F * e);
            mix.haze(0.6F + 0.5F * e);
            if (e > 0.3F) {
                mix.shake(0.12F * e);
            }
        }
        if (!lit) {
            mix.tint(1.0F, 0.75F, 0.42F, 0.22F * light);
        }
    }

    /** Under the Black Sun the shade is where it hurts: the world drains, grains and flickers negative. */
    private static void blackSun(boolean lit, float e, float light, long gameTime, ScreenMix mix) {
        if (lit) {
            mix.desaturate(0.45F * light);
        }
        if (e <= 0.0F) {
            return;
        }
        mix.edgeRot(0.95F * e);
        mix.desaturate(0.85F * e);
        mix.darken(0.15F * e);
        mix.vignette(0.5F * e);
        mix.grain(0.4F * e);
        mix.chroma(0.4F * e);
        long beat = gameTime / 3L;
        if (hash(beat) < 0.1F * e) {
            mix.invert(1.0F);
        }
        if (e > 0.5F) {
            mix.tear(0.4F * (e - 0.5F) * 2.0F);
        }
    }

    /** Whether nothing stands between the eye and the sun; asked once a tick, it is a long line. */
    private static boolean clearTo(PrimordialEntity cast, LocalPlayer player, Vec3 eye, Vec3 sun) {
        long tick = cast.level().getGameTime();
        if (tick != sightTick) {
            sightTick = tick;
            sightClear = cast.level().clip(new ClipContext(sun, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                    .getType() == HitResult.Type.MISS;
        }
        return sightClear;
    }

    /** Ticks since the last frame, never more than a few, so a pause or a lag spike is not an hour in the sun. */
    private static float step(float clock) {
        float dt = Float.isNaN(lastClock) ? 0.0F : Mth.clamp(clock - lastClock, 0.0F, 5.0F);
        lastClock = clock;
        return dt;
    }

    private static void cool(float dt) {
        exposure = Math.max(0.0F, exposure - dt * COOL * 2.0F);
    }

    private static float hash(long n) {
        long h = n * 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private static float smooth(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }
}

package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.renderer.primordial.DeepRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DeepShape;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What a Deep does to the screen of the client watching it.
 *
 * <p>An eye under its water - the sea, the wave or a channel, by the same test the server drowns
 * bodies with - sees what an eye under water sees: teal fog pulled in close and closer the deeper it
 * is, the light dimming, the picture wobbling and the bright net of caustics drifting over it, and
 * every sound muffled. A victim running out of air watches the edges close in. The body the teeth
 * are closing on feels them: the dark gathering round the picture as the ring shuts, then the bite.
 * The Brine Wall shakes the ground as it comes and throws the picture about as it carries a body.
 * The caster under their own sea gets a clearer version and none of the rest.
 */
final class DeepScreen {
    private static final float[] FOG = {0.04F, 0.2F, 0.25F};
    private static final float[] TEAL = {0.45F, 0.8F, 0.85F};

    private DeepScreen() {}

    static void contribute(PrimordialEntity cast, float partial, LocalPlayer player, Vec3 eye, ScreenMix mix) {
        DeepShape shape = cast.deep();
        float t = DeepRenderer.time(cast, partial);
        boolean spared = cast.exempts(player.getId());
        Vec3 origin = cast.getPosition(partial);
        double x = eye.x - origin.x;
        double y = eye.y - origin.y;
        double z = eye.z - origin.z;
        double flat = Math.sqrt(x * x + z * z);
        if (t >= 0.0F && t < 40.0F && flat < shape.radius() * 1.3D) {
            float k = 1.0F - t / 40.0F;
            mix.shake(k * (spared ? 0.25F : 0.8F));
        }
        if (shape.inSea(x, y, z, t)) {
            under(shape, t, x, y, z, flat, spared, player, mix);
        }
        if (!spared && cast.mark() == player.getId()) {
            teeth(t, mix);
        }
        if (shape.wall()) {
            wave(shape, t, flat, y, spared, mix);
        }
    }

    private static void under(DeepShape shape, float t, double x, double y, double z, double flat, boolean spared,
            LocalPlayer player, ScreenMix mix) {
        double top = switch (shape.mode()) {
            case SEA, STILL -> shape.surface(x, z, t);
            case WALL -> shape.water(flat, t);
            case UNDERTOW -> DeepShape.CHANNEL_LEVEL;
        };
        float deep = Mth.clamp((float) ((top - y) / DeepShape.DEPTH), 0.0F, 1.0F);
        if (shape.undertow()) {
            deep = Mth.clamp((float) ((top - y) / DeepShape.CHANNEL_DEPTH), 0.0F, 1.0F);
        }
        if (spared) {
            mix.fog(FOG[0], FOG[1], FOG[2], 0.6F);
            mix.fogFar(64.0F - 24.0F * deep);
            mix.tint(TEAL[0], TEAL[1], TEAL[2], 0.12F);
            mix.wobble(0.3F);
            mix.caustics(0.4F * (1.0F - deep * 0.6F));
            return;
        }
        mix.fog(FOG[0], FOG[1], FOG[2], 0.95F);
        mix.fogFar(Mth.lerp(deep, 42.0F, 12.0F));
        mix.tint(TEAL[0], TEAL[1], TEAL[2], 0.3F);
        mix.wobble(0.9F);
        mix.caustics(0.8F * (1.0F - deep * 0.7F));
        mix.darken(0.35F * deep);
        mix.duck(0.45F);
        if (shape.still()) {
            mix.desaturate(0.25F);
        }
        float air = player.getAirSupply() / (float) Math.max(1, player.getMaxAirSupply());
        if (air < 0.4F) {
            float k = (0.4F - Math.max(0.0F, air)) / 0.4F;
            mix.vignette(0.7F * k);
            mix.desaturate(0.35F * k);
            mix.chroma(0.25F * k);
        }
    }

    /** The ring of teeth closing on this body: the dark gathers as it shuts, then the bite. */
    private static void teeth(float t, ScreenMix mix) {
        int age = (int) Math.floor(t);
        float p = Math.floorMod(age + DeepShape.TEETH_LEAD, DeepShape.TEETH_EVERY) + (t - age);
        float lead = DeepShape.TEETH_LEAD;
        if (p <= lead) {
            float k = p / lead;
            mix.vignette(0.75F * k);
            mix.shake(0.3F * k);
        } else if (p < lead + 8.0F) {
            float k = 1.0F - (p - lead) / 8.0F;
            mix.shake(2.2F * k);
            mix.chroma(0.6F * k);
            mix.darken(0.45F * k);
            mix.fovKick(0.06F * k);
        }
    }

    /** The Brine Wall coming: the ground shakes as it nears; caught in it, the picture is thrown about. */
    private static void wave(DeepShape shape, float t, double flat, double y, boolean spared, ScreenMix mix) {
        if (t < 0.0F || t > DeepShape.WALL_TICKS + 20) {
            return;
        }
        double gap = flat - shape.wallFront(t);
        if (gap > 0.0D && gap < 48.0D) {
            float k = 1.0F - (float) (gap / 48.0D);
            mix.shake(k * k * (spared ? 0.3F : 1.2F));
        }
        if (!spared && shape.carries(flat, y, t)) {
            mix.shake(1.6F);
            mix.roll(Mth.sin(t * 0.3F) * 8.0F);
            mix.wobble(1.0F);
            mix.tint(TEAL[0], TEAL[1], TEAL[2], 0.35F);
        }
    }
}

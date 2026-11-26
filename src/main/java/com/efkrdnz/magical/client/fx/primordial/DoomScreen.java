package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.renderer.primordial.DoomRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DoomShape;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What a Doom does to the screen of the client watching it.
 *
 * <p>Everyone sees the sky bend round the star (the lens). A victim under the shadow watches the
 * world drain and close in as it falls, the vignette beating with the heartbeat; at the landing the
 * screen inverts, the camera is thrown and the sound drops away to almost nothing before it comes
 * back; a victim who lives through being under it is left with three seconds of a broken picture.
 * The caster gets the lens, a lighter flash and a rumble, and none of the rest.
 */
final class DoomScreen {
    private static final float[] VIOLET = {0.80F, 0.66F, 1.0F};
    /** The share of the disc reach the lens bends from: the disc itself is drawn already bent. */
    private static final float DISC_REACH = 5.4F;
    private static final float CORRUPTION_TICKS = 60.0F;

    private DoomScreen() {}

    static void contribute(PrimordialEntity cast, float partial, LocalPlayer player, Vec3 eye, ScreenMix mix) {
        DoomShape shape = DoomRenderer.shape(cast);
        float t = cast.ageAt(cast.level().getGameTime()) + partial;
        boolean spared = cast.exempts(player.getId());
        Vec3 origin = cast.getPosition(partial);
        float shadowR = (float) shape.shadowRadius();
        float erase = (float) shape.eraseRadius();
        for (int i = 0; i < shape.stars(); i++) {
            double gx = origin.x + shape.offsetX(i);
            double gz = origin.z + shape.offsetZ(i);
            float tt = Math.max(0.0F, t);
            float flat = (float) Math.hypot(eye.x - gx, eye.z - gz);
            float under = 1.0F - smooth((flat - shadowR * 0.85F) / (shadowR * 0.9F));
            float scale = DoomRenderer.starScale(shape, i, t);
            if (scale > 0.0F) {
                Vec3 star = new Vec3(gx, origin.y + shape.height(i, tt), gz);
                float reach = (float) shape.starRadius() * scale * DISC_REACH;
                mix.lens(star, reach, 0.25F * DoomRenderer.starVisibility(shape, i, t), eye);
            }
            float since = t - shape.impact(i);
            if (t < 0.0F) {
                if (!spared) {
                    mix.vignette(0.18F * under * (1.0F + t / PrimordialEntity.OMEN));
                }
                continue;
            }
            if (since < 0.0F) {
                descent(shape, i, t, under, spared, mix);
            } else {
                landing(since, flat, erase, shadowR, under, spared, mix);
            }
        }
    }

    /** The fall: the world draining toward the shadow, the dark closing in on the beat. */
    private static void descent(DoomShape shape, int i, float t, float under, boolean spared, ScreenMix mix) {
        float fall = (float) shape.fall(i, t);
        float approach = fall * fall * under;
        if (approach <= 0.0F) {
            return;
        }
        if (spared) {
            mix.desaturate(0.25F * approach);
            mix.shake(0.12F * approach);
            return;
        }
        // A beat every second, the same one the server sounds, quickening the dark round the edge.
        float beat = (float) Math.exp(-((t % 20.0F) / 3.5F));
        mix.vignette(0.55F * approach + 0.25F * beat * approach);
        mix.desaturate(0.75F * approach);
        mix.chroma(0.45F * approach * approach);
        mix.tint(VIOLET[0], VIOLET[1], VIOLET[2], 0.3F * approach);
        mix.darken(0.28F * approach);
        mix.fog(0.05F, 0.02F, 0.09F, 0.85F * approach);
        mix.shake(0.1F + 0.5F * approach * fall);
    }

    /** The landing and what follows it. */
    private static void landing(float since, float flat, float erase, float shadowR, float under, boolean spared, ScreenMix mix) {
        float near = 1.0F - smooth((flat - erase) / (shadowR * 3.0F));
        if (near <= 0.0F) {
            return;
        }
        float flash = Math.max(0.0F, 1.0F - since / 7.0F);
        float throwBack = (float) Math.exp(-since / 14.0F);
        if (!spared && since < 2.0F && under > 0.3F) {
            mix.invert(1.0F);
        }
        mix.whiteout(flash * flash * near * (spared ? 0.35F : 0.85F));
        mix.shake(throwBack * near * (spared ? 1.0F : 3.2F));
        mix.fovKick(0.14F * near * (float) Math.exp(-since / 8.0F));
        float envelope = since < 20.0F ? 1.0F : (float) Math.exp(-(since - 20.0F) / 10.0F);
        mix.duck(1.0F - (spared ? 0.5F : 0.92F) * near * envelope);
        if (!spared && under > 0.5F && since < CORRUPTION_TICKS) {
            float k = 1.0F - since / CORRUPTION_TICKS;
            mix.glitch(k);
            mix.tear(0.8F * k);
            mix.grain(0.6F * k);
            mix.chroma(k);
            mix.desaturate(0.5F * k);
            mix.vignette(0.4F * k);
        }
    }

    private static float smooth(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }
}

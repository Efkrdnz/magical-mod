package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.renderer.primordial.BeforeRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.BeforeShape;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What Before does to the screen of the client watching it.
 *
 * <p>Every eye, inside the dome or out, sees colour stop at it: whatever lies under the dome is drawn
 * grey and the line where it meets the world is lit (the post pass's colour stop). The caster sees
 * no more than that - the world grey, because the blocks are - and a body the dome has unnamed gets
 * the whole corruption: the picture drained to monochrome with a faint warm tint, film grain, the
 * colours split, tiles of the screen jumping, rows tearing whenever it is hurt, and every sound
 * pressed down under the hum. The front passing under an eye, and the law landing, shake the ground.
 */
final class BeforeScreen {
    private static final float WARM_R = 1.0F;
    private static final float WARM_G = 0.93F;
    private static final float WARM_B = 0.82F;
    /** How long the corruption takes to close over a body once the law holds. */
    private static final float SETTLE = 20.0F;
    private static final float FRONT_FELT = 6.0F;

    private BeforeScreen() {}

    static void contribute(PrimordialEntity cast, float partial, LocalPlayer player, Vec3 eye, ScreenMix mix) {
        BeforeShape shape = cast.before();
        float t = BeforeRenderer.time(cast, partial);
        Vec3 origin = cast.getPosition(partial);
        float dome = (float) shape.dome(t, PrimordialEntity.OMEN);
        if (dome > 0.0F) {
            mix.colourStop(origin, (float) shape.radius(), BeforeShape.BELOW, dome);
        }
        boolean spared = cast.exempts(player.getId());
        double x = eye.x - origin.x;
        double y = eye.y - origin.y;
        double z = eye.z - origin.z;
        double flat = Math.sqrt(x * x + z * z);
        if (t >= 0.0F && t < 16.0F && flat < shape.radius() * 1.3D) {
            mix.shake((1.0F - t / 16.0F) * (spared ? 0.2F : 0.6F));
        }
        float front = BeforeRenderer.frontStrength(shape, t);
        double gap = Math.abs(flat - BeforeRenderer.frontRadius(shape, t));
        if (front > 0.0F && gap < FRONT_FELT) {
            mix.shake((float) (1.0D - gap / FRONT_FELT) * front * (spared ? 0.15F : 0.45F));
        }
        if (!spared && shape.holds(t) && shape.inside(x, y, z)) {
            unnamed(t, player, mix);
        }
    }

    /** The full corruption, closing over the body as the law holds and opening as it ends. */
    private static void unnamed(float t, LocalPlayer player, ScreenMix mix) {
        float k = Mth.clamp(t / SETTLE, 0.0F, 1.0F);
        mix.desaturate(k);
        mix.tint(WARM_R, WARM_G, WARM_B, 0.18F * k);
        mix.grain(0.55F * k);
        mix.chroma(0.3F * k);
        mix.glitch(0.45F * k);
        mix.vignette(0.2F * k);
        mix.duck(1.0F - 0.7F * k);
        if (player.hurtTime > 0) {
            mix.tear(0.9F * player.hurtTime / Math.max(1, player.hurtDuration));
        }
    }
}

package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.apex.MovingGroundClient;
import com.efkrdnz.magical.client.renderer.primordial.SunderRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.SunderShape;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What a Sunder does to the screen of the client watching it.
 *
 * <p>When the seam bites, the world splits: a victim near the cut sees the picture tear into rows
 * slid sideways and its colours part, and everyone takes the flash. The ground tearing loose is a
 * hard jolt and the crash a harder one, with the air full of dust after it. Whoever rides a piece
 * leans with it, slowly. The caster gets the flash, the jolts at half and the lean, and none of the
 * tearing.
 */
final class SunderScreen {
    private static final float TEAR_REACH = 40.0F;
    private static final float[] DUST = {0.42F, 0.36F, 0.3F};

    private SunderScreen() {}

    static void contribute(PrimordialEntity cast, float partial, LocalPlayer player, Vec3 eye, ScreenMix mix) {
        SunderShape shape = SunderRenderer.shape(cast);
        float t = cast.ageAt(cast.level().getGameTime()) + partial;
        if (t < 0.0F) {
            return;
        }
        boolean spared = cast.exempts(player.getId());
        Vec3 origin = cast.getPosition(partial);
        double dx = eye.x - origin.x;
        double dz = eye.z - origin.z;
        double s = shape.s(dx, dz);
        double a = shape.a(dx, dz);
        float fromCut = (float) Math.max(0.0D, shape.chasmDistance(s, a));
        float near = Float.isInfinite(fromCut) ? 0.0F : 1.0F - smooth(fromCut / TEAR_REACH);
        bite(t, near, spared, mix);
        for (int p = 0; p < shape.pieces(); p++) {
            Vec3 middle = origin.add(shape.x(shape.centreS(p), shape.centreA(p)), 0.0D, shape.z(shape.centreS(p), shape.centreA(p)));
            float close = 1.0F - smooth((float) (middle.distanceTo(eye) - shape.pieceReach()) / 90.0F);
            jolts(shape, p, t, close, spared, mix);
        }
        if (MovingGroundClient.riding(cast.getId())) {
            ride(shape, s, a, t, mix);
        }
    }

    /** The seam landing and the split running out: a flash, and for a victim the picture torn apart. */
    private static void bite(float t, float near, boolean spared, ScreenMix mix) {
        float since = t - SunderShape.SEAM_TICKS;
        if (since >= 0.0F && since < 10.0F) {
            float k = 1.0F - since / 10.0F;
            mix.whiteout(k * k * (0.06F + 0.12F * near) * (spared ? 0.5F : 1.0F));
            mix.shake((spared ? 0.6F : 1.6F) * k * (0.4F + 0.6F * near));
        }
        float active = SunderShape.SEAM_TICKS + SunderShape.OPEN_TICKS + 40.0F;
        if (spared || near <= 0.0F || t < SunderShape.SEAM_TICKS - 4.0F || t > active) {
            return;
        }
        float k = t < SunderShape.SEAM_TICKS ? 1.0F : 1.0F - smooth((t - SunderShape.SEAM_TICKS - SunderShape.OPEN_TICKS) / 40.0F);
        mix.tear(0.85F * near * k);
        mix.chroma(0.5F * near * k);
        mix.glitch(0.25F * near * k * k);
    }

    /** The tear loose and the crash: jolts, a punch of the field of view, dust in the air after. */
    private static void jolts(SunderShape shape, int p, float t, float close, boolean spared, ScreenMix mix) {
        if (close <= 0.0F) {
            return;
        }
        float scale = spared ? 0.5F : 1.0F;
        float lifted = t - shape.liftAt(p);
        if (lifted >= 0.0F && lifted < 40.0F) {
            float k = (float) Math.exp(-lifted / 10.0F);
            mix.shake(1.4F * k * close * scale);
        }
        if (shape.airborne(p, t) && !shape.severance()) {
            mix.shake(0.08F * close);
        }
        if (shape.severance() && lifted >= 0.0F && lifted < SunderShape.SINK + 10.0F) {
            mix.shake(0.6F * close * scale);
        }
        float landed = t - shape.landAt(p);
        if (shape.severance() || landed < 0.0F || landed >= 120.0F) {
            return;
        }
        float k = (float) Math.exp(-landed / 12.0F);
        mix.shake(3.0F * k * close * scale);
        mix.fovKick(0.1F * k * close);
        if (landed < 4.0F) {
            mix.whiteout(0.25F * close * scale * (1.0F - landed / 4.0F));
        }
        float dust = 1.0F - smooth(landed / 120.0F);
        mix.fog(DUST[0], DUST[1], DUST[2], 0.6F * dust * close);
        if (!spared) {
            mix.desaturate(0.3F * dust * close);
            mix.vignette(0.35F * k * close);
        }
    }

    /** Riding a piece: the camera leans with it. */
    private static void ride(SunderShape shape, double s, double a, float t, ScreenMix mix) {
        for (int p = 0; p < shape.pieces(); p++) {
            if (shape.piece(s, a) == p && shape.airborne(p, t)) {
                mix.roll((float) Math.toDegrees(Math.atan(shape.tiltS(p, t))) * 0.8F);
            }
        }
    }

    private static float smooth(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }
}

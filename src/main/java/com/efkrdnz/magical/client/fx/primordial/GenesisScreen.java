package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.apex.GenesisClient;
import com.efkrdnz.magical.client.apex.MovingGroundClient;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.primordial.shape.GenesisIslands;
import com.efkrdnz.magical.magic.primordial.shape.GenesisNeedles;
import com.efkrdnz.magical.magic.primordial.shape.GenesisShape;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What a Genesis does to the screen of the client watching it. Creation, not unmaking: no colour is
 * taken and nothing is torn. The ground rumbles under the omen and the rise, hardest while the land
 * climbs fastest; a body carried up a slope leans with it; the air at the foot of the mountain is
 * thick with dust; the Spire's arrival is a flash. Islands tearing loose jolt whoever is near. The
 * caster feels all of it at half.
 */
final class GenesisScreen {
    private static final float[] DUST = {0.46F, 0.4F, 0.33F};
    private static final float REACH = 90.0F;

    private GenesisScreen() {}

    static void contribute(PrimordialEntity cast, float partial, LocalPlayer player, Vec3 eye, ScreenMix mix) {
        float t = cast.ageAt(cast.level().getGameTime()) + partial;
        if (t < -PrimordialRules.OMEN) {
            return;
        }
        float scale = cast.exempts(player.getId()) ? 0.5F : 1.0F;
        Vec3 origin = cast.getPosition(partial);
        double dx = eye.x - origin.x;
        double dz = eye.z - origin.z;
        if (cast.movingGround() instanceof GenesisIslands islands) {
            islands(cast, islands, t, origin, eye, scale, mix);
            return;
        }
        float far = (float) Math.hypot(dx, dz);
        float near = 1.0F - smooth((far - (float) cast.radius()) / REACH);
        if (t < 0.0F) {
            mix.shake(0.35F * near * scale * (t + PrimordialRules.OMEN) / PrimordialRules.OMEN);
            return;
        }
        if ("wildwood".equals(cast.perk())) {
            if (t < cast.duration() * 0.55F) {
                mix.shake(0.3F * near * scale);
            }
            return;
        }
        if ("spire".equals(cast.perk())) {
            field(cast.genesis(), t, near, scale, mix);
            return;
        }
        mountain(cast, cast.genesis(), t, dx, dz, far, near, scale, player, mix);
    }

    /**
     * The Spire's field: a hard rumble while the sweep runs, a jolt as the stab needles burst, a restless
     * shudder while the field breaks, and the great spire's arrival as a flash.
     */
    private static void field(GenesisShape spire, float t, float near, float scale, ScreenMix mix) {
        float stab = t - GenesisNeedles.STAB_AT;
        float end = GenesisNeedles.FIELD_FROM + GenesisNeedles.FIELD_SPREAD + 34.0F;
        if (t < GenesisNeedles.STAB_AT) {
            mix.shake(0.7F * near * scale);
        } else if (t < end) {
            float jolt = 1.8F * (float) Math.exp(-stab / 4.0F);
            float shudder = 0.45F + 0.25F * Mth.sin(t * 1.7F) * Mth.sin(t * 0.43F);
            mix.shake((jolt + shudder) * near * scale);
        }
        float since = stab - spire.rise();
        if (since >= 0.0F && since < 12.0F) {
            float k = 1.0F - since / 12.0F;
            mix.whiteout(0.18F * k * k * near * scale);
            mix.shake(2.2F * k * near * scale);
            mix.fovKick(0.08F * k * near);
        }
    }

    private static void mountain(PrimordialEntity cast, GenesisShape shape, float t, double dx, double dz, float far, float near,
            float scale, LocalPlayer player, ScreenMix mix) {
        float rise = shape.rise();
        if (t <= rise + 10.0F) {
            // How fast the land is climbing, 1 at its fastest (the first tick) and falling away to nothing.
            float pace = (float) ((shape.grown(t + 1.0F) - shape.grown(t)) * rise / 2.5D);
            mix.shake((0.25F + 1.1F * pace) * near * scale);
            float foot = (float) shape.foot(Math.atan2(dz, dx));
            float inDust = 1.0F - smooth(Math.abs(far - foot) / 14.0F);
            if (inDust > 0.0F) {
                mix.grain(0.4F * inDust * (0.3F + 0.7F * pace));
                mix.fog(DUST[0], DUST[1], DUST[2], 0.45F * inDust * (0.4F + 0.6F * pace));
            }
            if (GenesisClient.riding(cast.getId())) {
                lean(shape, t, dx, dz, pace, player, mix);
            }
        }
    }

    /** A carried body leans with the slope across its view, more while the land climbs fast. */
    private static void lean(GenesisShape shape, float t, double dx, double dz, float pace, LocalPlayer player, ScreenMix mix) {
        double grown = shape.grown(t);
        double gx = (shape.height(dx + 1.5D, dz) - shape.height(dx - 1.5D, dz)) / 3.0D * grown;
        double gz = (shape.height(dx, dz + 1.5D) - shape.height(dx, dz - 1.5D)) / 3.0D * grown;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        // Facing +Z at yaw 0, so the player's right hand is -X.
        double across = gx * -Mth.cos(yaw) + gz * -Mth.sin(yaw);
        float degrees = (float) Math.toDegrees(Math.atan(across)) * (0.25F + 0.5F * pace);
        mix.roll(Mth.clamp(degrees, -9.0F, 9.0F));
    }

    /** Islands: a jolt as each near one tears loose, a hum of rumble while they hang. */
    private static void islands(PrimordialEntity cast, GenesisIslands islands, float t, Vec3 origin, Vec3 eye, float scale, ScreenMix mix) {
        for (int p = 0; p < islands.pieces(); p++) {
            double x = origin.x + islands.centreX(p);
            double z = origin.z + islands.centreZ(p);
            float close = 1.0F - smooth((float) (Math.hypot(eye.x - x, eye.z - z) - islands.size(p)) / 40.0F);
            if (close <= 0.0F) {
                continue;
            }
            float since = t - islands.liftAt(p);
            if (since >= 0.0F && since < 30.0F) {
                mix.shake(1.2F * (float) Math.exp(-since / 8.0F) * close * scale);
            }
            if (islands.airborne(p, t)) {
                mix.shake(0.1F * close);
            }
        }
        if (MovingGroundClient.riding(cast.getId())) {
            mix.shake(0.15F);
        }
    }

    private static float smooth(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }
}

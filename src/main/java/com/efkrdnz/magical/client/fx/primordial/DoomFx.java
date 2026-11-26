package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.renderer.primordial.DoomRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DoomShape;
import com.efkrdnz.magical.magic.visual.sigil.Sigil;
import com.efkrdnz.magical.magic.visual.sigil.SigilInk;
import com.efkrdnz.magical.magic.visual.sigil.SigilMotion;
import com.efkrdnz.magical.particle.SigilParticleOptions;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Doom as matter: dust and motes lifting off the ground toward the star as it comes, the blast and
 * the ring of dust thrown out over the ground when it lands, flakes of the void burning off the shell
 * as it goes, motes still rising out of the wound, and the sigil over a Seed mark.
 */
final class DoomFx {
    private static final int VIOLET = 0xC9A6F5;
    private static final int PALE = 0xEBDDFF;
    private static final int SMOKE = 0x2A2033;
    private static final float RING_TICKS = 50.0F;

    private DoomFx() {}

    static void tick(PrimordialEntity cast, PrimordialFx.Emitter out) {
        Level level = cast.level();
        DoomShape shape = DoomRenderer.shape(cast);
        int t = cast.age();
        Vec3 origin = cast.position();
        for (int i = 0; i < shape.stars(); i++) {
            double gx = origin.x + shape.offsetX(i);
            double gz = origin.z + shape.offsetZ(i);
            int since = t - shape.impact(i);
            if (t >= 0 && since < 0) {
                lift(level, shape, i, t, gx, origin.y, gz, out);
            } else if (since >= 0) {
                landed(level, shape, i, since, gx, origin.y, gz, out);
            }
        }
        seed(cast, shape, t, out);
    }

    /** The ground giving itself up to the star: dark dust at the feet, pale motes climbing. */
    private static void lift(Level level, DoomShape shape, int i, int t, double gx, double gy, double gz, PrimordialFx.Emitter out) {
        float fall = (float) shape.fall(i, t);
        if (fall < 0.3F) {
            return;
        }
        float k = (fall - 0.3F) / 0.7F;
        double spread = shape.shadowRadius() * 0.9D;
        double starY = gy + shape.height(i, t);
        int dust = out.count(2.0F + 10.0F * k * k);
        for (int n = 0; n < dust; n++) {
            double[] at = ground(level, gx, gz, spread, out);
            out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), SMOKE, 2.2F + 1.6F * out.random()),
                    at[0], at[1] + 0.2D, at[2], 0.0D, 0.03D + 0.08D * k, 0.0D);
        }
        int motes = out.count(1.0F + 6.0F * k);
        for (int n = 0; n < motes; n++) {
            double[] at = ground(level, gx, gz, spread * 0.7D, out);
            double rise = 0.25D + 0.6D * k;
            double toX = (gx - at[0]) * 0.012D;
            double toZ = (gz - at[2]) * 0.012D;
            out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), out.random() < 0.3F ? PALE : VIOLET, 1.0F + out.random()),
                    at[0], at[1] + 0.5D, at[2], toX, Math.min(rise, (starY - at[1]) * 0.02D + 0.1D), toZ);
        }
    }

    /** The blast, the ring of dust, the flakes off the shell and the wound breathing out the void. */
    private static void landed(Level level, DoomShape shape, int i, int since, double gx, double gy, double gz, PrimordialFx.Emitter out) {
        double erase = shape.eraseRadius();
        if (since == 0) {
            out.emit(ParticleTypes.EXPLOSION_EMITTER, gx, gy + 1.0D, gz, 0.0D, 0.0D, 0.0D);
            int blasts = out.count(3.0F + (float) erase * 0.08F);
            for (int n = 0; n < blasts; n++) {
                double a = out.random() * Mth.TWO_PI;
                double r = Math.sqrt(out.random()) * erase * 0.7D;
                out.emit(ParticleTypes.EXPLOSION, gx + Math.cos(a) * r, gy + 1.0D + out.random() * 3.0D,
                        gz + Math.sin(a) * r, 0.0D, 0.0D, 0.0D);
            }
        }
        if (since < RING_TICKS) {
            float k = since / RING_TICKS;
            double radius = erase * (0.85D + 1.65D * (1.0D - (1.0D - k) * (1.0D - k)));
            int puffs = out.count(18.0F * (1.0F - k) * (float) Math.min(3.0D, erase / 12.0D));
            for (int n = 0; n < puffs; n++) {
                double a = out.random() * Mth.TWO_PI;
                double x = gx + Math.cos(a) * radius;
                double z = gz + Math.sin(a) * radius;
                double y = surface(level, x, z);
                double speed = 0.4D + 0.6D * (1.0D - k);
                out.emit(ParticleTypes.POOF, x, y + 0.4D, z, Math.cos(a) * speed, 0.05D, Math.sin(a) * speed);
                if (out.random() < 0.35F) {
                    out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), SMOKE, 3.0F), x, y + 0.6D, z,
                            Math.cos(a) * speed * 0.5D, 0.08D, Math.sin(a) * speed * 0.5D);
                }
            }
        }
        int done = DoomShape.ERASE_TICKS;
        if (since >= done && since < done + 60) {
            float k = (since - done) / 60.0F;
            int flakes = out.count(14.0F * (1.0F - k) * (float) Math.min(3.0D, erase / 14.0D));
            for (int n = 0; n < flakes; n++) {
                double theta = out.random() * Mth.TWO_PI;
                double y = out.random();
                double ring = Math.sqrt(1.0D - y * y) * erase;
                double x = gx + Math.cos(theta) * ring;
                double z = gz + Math.sin(theta) * ring;
                out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), out.random() < 0.5F ? PALE : VIOLET, 1.4F),
                        x, gy + y * erase, z, (gx - x) * 0.01D, 0.05D + out.random() * 0.1D, (gz - z) * 0.01D);
            }
        }
        float wound = (float) shape.wound(i, since + shape.impact(i));
        if (wound > 0.05F) {
            int motes = out.count(4.0F * wound * (float) Math.min(3.0D, erase / 14.0D));
            for (int n = 0; n < motes; n++) {
                double a = out.random() * Mth.TWO_PI;
                double r = Math.sqrt(out.random()) * erase * 0.85D;
                double x = gx + Math.cos(a) * r;
                double z = gz + Math.sin(a) * r;
                double depth = Math.sqrt(Math.max(0.0D, erase * erase - r * r));
                out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), VIOLET, 1.2F), x, gy - depth + 0.5D, z,
                        0.0D, 0.12D + out.random() * 0.15D, 0.0D);
            }
        }
    }

    /** A Seed hangs a turning sigil over its mark until the star stops following it. */
    private static void seed(PrimordialEntity cast, DoomShape shape, int t, PrimordialFx.Emitter out) {
        if (!shape.seed() || t < 0 || t >= shape.lockTick() || t % 24 != 0) {
            return;
        }
        Entity mark = cast.level().getEntity(cast.mark());
        if (mark == null || !mark.isAlive()) {
            return;
        }
        out.emit(new SigilParticleOptions(MagicalParticles.SIGIL.get(), Sigil.STAR, SigilInk.VIOLET.core(), SigilInk.VIOLET.glow(),
                2.2F, SigilMotion.HOVER), mark.getX(), mark.getY() + mark.getBbHeight() + 0.9D, mark.getZ(), 0.0D, 0.0D, 0.0D);
    }

    private static double[] ground(Level level, double gx, double gz, double spread, PrimordialFx.Emitter out) {
        double a = out.random() * Mth.TWO_PI;
        double r = Math.sqrt(out.random()) * spread;
        double x = gx + Math.cos(a) * r;
        double z = gz + Math.sin(a) * r;
        return new double[] {x, surface(level, x, z), z};
    }

    private static double surface(Level level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }
}

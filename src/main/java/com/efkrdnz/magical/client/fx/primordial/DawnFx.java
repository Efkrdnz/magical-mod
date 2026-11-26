package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.renderer.primordial.DawnRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.DawnShape;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Dawn as matter: sparks climbing to the kindling sun through the omen, a burst where it catches,
 * flame and smoke along the burn front as it runs out, embers lifting and ash drifting off the ground
 * it has passed - thrown thickest round the viewer, where they can be seen. Under the Black Sun there
 * is no burn: ash falls out of a grey sky instead.
 */
final class DawnFx {
    private static final int EMBER = 0xFF7A1E;
    private static final int GOLD = 0xFFD27A;
    private static final int SMOKE = 0x2B2420;
    private static final int GREY = 0x8C8A90;
    /** How far round the viewer the ground's own embers and ash are thrown. */
    private static final double NEAR = 26.0D;

    private DawnFx() {}

    static void tick(PrimordialEntity cast, PrimordialFx.Emitter out) {
        Level level = cast.level();
        DawnShape shape = DawnRenderer.shape(cast);
        float t = cast.age();
        Vec3 origin = cast.position();
        Vec3 sun = origin.add(DawnRenderer.sunOffset(shape, t));
        if (t < 0.0F) {
            kindle(level, shape, t, sun, out);
            return;
        }
        float light = (float) shape.intensity(t);
        if (light <= 0.0F) {
            return;
        }
        if (t < 2.0F) {
            catchFire(sun, shape, out);
        }
        Vec3 viewer = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (shape.black()) {
            ashFall(shape, origin, viewer, light, out);
            return;
        }
        front(level, shape, t, origin, light, out);
        behind(level, shape, t, origin, viewer, light, out);
    }

    /** The omen: sparks lifting off the ground under where the sun will stand and climbing to it. */
    private static void kindle(Level level, DawnShape shape, float t, Vec3 sun, PrimordialFx.Emitter out) {
        float omen = Mth.clamp(1.0F + t / PrimordialEntity.OMEN, 0.0F, 1.0F);
        int sparks = out.count(2.0F + 10.0F * omen * omen);
        double spread = 3.0D + shape.radius() * 0.08D;
        for (int n = 0; n < sparks; n++) {
            double a = out.random() * Mth.TWO_PI;
            double r = Math.sqrt(out.random()) * spread;
            double x = sun.x + Math.cos(a) * r;
            double z = sun.z + Math.sin(a) * r;
            double y = surface(level, x, z);
            double rise = 0.15D + 0.35D * omen;
            out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), out.random() < 0.4F ? GOLD : EMBER, 1.0F + out.random()),
                    x, y + 0.3D, z, (sun.x - x) * 0.004D, rise, (sun.z - z) * 0.004D);
        }
    }

    /** The moment it catches: a shell of flame thrown off the sun and a flash. */
    private static void catchFire(Vec3 sun, DawnShape shape, PrimordialFx.Emitter out) {
        double r = shape.sunRadius();
        int flames = out.count(40.0F);
        for (int n = 0; n < flames; n++) {
            double a = out.random() * Mth.TWO_PI;
            double b = (out.random() - 0.5D) * Math.PI;
            double vx = Math.cos(a) * Math.cos(b);
            double vy = Math.sin(b);
            double vz = Math.sin(a) * Math.cos(b);
            out.emit(ParticleTypes.FLAME, sun.x + vx * r, sun.y + vy * r, sun.z + vz * r, vx * 0.5D, vy * 0.5D, vz * 0.5D);
        }
        out.emit(ParticleTypes.FLASH, sun.x, sun.y, sun.z, 0.0D, 0.0D, 0.0D);
    }

    /** Flame, smoke and the odd spit of lava along the ragged ring the burn has run out to. */
    private static void front(Level level, DawnShape shape, float t, Vec3 origin, float light, PrimordialFx.Emitter out) {
        double radius = shape.front(t);
        if (radius < 1.0D || radius >= shape.radius() - 0.5D) {
            return;
        }
        int flames = out.count((float) Math.min(36.0D, 6.0D + radius * 0.25D) * light);
        for (int n = 0; n < flames; n++) {
            double a = out.random() * Mth.TWO_PI;
            double r = radius + (out.random() - 0.5D) * 2.5D;
            double x = origin.x + Math.cos(a) * r;
            double z = origin.z + Math.sin(a) * r;
            double y = surface(level, x, z);
            out.emit(ParticleTypes.FLAME, x, y + 0.2D, z, Math.cos(a) * 0.03D, 0.05D + out.random() * 0.08D, Math.sin(a) * 0.03D);
            if (out.random() < 0.35F) {
                out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), SMOKE, 2.4F + out.random() * 1.6F),
                        x, y + 1.2D, z, 0.0D, 0.06D + out.random() * 0.05D, 0.0D);
            }
            if (out.random() < 0.05F) {
                out.emit(ParticleTypes.LAVA, x, y + 0.3D, z, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    /** Round the viewer, on ground the burn has passed: embers lifting, ash drifting, a little smoke. */
    private static void behind(Level level, DawnShape shape, float t, Vec3 origin, Vec3 viewer, float light, PrimordialFx.Emitter out) {
        double front = shape.front(t);
        int embers = out.count(10.0F * light);
        for (int n = 0; n < embers; n++) {
            double a = out.random() * Mth.TWO_PI;
            double r = Math.sqrt(out.random()) * NEAR;
            double x = viewer.x + Math.cos(a) * r;
            double z = viewer.z + Math.sin(a) * r;
            double d = Math.hypot(x - origin.x, z - origin.z);
            if (d > front || d > shape.radius()) {
                continue;
            }
            double y = surface(level, x, z);
            if (out.random() < 0.6F) {
                out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), out.random() < 0.3F ? GOLD : EMBER, 0.7F + out.random() * 0.6F),
                        x, y + 0.2D, z, (out.random() - 0.5D) * 0.04D, 0.06D + out.random() * 0.1D, (out.random() - 0.5D) * 0.04D);
            } else {
                out.emit(ParticleTypes.WHITE_ASH, x, y + 0.5D + out.random() * 3.0D, z, 0.0D, 0.0D, 0.0D);
            }
            if (out.random() < 0.08F) {
                out.emit(ParticleTypes.SMOKE, x, y + 0.2D, z, 0.0D, 0.04D, 0.0D);
            }
        }
    }

    /** The Black Sun burns nothing; ash falls out of the grey round the viewer instead. */
    private static void ashFall(DawnShape shape, Vec3 origin, Vec3 viewer, float light, PrimordialFx.Emitter out) {
        if (Math.hypot(viewer.x - origin.x, viewer.z - origin.z) > shape.radius() + NEAR) {
            return;
        }
        int ash = out.count(14.0F * light);
        for (int n = 0; n < ash; n++) {
            double a = out.random() * Mth.TWO_PI;
            double r = Math.sqrt(out.random()) * NEAR;
            double x = viewer.x + Math.cos(a) * r;
            double z = viewer.z + Math.sin(a) * r;
            double y = viewer.y + 4.0D + out.random() * 10.0D;
            if (out.random() < 0.7F) {
                out.emit(ParticleTypes.ASH, x, y, z, 0.0D, 0.0D, 0.0D);
            } else {
                out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), GREY, 1.6F), x, y, z, 0.0D, -0.03D, 0.0D);
            }
        }
    }

    private static double surface(Level level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }
}

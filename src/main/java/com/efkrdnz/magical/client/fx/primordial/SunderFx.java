package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.renderer.primordial.SunderRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.SunderShape;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Sunder as matter: sparks streaming off the seam where it bites and off both ends of the split as it
 * runs, dust thrown up out of the chasm, embers drifting out of its molten walls, a skirt of dust as a
 * piece tears loose, dirt and stones pouring off its edges the whole time it hangs, and the crash -
 * a blast, a ring of dust running out over the ground and rubble thrown.
 */
final class SunderFx {
    private static final int DUST = 0x8C7A66;
    private static final int EMBER = 0xFF8A2A;
    private static final int WHITE = 0xFFF1DA;

    private SunderFx() {}

    static void tick(PrimordialEntity cast, PrimordialFx.Emitter out) {
        Level level = cast.level();
        SunderShape shape = SunderRenderer.shape(cast);
        int t = cast.age();
        if (t < 0) {
            return;
        }
        Vec3 origin = cast.position();
        if (t >= SunderShape.SEAM_TICKS - 1 && t < SunderShape.SEAM_TICKS + SunderShape.OPEN_TICKS + 2) {
            split(level, shape, t, origin, out);
        }
        if (t >= SunderShape.SEAM_TICKS && t < shape.length() + 200) {
            embers(shape, origin, out);
        }
        for (int p = 0; p < shape.pieces(); p++) {
            piece(level, shape, p, t, origin, out);
        }
    }

    /** The bite and the running ends of the split: sparks thrown, ground spat up. */
    private static void split(Level level, SunderShape shape, int t, Vec3 origin, PrimordialFx.Emitter out) {
        double reach = shape.opened(t) * shape.half();
        int ends = shape.layout() == SunderShape.Layout.CROSS ? 4 : 2;
        for (int e = 0; e < ends; e++) {
            double[] at = end(shape, e, reach);
            double x = origin.x + at[0];
            double z = origin.z + at[1];
            double y = surface(level, x, z);
            int sparks = out.count(t == SunderShape.SEAM_TICKS ? 30.0F : 8.0F);
            for (int n = 0; n < sparks; n++) {
                double a = out.random() * Mth.TWO_PI;
                double speed = 0.3D + 0.5D * out.random();
                out.emit(n % 3 == 0 ? ParticleTypes.FLAME : ParticleTypes.ELECTRIC_SPARK, x, y + 0.3D, z,
                        Math.cos(a) * speed * 0.6D, 0.3D + 0.6D * out.random(), Math.sin(a) * speed * 0.6D);
            }
            int crumbs = out.count(6.0F);
            for (int n = 0; n < crumbs; n++) {
                out.emit(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), x, y + 0.2D, z,
                        (out.random() - 0.5D) * 0.6D, 0.4D + 0.5D * out.random(), (out.random() - 0.5D) * 0.6D);
            }
            if (out.random() < 0.6F) {
                out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), DUST, 3.0F), x, y + 1.0D, z, 0.0D, 0.12D, 0.0D);
            }
        }
        if (t == SunderShape.SEAM_TICKS) {
            out.emit(ParticleTypes.FLASH, origin.x, origin.y + 1.0D, origin.z, 0.0D, 0.0D, 0.0D);
        }
    }

    /** Where an end of the split is, {@code reach} blocks out from the middle; {@code e} picks the end. */
    private static double[] end(SunderShape shape, int e, double reach) {
        if (shape.layout() == SunderShape.Layout.RING) {
            double angle = Math.PI + (e == 0 ? 1 : -1) * Math.PI * Math.min(1.0D, reach / shape.half());
            double s = Math.sin(angle) * SunderShape.RING_RADIUS;
            double a = Math.cos(angle) * SunderShape.RING_RADIUS;
            return new double[] {shape.x(s, a), shape.z(s, a)};
        }
        double sign = e % 2 == 0 ? 1.0D : -1.0D;
        return e < 2 ? new double[] {shape.x(sign * reach, 0.0D), shape.z(sign * reach, 0.0D)}
                : new double[] {shape.x(0.0D, sign * reach), shape.z(0.0D, sign * reach)};
    }

    /** Embers lifting out of the chasm while its walls are still hot. */
    private static void embers(SunderShape shape, Vec3 origin, PrimordialFx.Emitter out) {
        int count = out.count(3.0F);
        for (int n = 0; n < count; n++) {
            double across = (out.random() * 2.0D - 1.0D) * SunderShape.WIDTH;
            double s;
            double a;
            if (shape.layout() == SunderShape.Layout.RING) {
                double angle = out.random() * Mth.TWO_PI;
                s = Math.sin(angle) * (SunderShape.RING_RADIUS + across);
                a = Math.cos(angle) * (SunderShape.RING_RADIUS + across);
            } else {
                double along = (out.random() * 2.0D - 1.0D) * shape.half();
                boolean second = shape.layout() == SunderShape.Layout.CROSS && out.random() < 0.5F;
                s = second ? across : along;
                a = second ? along : across;
            }
            double x = origin.x + shape.x(s, a);
            double z = origin.z + shape.z(s, a);
            double y = origin.y - out.random() * 12.0D;
            out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), out.random() < 0.3F ? WHITE : EMBER, 0.8F),
                    x, y, z, 0.0D, 0.08D + 0.1D * out.random(), 0.0D);
        }
    }

    /** A piece tearing loose, pouring dirt off its rim as it hangs, and crashing down. */
    private static void piece(Level level, SunderShape shape, int p, int t, Vec3 origin, PrimordialFx.Emitter out) {
        int lifted = t - shape.liftAt(p);
        int landed = t - shape.landAt(p);
        if (lifted >= 0 && lifted < 8) {
            rim(shape, p, t, origin, out, 26.0F, true);
        }
        if (shape.airborne(p, t)) {
            rim(shape, p, t, origin, out, shape.severance() ? 4.0F : 10.0F, false);
        }
        if (landed == 0 && !shape.severance()) {
            crash(level, shape, p, origin, out);
        }
    }

    /** Dirt and stones off a piece's edges: a burst as it tears loose, a steady pour while it hangs. */
    private static void rim(SunderShape shape, int p, int t, Vec3 origin, PrimordialFx.Emitter out, float rate, boolean burst) {
        int count = out.count(rate);
        for (int n = 0; n < count; n++) {
            double[] at = shape.rim(p, out.random());
            double x = origin.x + shape.x(at[0], at[1]);
            double z = origin.z + shape.z(at[0], at[1]);
            if (burst) {
                out.emit(ParticleTypes.POOF, x, origin.y + 0.5D, z, (out.random() - 0.5D) * 0.3D, 0.15D, (out.random() - 0.5D) * 0.3D);
                out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), DUST, 3.4F), x, origin.y + 1.0D, z, 0.0D, 0.05D, 0.0D);
                continue;
            }
            double lift = shape.rise(p, at[0], at[1], t);
            double y = origin.y - SunderShape.THICK + lift + out.random() * (SunderShape.THICK + 1.0D);
            float roll = out.random();
            if (roll < 0.55F) {
                out.emit(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.DIRT.defaultBlockState()), x, y, z, 0.0D, 0.0D, 0.0D);
            } else if (roll < 0.82F) {
                out.emit(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), x, y, z, 0.0D, -0.2D, 0.0D);
            } else {
                out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), DUST, 2.6F), x, y, z, 0.0D, -0.08D, 0.0D);
            }
        }
    }

    /** The crash: a blast at the middle, a ring of dust thrown out over the ground, rubble flung. */
    private static void crash(Level level, SunderShape shape, int p, Vec3 origin, PrimordialFx.Emitter out) {
        double cx = origin.x + shape.x(shape.centreS(p), shape.centreA(p));
        double cz = origin.z + shape.z(shape.centreS(p), shape.centreA(p));
        out.emit(ParticleTypes.EXPLOSION_EMITTER, cx, origin.y + 1.0D, cz, 0.0D, 0.0D, 0.0D);
        int puffs = out.count(90.0F);
        for (int n = 0; n < puffs; n++) {
            double[] at = shape.rim(p, out.random());
            double x = origin.x + shape.x(at[0], at[1]);
            double z = origin.z + shape.z(at[0], at[1]);
            double y = surface(level, x, z);
            double ox = x - cx;
            double oz = z - cz;
            double len = Math.max(0.01D, Math.hypot(ox, oz));
            double speed = 0.5D + 0.8D * out.random();
            out.emit(ParticleTypes.POOF, x, y + 0.4D, z, ox / len * speed, 0.05D, oz / len * speed);
            if (out.random() < 0.4F) {
                out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), DUST, 4.0F), x, y + 1.0D, z,
                        ox / len * speed * 0.4D, 0.1D, oz / len * speed * 0.4D);
            }
            if (out.random() < 0.3F) {
                out.emit(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), x, y + 0.5D, z,
                        ox / len * speed, 0.6D + 0.6D * out.random(), oz / len * speed);
            }
        }
    }

    private static double surface(Level level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }
}

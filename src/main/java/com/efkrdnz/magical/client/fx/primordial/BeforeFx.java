package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.client.renderer.primordial.BeforeRenderer;
import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.shape.BeforeShape;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalBlocks;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Before's matter, thrown on each client from synced state alone.
 *
 * <ul>
 *   <li>The front: every block it turns flashes white - sparks of light along the ring where it is
 *       crossing the ground.</li>
 *   <li>The clay: ash-grey motes rising slowly off it near the watcher, for as long as the law holds.</li>
 *   <li>Unmade's return: the clay falling away in a sand-like rain of grey grains along the front
 *       running back.</li>
 * </ul>
 */
final class BeforeFx {
    private static final int ASH = 0xE0DFDB;
    /** How far round the watcher the motes rise: farther, they would never be seen. */
    private static final double MOTE_REACH = 28.0D;
    /** How far above or below the cast's height a surface may be and still be sparked. */
    private static final double SURFACE_REACH = 40.0D;

    private BeforeFx() {}

    static void tick(PrimordialEntity cast, PrimordialFx.Emitter out) {
        BeforeShape shape = cast.before();
        float t = cast.age();
        Level level = cast.level();
        Vec3 c = cast.position();
        float front = BeforeRenderer.frontStrength(shape, t);
        if (front > 0.05F) {
            double r = BeforeRenderer.frontRadius(shape, t);
            boolean crumbling = t >= shape.length() && shape.unmade();
            ring(level, c, r, front, crumbling, out);
        }
        if (shape.changes() && shape.holds(t)) {
            motes(level, c, shape, shape.front(t), out);
        }
    }

    private static void ring(Level level, Vec3 c, double r, float strength, boolean crumbling, PrimordialFx.Emitter out) {
        BlockState clay = MagicalBlocks.FIRST_CLAY.get().defaultBlockState();
        int n = out.count((float) Math.min(60.0D, r * 0.35D) * strength);
        for (int i = 0; i < n; i++) {
            double a = out.random() * Mth.TWO_PI;
            double x = c.x + Math.cos(a) * r;
            double z = c.z + Math.sin(a) * r;
            double y = level.getHeight(Heightmap.Types.WORLD_SURFACE, Mth.floor(x), Mth.floor(z));
            if (Math.abs(y - c.y) > SURFACE_REACH) {
                continue;
            }
            if (crumbling) {
                out.emit(new BlockParticleOption(ParticleTypes.FALLING_DUST, clay), x, y + 1.5D + out.random() * 3.0D, z, 0.0D, 0.0D, 0.0D);
                if (out.random() < 0.3F) {
                    out.emit(new BlockParticleOption(ParticleTypes.BLOCK, clay), x, y + 0.2D, z, 0.0D, 0.05D, 0.0D);
                }
            } else {
                out.emit(ParticleTypes.END_ROD, x, y + 0.15D, z, 0.0D, 0.02D + out.random() * 0.04D, 0.0D);
            }
        }
    }

    /** Motes rising off the clay round the watcher, wherever the front has already turned it. */
    private static void motes(Level level, Vec3 c, BeforeShape shape, double turned, PrimordialFx.Emitter out) {
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        int n = out.count(5.0F);
        for (int i = 0; i < n; i++) {
            double a = out.random() * Mth.TWO_PI;
            double d = Math.sqrt(out.random()) * MOTE_REACH;
            double x = eye.x + Math.cos(a) * d;
            double z = eye.z + Math.sin(a) * d;
            double flat = Math.hypot(x - c.x, z - c.z);
            if (flat > turned || flat > shape.radius()) {
                continue;
            }
            double y = level.getHeight(Heightmap.Types.WORLD_SURFACE, Mth.floor(x), Mth.floor(z));
            if (Math.abs(y - c.y) > SURFACE_REACH) {
                continue;
            }
            out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), ASH, 0.2F + out.random() * 0.25F),
                    x, y + 0.1D + out.random() * 0.6D, z, 0.0D, 0.008D + out.random() * 0.015D, 0.0D);
        }
    }
}

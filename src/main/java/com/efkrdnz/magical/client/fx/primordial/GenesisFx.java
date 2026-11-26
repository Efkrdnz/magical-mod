package com.efkrdnz.magical.client.fx.primordial;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.primordial.shape.GenesisGrove;
import com.efkrdnz.magical.magic.primordial.shape.GenesisIslands;
import com.efkrdnz.magical.magic.primordial.shape.GenesisNeedles;
import com.efkrdnz.magical.magic.primordial.shape.GenesisShape;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Genesis as matter: green motes breathing out of the omen's cracks; a curtain of dust round the foot of
 * the rising mountain in the colour of the ground it rose from, scree of the real rock tumbling off its
 * slopes, gold motes round the climbing peak and green ones where the contour passes; soil pouring
 * from the rising islands; wood chips at the tops of the growing trunks and spores under the crowns.
 */
final class GenesisFx {
    private static final int MOSS = 0x8CF07A;
    private static final int GOLD = 0xFFE08A;
    private static final int DUST = 0x8C7A66;
    private static final int SOIL = 0x6B5034;

    private GenesisFx() {}

    static void tick(PrimordialEntity cast, PrimordialFx.Emitter out) {
        int t = cast.age();
        if (t < -PrimordialRules.OMEN) {
            return;
        }
        Level level = cast.level();
        Vec3 origin = cast.position();
        if (t < 30) {
            omen(level, cast, t, origin, out);
        }
        if (cast.movingGround() instanceof GenesisIslands islands) {
            islands(islands, t, origin, out);
        } else if ("wildwood".equals(cast.perk())) {
            grove(level, cast.grove(), t, origin, out);
        } else if ("spire".equals(cast.perk())) {
            if (t >= 0) {
                field(level, cast, cast.genesis(), t, origin, out);
            }
        } else if (t >= 0) {
            mountain(level, cast.genesis(), t, origin, out);
        }
    }

    /** Green motes rising out of the cracks as they run out. */
    private static void omen(Level level, PrimordialEntity cast, int t, Vec3 origin, PrimordialFx.Emitter out) {
        double reach = cast.radius() * Mth.clamp((t + PrimordialRules.OMEN) / (PrimordialRules.OMEN * 0.85D), 0.0D, 1.0D);
        int count = out.count(6.0F);
        for (int n = 0; n < count; n++) {
            double a = out.random() * Mth.TWO_PI;
            double r = Math.sqrt(out.random()) * reach;
            double x = origin.x + Math.cos(a) * r;
            double z = origin.z + Math.sin(a) * r;
            double y = surface(level, x, z);
            out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), MOSS, 0.7F), x, y + 0.1D, z, 0.0D, 0.04D + 0.05D * out.random(), 0.0D);
            if (out.random() < 0.25F) {
                out.emit(new BlockParticleOption(ParticleTypes.BLOCK, ground(level, x, y, z)), x, y + 0.1D, z,
                        (out.random() - 0.5D) * 0.2D, 0.25D, (out.random() - 0.5D) * 0.2D);
            }
        }
    }

    private static void mountain(Level level, GenesisShape shape, int t, Vec3 origin, PrimordialFx.Emitter out) {
        if (t < shape.rise() + 10) {
            float pace = 1.0F - 0.6F * (float) shape.grown(t);
            curtain(level, shape, origin, out, 22.0F * pace);
            scree(level, shape, origin, out, 16.0F * pace);
            peak(shape, t, origin, out);
        }
        double contour = shape.contour(t);
        if (!Double.isNaN(contour)) {
            regrowth(level, shape, contour, origin, out);
        }
    }

    /**
     * The Spire's field: the sweep running out as a ring of dust, leaves and splinters of what it takes; a
     * haze hanging over the field while the needles break it; the great spire's own curtain and scree as
     * it climbs, and a burst of light at its tip when it arrives. Each needle's eruption is the server's.
     */
    private static void field(Level level, PrimordialEntity cast, GenesisShape spire, int t, Vec3 origin, PrimordialFx.Emitter out) {
        double extent = GenesisNeedles.extentFor(spire.radius(), cast.radius());
        if (t <= GenesisNeedles.FLATTEN_TICKS + 2) {
            double front = extent * Math.min(1.0D, t / (double) GenesisNeedles.FLATTEN_TICKS);
            int count = out.count(40.0F);
            for (int n = 0; n < count; n++) {
                double a = out.random() * Mth.TWO_PI;
                double r = front * (0.92D + 0.1D * out.random());
                double x = origin.x + Math.cos(a) * r;
                double z = origin.z + Math.sin(a) * r;
                double y = surface(level, x, z);
                double push = 0.12D + 0.15D * out.random();
                out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), colour(level, x, y, z), 3.0F + 2.0F * out.random()),
                        x, y + 0.4D + out.random() * 2.0D, z, Math.cos(a) * push, 0.03D, Math.sin(a) * push);
                if (out.random() < 0.3F) {
                    BlockState debris = out.random() < 0.5F ? Blocks.OAK_LEAVES.defaultBlockState() : Blocks.OAK_LOG.defaultBlockState();
                    out.emit(new BlockParticleOption(ParticleTypes.BLOCK, debris), x, y + 1.0D + out.random() * 4.0D, z,
                            Math.cos(a) * push * 2.0D, 0.15D, Math.sin(a) * push * 2.0D);
                }
            }
        }
        int fieldEnd = GenesisNeedles.FIELD_FROM + GenesisNeedles.FIELD_SPREAD + 30;
        if (t < fieldEnd) {
            int count = out.count(8.0F);
            for (int n = 0; n < count; n++) {
                double a = out.random() * Mth.TWO_PI;
                double r = Math.sqrt(out.random()) * extent;
                double x = origin.x + Math.cos(a) * r;
                double z = origin.z + Math.sin(a) * r;
                double y = surface(level, x, z);
                out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), DUST, 5.0F + 3.0F * out.random()),
                        x, y + 1.0D + out.random() * 6.0D, z, 0.0D, 0.01D, 0.0D);
            }
        }
        int climb = t - GenesisNeedles.STAB_AT;
        if (climb >= 0 && climb < spire.rise() + 10) {
            float pace = 1.0F - 0.6F * (float) spire.grown(climb);
            curtain(level, spire, origin, out, 10.0F * pace);
            scree(level, spire, origin, out, 10.0F * pace);
        }
        if (climb == spire.rise()) {
            double y = origin.y + spire.peak();
            int burst = out.count(80.0F);
            for (int n = 0; n < burst; n++) {
                double a = out.random() * Mth.TWO_PI;
                double up = out.random() * 2.0D - 1.0D;
                out.emit(ParticleTypes.END_ROD, origin.x, y, origin.z, Math.cos(a) * 0.7D, up * 0.7D, Math.sin(a) * 0.7D);
            }
        }
    }

    /** The dust curtain round the foot, in the colour of the ground there, rolling outward. */
    private static void curtain(Level level, GenesisShape shape, Vec3 origin, PrimordialFx.Emitter out, float rate) {
        int count = out.count(rate);
        for (int n = 0; n < count; n++) {
            double a = out.random() * Mth.TWO_PI;
            double r = shape.foot(a) * (0.9D + 0.2D * out.random());
            double x = origin.x + Math.cos(a) * r;
            double z = origin.z + Math.sin(a) * r;
            double y = surface(level, x, z);
            int colour = colour(level, x, y, z);
            double push = 0.03D + 0.06D * out.random();
            out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), colour, 4.0F + 2.0F * out.random()),
                    x, y + 0.5D + out.random() * 4.0D, z, Math.cos(a) * push, 0.02D + 0.04D * out.random(), Math.sin(a) * push);
            if (out.random() < 0.3F) {
                out.emit(ParticleTypes.DUST_PLUME, x, y + 0.3D, z, Math.cos(a) * 0.1D, 0.05D, Math.sin(a) * 0.1D);
            }
        }
    }

    /** Crumbs of the rock as it is now, shaken off the slopes and tumbling outward. */
    private static void scree(Level level, GenesisShape shape, Vec3 origin, PrimordialFx.Emitter out, float rate) {
        int count = out.count(rate);
        for (int n = 0; n < count; n++) {
            double a = out.random() * Mth.TWO_PI;
            double r = shape.foot(a) * (0.12D + 0.78D * out.random());
            double x = origin.x + Math.cos(a) * r;
            double z = origin.z + Math.sin(a) * r;
            double y = surface(level, x, z);
            double fling = 0.08D + 0.12D * out.random();
            out.emit(new BlockParticleOption(ParticleTypes.BLOCK, ground(level, x, y, z)), x, y + 0.2D, z,
                    Math.cos(a) * fling, 0.1D + 0.15D * out.random(), Math.sin(a) * fling);
        }
    }

    /** Gold motes round the climbing peak, drifting up into the aurora. */
    private static void peak(GenesisShape shape, int t, Vec3 origin, PrimordialFx.Emitter out) {
        double y = origin.y + shape.peak() * shape.grown(t) + 2.0D;
        int count = out.count(4.0F);
        for (int n = 0; n < count; n++) {
            double a = out.random() * Mth.TWO_PI;
            double r = 2.0D + out.random() * (shape.radius() * 0.18D);
            out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), n % 2 == 0 ? GOLD : MOSS, 1.0F),
                    origin.x + Math.cos(a) * r, y + out.random() * 6.0D, origin.z + Math.sin(a) * r, 0.0D, 0.06D + 0.05D * out.random(), 0.0D);
        }
    }

    /** Green life breaking out along the contour as it runs down. */
    private static void regrowth(Level level, GenesisShape shape, double contour, Vec3 origin, PrimordialFx.Emitter out) {
        int tries = out.count(60.0F);
        double extent = shape.extent();
        for (int n = 0; n < tries; n++) {
            double dx = (out.random() * 2.0D - 1.0D) * extent;
            double dz = (out.random() * 2.0D - 1.0D) * extent;
            if (Math.abs(shape.shape(dx, dz) - contour) > 0.025D) {
                continue;
            }
            double x = origin.x + dx;
            double z = origin.z + dz;
            double y = surface(level, x, z);
            out.emit(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3D, z, 0.0D, 0.05D, 0.0D);
            if (out.random() < 0.5F) {
                out.emit(new TintedParticleOptions(MagicalParticles.MOTE.get(), GOLD, 0.8F), x, y + 0.5D, z, 0.0D, 0.08D, 0.0D);
            }
        }
    }

    /** Soil pouring off the islands as they rise and hang; a burst of dust where each tears loose. */
    private static void islands(GenesisIslands islands, int t, Vec3 origin, PrimordialFx.Emitter out) {
        for (int p = 0; p < islands.pieces(); p++) {
            int since = t - islands.liftAt(p);
            double cx = origin.x + islands.centreX(p);
            double cz = origin.z + islands.centreZ(p);
            if (since >= 0 && since < 6) {
                int burst = out.count(24.0F);
                for (int n = 0; n < burst; n++) {
                    double a = out.random() * Mth.TWO_PI;
                    double e = islands.edge(p, a);
                    out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), DUST, 3.5F), cx + Math.cos(a) * e, origin.y + 0.5D,
                            cz + Math.sin(a) * e, Math.cos(a) * 0.08D, 0.05D, Math.sin(a) * 0.08D);
                }
            }
            if (!islands.airborne(p, t)) {
                continue;
            }
            double lift = islands.dy(p, t);
            int pour = out.count(9.0F);
            for (int n = 0; n < pour; n++) {
                double a = out.random() * Mth.TWO_PI;
                double r = islands.edge(p, a) * Math.sqrt(out.random());
                double x = cx + Math.cos(a) * r;
                double z = cz + Math.sin(a) * r;
                double y = origin.y + lift - islands.underside(p, x - origin.x, z - origin.z) + out.random();
                if (out.random() < 0.6F) {
                    out.emit(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.DIRT.defaultBlockState()), x, y, z, 0.0D, 0.0D, 0.0D);
                } else {
                    out.emit(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), x, y, z, 0.0D, -0.1D, 0.0D);
                }
            }
            if (out.random() < 0.3F) {
                out.emit(new TintedParticleOptions(MagicalParticles.WISP.get(), SOIL, 2.5F), cx, origin.y + lift - 4.0D, cz, 0.0D, -0.05D, 0.0D);
            }
        }
    }

    /** Wood chips at the growing tops of the trunks, spores and leaves drifting under the opening crowns. */
    private static void grove(Level level, GenesisGrove grove, int t, Vec3 origin, PrimordialFx.Emitter out) {
        if (t < 0 || t > grove.length() + 100 || grove.trees() == 0) {
            return;
        }
        boolean growing = t < grove.length() * GenesisGrove.TRUNK_SHARE;
        double open = grove.opened(t);
        int picks = out.count(10.0F);
        for (int n = 0; n < picks; n++) {
            int i = Math.min(grove.trees() - 1, (int) (out.random() * grove.trees()));
            double x = origin.x + grove.treeX(i) + 0.5D;
            double z = origin.z + grove.treeZ(i) + 0.5D;
            if (growing) {
                double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
                out.emit(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_WOOD.defaultBlockState()), x, y + 0.2D, z,
                        (out.random() - 0.5D) * 0.4D, 0.2D, (out.random() - 0.5D) * 0.4D);
            }
            if (open > 0.0D) {
                double a = out.random() * Mth.TWO_PI;
                double r = grove.crownRadius(i) * open * Math.sqrt(out.random());
                double y = surface(level, x, z) + grove.treeHeight(i) - 2.0D - out.random() * 4.0D;
                out.emit(out.random() < 0.5F ? ParticleTypes.FALLING_SPORE_BLOSSOM : ParticleTypes.SPORE_BLOSSOM_AIR,
                        x + Math.cos(a) * r, y, z + Math.sin(a) * r, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static double surface(Level level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    private static BlockState ground(Level level, double x, double y, double z) {
        BlockState state = level.getBlockState(BlockPos.containing(x, y - 1.0D, z));
        return state.isAir() ? Blocks.STONE.defaultBlockState() : state;
    }

    /** The colour the ground shows on a map, a little darkened, so the dust is the ground's own. */
    private static int colour(Level level, double x, double y, double z) {
        BlockPos pos = BlockPos.containing(x, y - 1.0D, z);
        int c = level.getBlockState(pos).getMapColor(level, pos).col;
        if (c == 0) {
            return DUST;
        }
        int r = (int) (((c >> 16) & 0xFF) * 0.8F);
        int g = (int) (((c >> 8) & 0xFF) * 0.8F);
        int b = (int) ((c & 0xFF) * 0.8F);
        return r << 16 | g << 8 | b;
    }
}

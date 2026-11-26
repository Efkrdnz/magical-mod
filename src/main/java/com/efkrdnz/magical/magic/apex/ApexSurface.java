package com.efkrdnz.magical.magic.apex;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The level side of {@link ApexHeat} and {@link ApexFrost}: what a block is, and one surface column
 * walked from the top down. A column is read from {@code WORLD_SURFACE} down at most
 * {@link #COLUMN_DEPTH} blocks and changed at most {@link #COLUMN_EDITS} times, passing through what
 * stands on the ground (a canopy, a trunk, a plant, snow) and stopping at the ground itself: nothing
 * here digs. A column in an unloaded chunk is skipped and never loaded.
 */
public final class ApexSurface {
    public static final int COLUMN_DEPTH = 12;
    public static final int COLUMN_EDITS = 4;

    private ApexSurface() {}

    public static ApexGround classify(BlockState s) {
        if (s.isAir()) {
            return ApexGround.OTHER;
        }
        if (s.is(Blocks.WATER)) {
            return ApexGround.WATER;
        }
        if (s.is(Blocks.LAVA)) {
            return ApexGround.LAVA;
        }
        if (!s.getFluidState().isEmpty()) {
            return ApexGround.OTHER;
        }
        if (s.is(Blocks.SAND) || s.is(Blocks.RED_SAND)) {
            return ApexGround.SAND;
        }
        if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.MYCELIUM) || s.is(Blocks.DIRT_PATH)) {
            return ApexGround.GRASS;
        }
        if (s.is(Blocks.DIRT) || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.FARMLAND)) {
            return ApexGround.DIRT;
        }
        if (s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.COBBLESTONE)) {
            return ApexGround.STONE;
        }
        if (s.is(Blocks.CLAY)) {
            return ApexGround.CLAY;
        }
        if (s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)) {
            return ApexGround.SNOW;
        }
        if (s.is(Blocks.PACKED_ICE) || s.is(Blocks.BLUE_ICE)) {
            return ApexGround.PACKED_ICE;
        }
        if (s.is(BlockTags.ICE)) {
            return ApexGround.ICE;
        }
        if (s.is(BlockTags.LEAVES)) {
            return ApexGround.LEAVES;
        }
        if (s.is(BlockTags.LOGS)) {
            return AxeItem.getAxeStrippingState(s) != null ? ApexGround.LOG : ApexGround.STRIPPED_LOG;
        }
        if (s.getBlock() instanceof BushBlock || s.is(BlockTags.FLOWERS) || s.is(BlockTags.CROPS)
                || s.canBeReplaced() && !s.blocksMotion()) {
            return ApexGround.PLANT;
        }
        return ApexGround.OTHER;
    }

    /** Ground a column stops at once it has been read. */
    private static boolean stops(ApexGround ground) {
        return switch (ground) {
            case LEAVES, LOG, STRIPPED_LOG, PLANT, SNOW -> false;
            default -> true;
        };
    }

    /** The top of a column, or {@link Integer#MIN_VALUE} when its chunk is not loaded. */
    private static int top(ServerLevel level, int x, int z) {
        if (!level.hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
            return Integer.MIN_VALUE;
        }
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
    }

    /**
     * Burns one column at a heat (before the noise); returns the edits made.
     *
     * @param certainty a floor on scorching grass and burning plants, see {@link ApexHeat#burn}
     * @param flame told of every cell burnt away (leaves, logs), for the flames and smoke
     */
    public static int burnColumn(ApexTerrain terrain, ServerLevel level, int x, int z, double heat, long seed,
            double certainty, Consumer<BlockPos> flame) {
        int y = top(level, x, z);
        if (y == Integer.MIN_VALUE) {
            return 0;
        }
        double patchy = ApexNoise.patchy(heat, x, z, seed);
        int edits = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, y, z);
        for (int step = 0; step < COLUMN_DEPTH && edits < COLUMN_EDITS && y - step >= level.getMinY(); step++) {
            at.setY(y - step);
            BlockState state = level.getBlockState(at);
            if (state.isAir()) {
                continue;
            }
            ApexGround ground = classify(state);
            double roll = ApexNoise.roll(x, at.getY(), z, seed);
            BlockPos pos = at.immutable();
            boolean did = switch (ApexHeat.burn(ground, patchy, roll, certainty)) {
                case NONE -> false;
                case GLASS -> terrain.transmute(pos, Blocks.GLASS.defaultBlockState());
                case DIRT -> terrain.transmute(pos, Blocks.DIRT.defaultBlockState());
                case COARSE_DIRT -> terrain.transmute(pos, Blocks.COARSE_DIRT.defaultBlockState());
                case MAGMA -> terrain.transmute(pos, Blocks.MAGMA_BLOCK.defaultBlockState());
                case TERRACOTTA -> terrain.transmute(pos, Blocks.TERRACOTTA.defaultBlockState());
                case AIR -> terrain.carve(pos);
                case MELT -> terrain.melt(pos);
                case EVAPORATE -> terrain.evaporate(pos);
                case STRIPPED -> {
                    BlockState stripped = AxeItem.getAxeStrippingState(state);
                    yield stripped != null && terrain.transmute(pos, stripped);
                }
                case BURN_AWAY -> {
                    boolean gone = terrain.carve(pos);
                    if (gone) {
                        flame.accept(pos);
                    }
                    yield gone;
                }
            };
            if (did) {
                edits++;
            }
            if (stops(ground)) {
                break;
            }
        }
        return edits;
    }

    /**
     * Strips one column toward a core, Event Horizon's way: every leaf, plant and snow layer within
     * {@code radius} of the core is taken with {@link EventHorizon#foliageChance}, trunks are left
     * standing, and the ground the column stops at loses {@link EventHorizon#stripDepth} layers where
     * the blob noise lies under {@link EventHorizon#stripChance}, so the ground goes in connected
     * patches rather than single pits, and {@link EventHorizon#gougeDepth} where a gouge runs toward a
     * core that bit. Both are measured {@link EventHorizon#across} the strip, from the crater's rim (or
     * the core) out to R. Distances are from the core to each cell, so a core hanging over the ground
     * strips only the footprint {@code sqrt(R^2 - h^2)} wide. Water and lava stop a column and are
     * never taken. Returns the edits made.
     *
     * @param bit whether the core took a crater, which starts the strip at its rim and lets gouges run
     * @param eaten told of every cell taken, with what stood there, so it can fly into the core
     */
    public static int stripColumn(ApexTerrain terrain, ServerLevel level, int x, int z, Vec3 core, double radius, boolean bit,
            long seed, BiConsumer<BlockPos, BlockState> eaten) {
        int y = top(level, x, z);
        if (y == Integer.MIN_VALUE) {
            return 0;
        }
        int edits = 0;
        int dx = x - Mth.floor(core.x);
        int dz = z - Mth.floor(core.z);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, y, z);
        for (int step = 0; step < COLUMN_DEPTH && edits < EventHorizon.STRIP_EDITS && y - step >= level.getMinY(); step++) {
            at.setY(y - step);
            BlockState state = level.getBlockState(at);
            if (state.isAir()) {
                continue;
            }
            double ratio = core.distanceTo(Vec3.atCenterOf(at)) / radius;
            if (ratio >= 1.0D) {
                break;
            }
            ApexGround ground = classify(state);
            double roll = ApexNoise.roll(x, at.getY(), z, seed);
            switch (ground) {
                case WATER, LAVA, LOG, STRIPPED_LOG -> {
                    return edits;
                }
                case LEAVES, PLANT, SNOW -> {
                    if (ground == ApexGround.SNOW && !state.is(Blocks.SNOW)) {
                        break;
                    }
                    if (roll < EventHorizon.foliageChance(ratio) && take(terrain, at, state, eaten)) {
                        edits++;
                    }
                    continue;
                }
                default -> {
                }
            }
            if (!state.getFluidState().isEmpty()) {
                return edits;
            }
            double across = EventHorizon.across(ratio, EventHorizon.stripFrom(bit, radius));
            // both noises are read off the core, so a cast's ground falls the same way wherever it is cast
            boolean gouge = bit && EventHorizon.gouges(across)
                    && ApexNoise.streak(dx, dz, seed, EventHorizon.GOUGE_CELLS, EventHorizon.GOUGE_LENGTH) > EventHorizon.GOUGE_EDGE;
            if (!gouge && ApexNoise.blob(dx, dz, seed) >= EventHorizon.stripChance(across)) {
                return edits;
            }
            int depth = gouge ? EventHorizon.gougeDepth(across) : EventHorizon.stripDepth(across);
            for (int layer = 0; layer < depth && edits < EventHorizon.STRIP_EDITS; layer++) {
                at.setY(y - step - layer);
                BlockState below = level.getBlockState(at);
                if (below.isAir() || !below.getFluidState().isEmpty() || !take(terrain, at, below, eaten)) {
                    break;
                }
                edits++;
            }
            return edits;
        }
        return edits;
    }

    private static boolean take(ApexTerrain terrain, BlockPos.MutableBlockPos at, BlockState state, BiConsumer<BlockPos, BlockState> eaten) {
        BlockPos pos = at.immutable();
        if (!terrain.carve(pos)) {
            return false;
        }
        eaten.accept(pos, state);
        return true;
    }

    /**
     * Chills one column at a cold (before the noise); returns the edits made.
     *
     * @param placed told of every cell this column froze or snowed over, so a later thaw can find it
     */
    public static int chillColumn(ApexTerrain terrain, ServerLevel level, int x, int z, double cold, long seed,
            Consumer<BlockPos> placed) {
        int y = top(level, x, z);
        if (y == Integer.MIN_VALUE) {
            return 0;
        }
        double patchy = ApexNoise.patchy(cold, x, z, seed);
        int edits = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, y, z);
        for (int step = 0; step < COLUMN_DEPTH && edits < COLUMN_EDITS && y - step >= level.getMinY(); step++) {
            at.setY(y - step);
            BlockState state = level.getBlockState(at);
            if (state.isAir()) {
                continue;
            }
            ApexGround ground = classify(state);
            double roll = ApexNoise.roll(x, at.getY(), z, seed);
            BlockPos pos = at.immutable();
            ApexFrost.Outcome outcome = ApexFrost.chill(ground, patchy, roll);
            if (outcome == ApexFrost.Outcome.AIR) {
                if (terrain.carve(pos)) {
                    edits++;
                }
                continue;
            }
            if (outcome == ApexFrost.Outcome.ICE && terrain.freeze(pos, Blocks.ICE.defaultBlockState())) {
                edits++;
                placed.accept(pos);
            } else if (outcome == ApexFrost.Outcome.OBSIDIAN && terrain.freeze(pos, Blocks.OBSIDIAN.defaultBlockState())) {
                edits++;
            } else if (outcome == ApexFrost.Outcome.SNOW_ON_TOP) {
                BlockPos above = pos.above();
                BlockState snow = Blocks.SNOW.defaultBlockState();
                if (level.getBlockState(above).isAir() && snow.canSurvive(level, above) && terrain.place(above, snow)) {
                    edits++;
                    placed.accept(above);
                }
            }
            // snow settles on a canopy and goes no further down
            if (stops(ground) || ground == ApexGround.LEAVES) {
                break;
            }
        }
        return edits;
    }

    /** What a block counts as for Ten Thousand Years; see {@link ApexDecay}. */
    public static ApexDecay.Kind decayKind(BlockState s) {
        if (s.isAir()) {
            return ApexDecay.Kind.OTHER;
        }
        if (!s.getFluidState().isEmpty()) {
            return ApexDecay.Kind.FLUID;
        }
        if (s.is(Blocks.SAND) || s.is(Blocks.RED_SAND)) {
            return ApexDecay.Kind.SAND;
        }
        if (s.is(Blocks.GRAVEL)) {
            return ApexDecay.Kind.GRAVEL;
        }
        if (s.is(Blocks.COBBLESTONE) || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.COBBLED_DEEPSLATE)) {
            return ApexDecay.Kind.COBBLE;
        }
        if (baseOf(s) != null) {
            return ApexDecay.Kind.POLISHED;
        }
        if (s.is(BlockTags.BASE_STONE_OVERWORLD)) {
            return ApexDecay.Kind.STONE;
        }
        if (crackedOf(s) != null) {
            return ApexDecay.Kind.MASONRY;
        }
        if (s.is(Blocks.CRACKED_STONE_BRICKS) || s.is(Blocks.CRACKED_DEEPSLATE_BRICKS) || s.is(Blocks.CRACKED_DEEPSLATE_TILES)
                || s.is(Blocks.BRICKS)) {
            return ApexDecay.Kind.CRACKED_MASONRY;
        }
        if (sandstone(s) != null) {
            return ApexDecay.Kind.SANDSTONE;
        }
        if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.MYCELIUM) || s.is(Blocks.DIRT_PATH)) {
            return ApexDecay.Kind.GRASS;
        }
        if (s.is(Blocks.DIRT) || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.FARMLAND)) {
            return ApexDecay.Kind.DIRT;
        }
        if (s.is(Blocks.COARSE_DIRT)) {
            return ApexDecay.Kind.COARSE;
        }
        if (s.is(BlockTags.LOGS)) {
            return AxeItem.getAxeStrippingState(s) != null ? ApexDecay.Kind.LOG : ApexDecay.Kind.STRIPPED_LOG;
        }
        if (s.is(BlockTags.LEAVES)) {
            return ApexDecay.Kind.LEAVES;
        }
        if (s.is(Blocks.DEAD_BUSH)) {
            return ApexDecay.Kind.DEAD;
        }
        if (s.is(Blocks.SNOW)) {
            return ApexDecay.Kind.SNOW_LAYER;
        }
        if (s.is(BlockTags.CROPS)) {
            return ApexDecay.Kind.CROP;
        }
        if (s.getBlock() instanceof WeatheringCopper && WeatheringCopper.getNext(s.getBlock()).isPresent()) {
            return ApexDecay.Kind.COPPER;
        }
        if ((s.is(Blocks.ANVIL) || s.is(Blocks.CHIPPED_ANVIL)) && AnvilBlock.damage(s) != null) {
            return ApexDecay.Kind.ANVIL;
        }
        if (s.getBlock() instanceof BushBlock || s.is(BlockTags.FLOWERS) || s.canBeReplaced() && !s.blocksMotion()) {
            return ApexDecay.Kind.PLANT;
        }
        return ApexDecay.Kind.OTHER;
    }

    /** The plain stone a polished or smooth block was cut from, or null. */
    private static Block baseOf(BlockState s) {
        if (s.is(Blocks.SMOOTH_STONE)) return Blocks.STONE;
        if (s.is(Blocks.POLISHED_GRANITE)) return Blocks.GRANITE;
        if (s.is(Blocks.POLISHED_DIORITE)) return Blocks.DIORITE;
        if (s.is(Blocks.POLISHED_ANDESITE)) return Blocks.ANDESITE;
        if (s.is(Blocks.POLISHED_DEEPSLATE)) return Blocks.DEEPSLATE;
        if (s.is(Blocks.POLISHED_TUFF)) return Blocks.TUFF;
        return null;
    }

    /** The cracked form of whole masonry, or null. */
    private static Block crackedOf(BlockState s) {
        if (s.is(Blocks.STONE_BRICKS) || s.is(Blocks.MOSSY_STONE_BRICKS) || s.is(Blocks.CHISELED_STONE_BRICKS)) return Blocks.CRACKED_STONE_BRICKS;
        if (s.is(Blocks.DEEPSLATE_BRICKS)) return Blocks.CRACKED_DEEPSLATE_BRICKS;
        if (s.is(Blocks.DEEPSLATE_TILES)) return Blocks.CRACKED_DEEPSLATE_TILES;
        return null;
    }

    /** The sand a sandstone wears down to, or null when it is no sandstone. */
    private static Block sandstone(BlockState s) {
        if (s.is(Blocks.SANDSTONE) || s.is(Blocks.CHISELED_SANDSTONE) || s.is(Blocks.CUT_SANDSTONE) || s.is(Blocks.SMOOTH_SANDSTONE)) {
            return Blocks.SAND;
        }
        if (s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.CHISELED_RED_SANDSTONE) || s.is(Blocks.CUT_RED_SANDSTONE) || s.is(Blocks.SMOOTH_RED_SANDSTONE)) {
            return Blocks.RED_SAND;
        }
        return null;
    }

    private static boolean deepslate(BlockState s) {
        return s.is(Blocks.DEEPSLATE) || s.is(Blocks.COBBLED_DEEPSLATE) || s.is(Blocks.CRACKED_DEEPSLATE_BRICKS)
                || s.is(Blocks.CRACKED_DEEPSLATE_TILES) || s.is(Blocks.POLISHED_DEEPSLATE);
    }

    /** The state one aging step makes of a cell, keeping its family; null when there is none. */
    private static BlockState aged(ApexDecay.Outcome outcome, BlockState s) {
        return switch (outcome) {
            case NONE, WITHER -> null;
            case BASE_STONE -> {
                Block base = baseOf(s);
                yield base == null ? null : base.defaultBlockState();
            }
            case CRACKED -> {
                Block cracked = crackedOf(s);
                yield cracked == null ? null : cracked.defaultBlockState();
            }
            case COBBLE -> (deepslate(s) ? Blocks.COBBLED_DEEPSLATE : Blocks.COBBLESTONE).defaultBlockState();
            case GRAVEL -> Blocks.GRAVEL.defaultBlockState();
            case SAND -> {
                Block sand = sandstone(s);
                yield (sand != null ? sand : Blocks.SAND).defaultBlockState();
            }
            case DIRT -> Blocks.DIRT.defaultBlockState();
            case COARSE_DIRT -> Blocks.COARSE_DIRT.defaultBlockState();
            case STRIPPED -> AxeItem.getAxeStrippingState(s);
            case NEXT_COPPER -> WeatheringCopper.getNext(s.getBlock()).map(b -> b.withPropertiesOf(s)).orElse(null);
            case NEXT_ANVIL -> AnvilBlock.damage(s);
        };
    }

    /** A withered plant: a dead bush where one can stand and the plant was a single block, otherwise nothing. */
    private static boolean wither(ApexTerrain terrain, ServerLevel level, BlockPos pos, BlockState s) {
        BlockState bush = Blocks.DEAD_BUSH.defaultBlockState();
        boolean single = !s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && !s.is(BlockTags.LEAVES) && !s.is(Blocks.SNOW);
        if (single && bush.canSurvive(level, pos)) {
            return terrain.transmute(pos, bush);
        }
        return terrain.carve(pos);
    }

    /**
     * Ages one column by one step: what stands on the ground (trunks, leaves, plants, snow) each take
     * their step and the walk goes on down; the first ground cell takes its step and the walk stops.
     * Gravel or sand that would hang over a free cell settles as coarse dirt instead. Never digs.
     *
     * @param withered told of every cell that withered, for the dust
     * @return {@link ApexDecay#pack} of the edits made and what the ground did; {@code UNLOADED} also
     *         when the ground's step was refused (no budget, a held cell, a protection veto), so the
     *         ledger leaves the column to be tried again by a later wave
     */
    public static int decayColumn(ApexTerrain terrain, ServerLevel level, int x, int z, Consumer<BlockPos> withered) {
        int y = top(level, x, z);
        if (y == Integer.MIN_VALUE) {
            return ApexDecay.pack(0, ApexDecay.Ground.UNLOADED);
        }
        int edits = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, y, z);
        for (int step = 0; step < COLUMN_DEPTH && y - step >= level.getMinY(); step++) {
            at.setY(y - step);
            BlockState state = level.getBlockState(at);
            // an unbreakable block (a barrier ceiling, bedrock) is never the ground that ages: look past it
            if (state.isAir() || state.getDestroySpeed(level, at) < 0.0F) {
                continue;
            }
            ApexDecay.Kind kind = decayKind(state);
            ApexDecay.Outcome outcome = ApexDecay.age(kind);
            BlockPos pos = at.immutable();
            if (ApexDecay.vegetation(kind)) {
                if (outcome == ApexDecay.Outcome.WITHER) {
                    if (wither(terrain, level, pos, state)) {
                        edits++;
                        withered.accept(pos);
                    }
                } else if (outcome != ApexDecay.Outcome.NONE) {
                    BlockState next = aged(outcome, state);
                    if (next != null && terrain.transmute(pos, next)) {
                        edits++;
                    }
                }
                continue;
            }
            if (outcome == ApexDecay.Outcome.NONE) {
                return ApexDecay.pack(edits, ApexDecay.chainEnd(kind) ? ApexDecay.Ground.AT_END : ApexDecay.Ground.STILL);
            }
            ApexDecay.Outcome settled = ApexDecay.settle(outcome, FallingBlock.isFree(level.getBlockState(pos.below())));
            BlockState next = aged(settled, state);
            if (next == null) {
                return ApexDecay.pack(edits, ApexDecay.Ground.STILL);
            }
            if (next == state) {
                // coarse dirt over a hollow is already what its last step would settle as; a column
                // this cast settled is ENDED in the ledger and never read again, so this is old dust
                return ApexDecay.pack(edits, ApexDecay.Ground.AT_END);
            }
            if (!terrain.transmute(pos, next)) {
                return ApexDecay.pack(edits, ApexDecay.Ground.UNLOADED);
            }
            edits++;
            boolean ended = settled != outcome || ApexDecay.chainEnd(ApexDecay.after(settled, kind));
            return ApexDecay.pack(edits, ended ? ApexDecay.Ground.ENDED : ApexDecay.Ground.AGED);
        }
        return ApexDecay.pack(edits, ApexDecay.Ground.STILL);
    }
}

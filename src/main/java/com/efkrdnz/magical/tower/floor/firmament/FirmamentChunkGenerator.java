package com.efkrdnz.magical.tower.floor.firmament;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/**
 * Floor 1's chunk generator. It writes what {@link FirmamentTerrain} says into a chunk, column by
 * column. There are no carvers, surface rules or vanilla noise, and the world's seed is not read:
 * the Firmament is the same in every save.
 */
public final class FirmamentChunkGenerator extends ChunkGenerator {
    public static final MapCodec<FirmamentChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
    ).apply(instance, FirmamentChunkGenerator::new));

    public FirmamentChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    public FirmamentTerrain terrain() {
        return FirmamentTerrain.WORLD;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        FirmamentTerrain terrain = terrain();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        FirmamentTerrain.Features features = terrain.features(minX, minZ);
        Column column = new Column();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                column.reset();
                terrain.column(minX + dx, minZ + dz, features, column);
                for (int y = column.lowest(); y <= column.highest(); y++) {
                    Mat mat = column.get(y);
                    if (mat == Mat.AIR) {
                        continue;
                    }
                    BlockState state = FirmamentPalette.state(mat);
                    chunk.setBlockState(pos.set(dx, y, dz), state, false);
                    ocean.update(dx, y, dz, state);
                    surface.update(dx, y, dz, state);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    private static Column columnAt(int x, int z) {
        Column column = new Column();
        FirmamentTerrain.WORLD.column(x, z, column);
        return column;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        Column column = columnAt(x, z);
        for (int y = column.top(); y >= Firmament.MIN_Y; y--) {
            if (type.isOpaque().test(FirmamentPalette.state(column.get(y)))) {
                return y + 1;
            }
        }
        return level.getMinY();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        Column column = columnAt(x, z);
        BlockState[] states = new BlockState[level.getHeight()];
        for (int i = 0; i < states.length; i++) {
            states[i] = FirmamentPalette.state(column.get(level.getMinY() + i));
        }
        return new NoiseColumn(level.getMinY(), states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        FirmamentTerrain terrain = terrain();
        Fragments.Ground ground = terrain.fragments().at(pos.getX() + 0.5, pos.getZ() + 0.5);
        info.add(String.format(Locale.ROOT, "Firmament: %s, breakage %.2f, rift %.2f, cell %d,%d, edge %.0f",
                terrain.zone(pos.getX(), pos.getY(), pos.getZ()), ground.breakage(), ground.rift(),
                ground.body().i(), ground.body().j(), Math.min(ground.edge(), 999)));
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
    }

    @Override
    public int getGenDepth() {
        return Firmament.HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return Firmament.MIN_Y;
    }

    @Override
    public int getMinY() {
        return Firmament.MIN_Y;
    }
}

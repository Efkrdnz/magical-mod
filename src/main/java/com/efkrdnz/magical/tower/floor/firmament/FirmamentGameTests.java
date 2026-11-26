package com.efkrdnz.magical.tower.floor.firmament;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalFirmament;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Torn Firmament in a live server. The test server never loads a datapack dimension, so the
 * generator is handed a chunk of its own to fill. The dimension itself is checked in a capture
 * (see CLAUDE.md, "Floor 1: The Torn Firmament").
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class FirmamentGameTests {
    private FirmamentGameTests() {}

    @GameTest(template = "unwaking_empty", batch = "torn_firmament")
    public static void everyMaterialHasItsBlock(GameTestHelper helper) {
        for (Mat mat : Mat.values()) {
            BlockState state = FirmamentPalette.state(mat);
            helper.assertTrue(state != null, "no block for " + mat);
            helper.assertTrue((mat == Mat.AIR) == state.isAir(), mat + " is air exactly when it is AIR");
        }
        ServerLevel level = helper.getLevel();
        helper.assertTrue(FirmamentPalette.state(Mat.VEIL_VINE).is(BlockTags.CLIMBABLE), "a vine is climbed");
        helper.assertTrue(FirmamentPalette.state(Mat.WATER).is(Blocks.WATER), "rivers are water");
        helper.assertTrue(FirmamentPalette.state(Mat.UPFALL).getDestroySpeed(level, BlockPos.ZERO) < 0.0F, "nothing breaks an upfall");
        helper.assertTrue(FirmamentPalette.state(Mat.RIFT_LIGHT).getCollisionShape(level, BlockPos.ZERO).isEmpty(),
                "the sea holds nothing up");
        helper.succeed();
    }

    @GameTest(template = "unwaking_empty", batch = "torn_firmament")
    public static void theGeneratorLaysThePlateauIntoAChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Registry<Biome> biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        FirmamentChunkGenerator generator = new FirmamentChunkGenerator(new FirmamentBiomeSource(biome(biomes, "plateau"),
                biome(biomes, "fractures"), biome(biomes, "drift"), biome(biomes, "shardfield"), biome(biomes, "rift"),
                biome(biomes, "abyss")));
        RandomState random = RandomState.create(NoiseGeneratorSettings.dummy(),
                level.registryAccess().lookupOrThrow(Registries.NOISE), 12345L);
        LevelHeightAccessor height = LevelHeightAccessor.create(Firmament.MIN_Y, Firmament.HEIGHT);
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(0, 0), UpgradeData.EMPTY, height, biomes, null);
        generator.fillFromNoise(Blender.empty(), random, level.structureManager(), chunk).join();
        int top = FirmamentTerrain.WORLD.land(5, 5).top();
        helper.assertTrue(chunk.getBlockState(new BlockPos(5, Firmament.SEA_TOP, 5)).is(MagicalFirmament.RIFT_LIGHT.get()), "the sea");
        helper.assertTrue(chunk.getBlockState(new BlockPos(5, top - 20, 5)).isSolid(), "the plateau's stone");
        helper.assertTrue(generator.getBaseHeight(5, 5, Heightmap.Types.WORLD_SURFACE_WG, height, random) > top,
                "the surface is up on the plateau");
        helper.succeed();
    }

    private static Holder<Biome> biome(Registry<Biome> biomes, String zone) {
        return biomes.getOrThrow(ResourceKey.create(Registries.BIOME,
                ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "firmament_" + zone)));
    }
}

package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The fluid path: a pond boils away for good only in LASTING, and is left alone otherwise. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class ApexFluidGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private ApexFluidGameTests() {}

    /** A stone floor with a three by three pond one deep in the middle of it. */
    private static void pond(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) {
            helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
        for (int x = 3; x <= 5; x++) for (int z = 3; z <= 5; z++) {
            helper.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
        }
    }

    private static int water(GameTestHelper helper) {
        int n = 0;
        for (int x = 3; x <= 5; x++) for (int z = 3; z <= 5; z++) {
            if (helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.WATER)) n++;
        }
        return n;
    }

    private static int boil(GameTestHelper helper, ApexTerrain terrain) {
        int done = 0;
        for (int x = 3; x <= 5; x++) for (int z = 3; z <= 5; z++) {
            if (terrain.evaporate(helper.absolutePos(new BlockPos(x, 1, z)))) done++;
        }
        return done;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "apex_fluid_lasting")
    public static void lastingEvaporatesThePond(GameTestHelper helper) {
        pond(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(0, 2, 0), "apex-fluid-lasting-test");
        ServerLevel level = helper.getLevel();
        ApexTerrain terrain = new ApexTerrain(level, player, ApexTerrainMode.LASTING, 64);
        terrain.perTick(64);
        helper.assertTrue(boil(helper, terrain) == 9, "LASTING did not boil all nine cells");
        // a deep column is refused: it would only refill
        BlockPos deep = helper.absolutePos(new BlockPos(7, 5, 7));
        for (int d = 0; d < 4; d++) level.setBlock(deep.below(d), Blocks.WATER.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
        helper.assertFalse(terrain.evaporate(deep), "water four deep was boiled");
        for (int d = 0; d < 4; d++) level.setBlock(deep.below(d), Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(water(helper) == 0, "the pond came back: " + water(helper));
            player.discard();
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "apex_fluid_other")
    public static void borrowedAndCosmeticLeaveThePond(GameTestHelper helper) {
        pond(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(0, 2, 0), "apex-fluid-other-test");
        ServerLevel level = helper.getLevel();
        ApexTerrain borrowed = new ApexTerrain(level, player, ApexTerrainMode.BORROWED, 64);
        ApexTerrain cosmetic = new ApexTerrain(level, player, ApexTerrainMode.COSMETIC, 64);
        helper.assertTrue(boil(helper, borrowed) == 0, "BORROWED boiled water it cannot give back");
        helper.assertTrue(boil(helper, cosmetic) == 0, "COSMETIC boiled water");
        helper.assertFalse(borrowed.freeze(helper.absolutePos(new BlockPos(4, 1, 4)), Blocks.ICE.defaultBlockState()),
                "BORROWED froze water");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(water(helper) == 9, "the pond changed: " + water(helper));
            player.discard();
            helper.succeed();
        });
    }
}

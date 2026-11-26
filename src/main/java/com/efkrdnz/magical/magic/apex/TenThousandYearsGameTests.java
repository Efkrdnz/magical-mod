package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.TenThousandYearsEntity;
import com.efkrdnz.magical.gametest.GameTestChunks;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Ten Thousand Years against a real level. The arithmetic is pure ({@code TenThousandYearsTest},
 * {@code ApexDecayTest}, {@code AgeLedgerTest}); what is pinned here is what the waves do to ground
 * and bodies. The disc is shrunk through {@link TenThousandYears#testRadius} and every column ages
 * through {@link TenThousandYears#testDensity}; the tempo is bought to the top so four waves fit in a
 * test. Bodies are teleported a fraction past their block so the ground under them is read before the
 * front reaches them.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class TenThousandYearsGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final double SMALL = 8.0D;
    private static final Vec3 CENTRE = new Vec3(2.5D, 2.0D, 2.5D);
    private static final MagicSkillTuning FAST = new MagicSkillTuning(0, 4, 0, 0, 0);
    private static final TicketType<ChunkPos> STAGE = TicketType.create("magical_ages_stage", Comparator.comparingLong(ChunkPos::toLong));

    private TenThousandYearsGameTests() {}

    private static ServerPlayer caster(GameTestHelper helper, String name, ApexTerrainMode mode) {
        ApexService.clear(helper.getLevel().getServer());
        TenThousandYears.testRadius = SMALL;
        TenThousandYears.testDensity = 1.0D;
        stage(helper, true);
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(-7, 2, -7), name);
        ApexService.terrainOverride(player, mode);
        return player;
    }

    private static TenThousandYearsEntity cast(GameTestHelper helper, ServerPlayer caster, int startTick) {
        TenThousandYearsEntity ages = TenThousandYearsEntity.create(caster, MagicContent.TEN_THOUSAND_YEARS.resolve(FAST),
                helper.absoluteVec(CENTRE), startTick);
        helper.assertTrue(ages != null, "the cast was refused");
        helper.getLevel().addFreshEntity(ages);
        return ages;
    }

    private static TenThousandYears.Times clock() {
        return TenThousandYears.times(ApexScale.tempo(FAST.speed()), SMALL);
    }

    private static void done(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        TenThousandYears.testRadius = 0.0D;
        TenThousandYears.testDensity = 0.0D;
        stage(helper, false);
        helper.succeed();
    }

    /** A floor of {@code top} over {@code under}, cleared above, round the centre. */
    private static void floor(GameTestHelper helper, Block top, Block under) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-8, 2, -8)), helper.absolutePos(new BlockPos(12, 8, 12)))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int x = -8; x <= 12; x++) {
            for (int z = -8; z <= 12; z++) {
                level.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), under.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(helper.absolutePos(new BlockPos(x, 1, z)), top.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void stage(GameTestHelper helper, boolean forced) {
        BlockPos from = helper.absolutePos(new BlockPos(-16, 0, -16));
        BlockPos to = helper.absolutePos(new BlockPos(20, 0, 20));
        ServerLevel level = helper.getLevel();
        for (int x = Math.min(from.getX(), to.getX()) >> 4; x <= Math.max(from.getX(), to.getX()) >> 4; x++) {
            for (int z = Math.min(from.getZ(), to.getZ()) >> 4; z <= Math.max(from.getZ(), to.getZ()) >> 4; z++) {
                ChunkPos pos = new ChunkPos(x, z);
                if (forced) {
                    level.getChunkSource().addRegionTicket(STAGE, pos, 2, pos, true);
                } else {
                    level.getChunkSource().removeRegionTicket(STAGE, pos, 2, pos, true);
                }
            }
        }
        if (forced) {
            GameTestChunks.awaitTicking(level, from, to);
        }
    }

    /** A husk standing a fraction past its block, so the front reads its ground first. */
    private static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = helper.spawn(EntityType.HUSK, at);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024.0D);
        husk.setHealth(1024.0F);
        Vec3 off = helper.absoluteVec(new Vec3(at.getX() + 0.5D, at.getY(), at.getZ() + 0.75D));
        husk.teleportTo(off.x, off.y, off.z);
        return husk;
    }

    /** What the floor cells well inside the disc are, block by count, for a failure message. */
    private static String census(GameTestHelper helper) {
        java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
        for (int x = -3; x <= 8; x++) {
            for (int z = -3; z <= 8; z++) {
                double dx = x + 0.5D - CENTRE.x;
                double dz = z + 0.5D - CENTRE.z;
                if (dx * dx + dz * dz < (SMALL - 1.5D) * (SMALL - 1.5D)) {
                    counts.merge(helper.getBlockState(new BlockPos(x, 1, z)).getBlock().getDescriptionId(), 1, Integer::sum);
                }
            }
        }
        return counts.toString();
    }

    /** How many floor cells well inside the disc are not {@code expect}; none may be air. */
    private static int ended(GameTestHelper helper, Block expect) {
        int wrong = 0;
        for (int x = -3; x <= 8; x++) {
            for (int z = -3; z <= 8; z++) {
                double dx = x + 0.5D - CENTRE.x;
                double dz = z + 0.5D - CENTRE.z;
                if (dx * dx + dz * dz >= (SMALL - 1.5D) * (SMALL - 1.5D)) {
                    continue;
                }
                BlockPos ground = new BlockPos(x, 1, z);
                helper.assertFalse(helper.getBlockState(ground).isAir(), "aged ground must never become air, at " + x + "," + z);
                if (!helper.getBlockState(ground).is(expect)) {
                    wrong++;
                }
            }
        }
        return wrong;
    }

    /** Four waves over stone: cobble, gravel, sand, and never a hole. */
    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "ages_1")
    public static void stoneAgesToSandAndNeverToAir(GameTestHelper helper) {
        floor(helper, Blocks.STONE, Blocks.STONE);
        ServerPlayer caster = caster(helper, "ages-stone-test", ApexTerrainMode.LASTING);
        TenThousandYears.Times clock = clock();
        helper.runAtTickTime(1, () -> cast(helper, caster, TenThousandYears.GATHER - 2));
        helper.runAtTickTime(clock.agesEnd() - TenThousandYears.GATHER + 20, () -> {
            int wrong = ended(helper, Blocks.SAND);
            helper.assertTrue(wrong == 0, "every aged stone column must end as sand: " + wrong + " did not " + census(helper));
            done(helper);
        });
    }

    /** Cobble over a hollow would become gravel and fall; it settles as coarse dirt instead. */
    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "ages_2")
    public static void looseMatterOverAHollowSettlesAsCoarseDirt(GameTestHelper helper) {
        floor(helper, Blocks.COBBLESTONE, Blocks.AIR);
        ServerPlayer caster = caster(helper, "ages-hollow-test", ApexTerrainMode.LASTING);
        TenThousandYears.Times clock = clock();
        helper.runAtTickTime(1, () -> cast(helper, caster, TenThousandYears.GATHER - 2));
        helper.runAtTickTime(1 + clock.travel() + 10, () -> {
            int wrong = ended(helper, Blocks.COARSE_DIRT);
            helper.assertTrue(wrong == 0, "cobble over a hollow must settle as coarse dirt: " + wrong + " did not " + census(helper));
            done(helper);
        });
    }

    /**
     * Gravel this cast turns to dust spares the body on it from the first wave on; stone takes two
     * waves to reach dust, so its body loses two slices; desert sand was dust before the cast and is
     * no shelter, so its body loses all four.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "ages_3")
    public static void groundThisCastFinishedSparesAndADesertDoesNot(GameTestHelper helper) {
        floor(helper, Blocks.STONE, Blocks.STONE);
        helper.setBlock(new BlockPos(2, 1, 7), Blocks.GRAVEL);
        helper.setBlock(new BlockPos(7, 1, 2), Blocks.SAND);
        ServerPlayer caster = caster(helper, "ages-spare-test", ApexTerrainMode.LASTING);
        Husk onGravel = husk(helper, new BlockPos(2, 2, 7));
        // its column (-4, 3 from the centre's block) is nearer the centre than the body is, as for the other two
        Husk onStone = husk(helper, new BlockPos(-2, 2, 5));
        Husk onSand = husk(helper, new BlockPos(7, 2, 2));
        TenThousandYears.Times clock = clock();
        TenThousandYearsEntity[] ages = new TenThousandYearsEntity[1];
        helper.runAtTickTime(1, () -> ages[0] = cast(helper, caster, TenThousandYears.GATHER - 2));
        helper.runAtTickTime(clock.agesEnd() - TenThousandYears.GATHER + 10, () -> {
            int gravel = ages[0].slicesTaken(onGravel.getUUID());
            int stone = ages[0].slicesTaken(onStone.getUUID());
            int sand = ages[0].slicesTaken(onSand.getUUID());
            helper.assertTrue(gravel == 0, "gravel this cast turned to dust must spare its body: " + gravel);
            helper.assertTrue(stone == 2, "stone ages for two waves before it is dust: " + stone + " " + census(helper));
            helper.assertTrue(sand == TenThousandYears.MAX_SLICES, "desert sand is no shelter: " + sand);
            helper.assertTrue(ApexAging.slicesOn(onSand) == TenThousandYears.MAX_SLICES, "and the body wears them");
            done(helper);
        });
    }

    /** The slice a wave took comes back the moment the cast ends. */
    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "ages_4")
    public static void theMaxHealthSliceComesOffWhenTheCastEnds(GameTestHelper helper) {
        floor(helper, Blocks.STONE, Blocks.STONE);
        ServerPlayer caster = caster(helper, "ages-slice-test", ApexTerrainMode.COSMETIC);
        Husk husk = husk(helper, new BlockPos(2, 2, 5));
        helper.runAtTickTime(1, () -> cast(helper, caster, TenThousandYears.GATHER - 2));
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(ApexAging.slicesOn(husk) == 1, "the first wave must take a slice: " + ApexAging.slicesOn(husk));
            double expected = 1024.0D * (1.0D - TenThousandYears.SLICE);
            helper.assertTrue(Math.abs(husk.getMaxHealth() - expected) < 0.01D, "max health must fall by a slice: " + husk.getMaxHealth());
            ApexService.clear(helper.getLevel().getServer());
        });
        helper.runAtTickTime(42, () -> {
            helper.assertTrue(ApexAging.slicesOn(husk) == 0, "the slice must come back when the cast ends");
            helper.assertTrue(husk.getMaxHealth() == 1024.0F, "max health must be whole again: " + husk.getMaxHealth());
            done(helper);
        });
    }

    /** A calf crossed by a wave is a cow. */
    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "ages_5")
    public static void aBabyCrossedByAWaveGrowsUp(GameTestHelper helper) {
        floor(helper, Blocks.STONE, Blocks.STONE);
        ServerPlayer caster = caster(helper, "ages-calf-test", ApexTerrainMode.COSMETIC);
        Cow calf = helper.spawn(EntityType.COW, new BlockPos(2, 2, 5));
        calf.setNoAi(true);
        calf.setAge(-24000);
        helper.runAtTickTime(1, () -> cast(helper, caster, TenThousandYears.GATHER - 2));
        helper.runAtTickTime(40, () -> {
            helper.assertFalse(calf.isBaby(), "a calf crossed by a wave must grow up");
            done(helper);
        });
    }

    /** With the land left alone, the wave still ages the body and changes not a block. */
    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "ages_6")
    public static void cosmeticTouchesNoTerrainButStillAges(GameTestHelper helper) {
        floor(helper, Blocks.STONE, Blocks.STONE);
        ServerPlayer caster = caster(helper, "ages-cosmetic-test", ApexTerrainMode.COSMETIC);
        Husk husk = husk(helper, new BlockPos(2, 2, 5));
        TenThousandYears.Times clock = clock();
        TenThousandYearsEntity[] ages = new TenThousandYearsEntity[1];
        helper.runAtTickTime(1, () -> ages[0] = cast(helper, caster, TenThousandYears.GATHER - 2));
        helper.runAtTickTime(1 + clock.travel() + 10, () -> {
            helper.assertTrue(ended(helper, Blocks.STONE) == 0, "a cosmetic cast must change no block");
            helper.assertTrue(ages[0].columnsRead() == 0, "nor read any");
            helper.assertTrue(ApexAging.slicesOn(husk) >= 1, "but it still ages the body");
            done(helper);
        });
    }

    /** Aimed at open sky the cast is refused before the bill: no cooldown, no mana, nothing raised. */
    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "ages_7")
    public static void anAimAtOpenSkyIsRefusedAndCostsNothing(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        ServerPlayer caster = GameTestPlayers.survival(helper, new BlockPos(2, 32, 2), "ages-sky-test");
        PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.TEN_THOUSAND_YEARS.id());
        state.addMaxManaBonus(400);
        state.setMana(state.maxMana());
        caster.setXRot(-60.0F);
        int mana = state.mana();
        MagicCastingService.castById(caster, MagicContent.TEN_THOUSAND_YEARS.id(), false);
        helper.assertFalse(state.isSkillOnCooldown(MagicContent.TEN_THOUSAND_YEARS.id()), "a refused cast must not start the cooldown");
        helper.assertTrue(state.mana() == mana, "nor cost mana: " + mana + " -> " + state.mana());
        helper.assertTrue(ApexService.liveCount(helper.getLevel().getServer()) == 0, "nor raise anything");
        helper.succeed();
    }
}

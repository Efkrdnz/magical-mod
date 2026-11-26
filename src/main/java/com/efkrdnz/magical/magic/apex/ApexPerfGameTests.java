package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.CelestialMeridianEntity;
import com.efkrdnz.magical.entity.apex.CycloneEntity;
import com.efkrdnz.magical.entity.apex.EventHorizonEntity;
import com.efkrdnz.magical.entity.apex.FinalJudgementEntity;
import com.efkrdnz.magical.entity.apex.LastHourEntity;
import com.efkrdnz.magical.entity.apex.TenThousandYearsEntity;
import com.efkrdnz.magical.gametest.GameTestChunks;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * All three Tier 5 catastrophes live at once, held to the performance budget a tick: no cast reads
 * more columns than its own {@code COLUMN_VISITS}, no cast edits more than its session allows (96, or
 * the whole server bucket while it is the only live cast) and the three together never edit more
 * than the server bucket. COSMETIC does no terrain work at all - a cosmetic session can never spend -
 * so it is held to exactly that at full size, and the budget itself is measured in LASTING with the
 * three shrunk onto a stage. The casters are left unloaded, which keeps a fake player invulnerable, so
 * none of them dies in another's sphere and ends their cast early.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class ApexPerfGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos STAGE_CENTRE = new BlockPos(2, 1, 28);
    private static final int REACH = 26;
    private static final int SAMPLE_TICKS = 240;
    /** Long enough at the top tempo for the Ages' fourth wave and the Hour's stroke. */
    private static final int CLOCK_SAMPLE_TICKS = 420;
    private static final TicketType<ChunkPos> STAGE = TicketType.create("magical_apex_perf_stage", Comparator.comparingLong(ChunkPos::toLong));

    private ApexPerfGameTests() {}

    private record Casts(FinalJudgementEntity judgement, EventHorizonEntity horizon, CelestialMeridianEntity meridian) {}

    private static ServerPlayer caster(GameTestHelper helper, BlockPos at, String name, ApexTerrainMode mode, boolean first) {
        ServerPlayer player = first ? GameTestPlayers.survival(helper, at, name) : GameTestPlayers.another(helper, at, name);
        player.setClientLoaded(false);
        ApexService.terrainOverride(player, mode);
        return player;
    }

    private static Casts castAll(GameTestHelper helper, ApexTerrainMode mode) {
        BlockPos ground = helper.absolutePos(STAGE_CENTRE);
        ServerPlayer judge = caster(helper, new BlockPos(-20, 2, 8), "perf-judgement-test", mode, true);
        ServerPlayer well = caster(helper, new BlockPos(24, 2, 8), "perf-horizon-test", mode, false);
        ServerPlayer sun = caster(helper, new BlockPos(2, 2, 52), "perf-meridian-test", mode, false);
        FinalJudgementEntity judgement = FinalJudgementEntity.create(judge, MagicContent.GABRIEL_JUDGEMENT.resolve(MagicSkillTuning.DEFAULT),
                Vec3.atBottomCenterOf(ground.above()), null);
        EventHorizonEntity horizon = EventHorizonEntity.create(well, MagicContent.EVENT_HORIZON.resolve(MagicSkillTuning.DEFAULT),
                Vec3.atCenterOf(ground.offset(-6, 2, 0)), true);
        CelestialMeridianEntity meridian = CelestialMeridianEntity.create(sun, MagicContent.EQUINOX.resolve(MagicSkillTuning.DEFAULT),
                Vec3.atCenterOf(ground.offset(6, 3, 0)), false, 0.0D, Meridian.DAWN_END);
        helper.assertTrue(judgement != null && horizon != null && meridian != null, "a cast was refused");
        for (Entity entity : new Entity[] {judgement, horizon, meridian}) {
            helper.getLevel().addFreshEntity(entity);
        }
        return new Casts(judgement, horizon, meridian);
    }

    private static int changed(Entity controller, int last) {
        ApexCast cast = ApexService.cast(controller);
        return cast == null ? last : cast.terrain().changed();
    }

    private static void reset(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        FinalJudgement.testRadius = 0.0D;
        EventHorizon.testRadius = 0.0D;
        Meridian.testRadius = 0.0D;
        TenThousandYears.testRadius = 0.0D;
        LastHour.testRadius = 0.0D;
    }

    /** The stage reaches past the template's chunks; a ticket of the test's own keeps it ticking. */
    private static void stage(GameTestHelper helper, boolean forced) {
        BlockPos from = helper.absolutePos(STAGE_CENTRE.offset(-REACH - 8, 0, -REACH - 8));
        BlockPos to = helper.absolutePos(STAGE_CENTRE.offset(REACH + 8, 0, REACH + 8));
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

    /** Grass over two layers of stone, with the air above it cleared, or the ground given back to air. */
    private static void ground(GameTestHelper helper, boolean lay) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = helper.absolutePos(STAGE_CENTRE);
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                BlockPos column = centre.offset(dx, 0, dz);
                for (int dy = lay ? -2 : -14; dy <= 14; dy++) {
                    Block block = !lay || dy > 0 ? Blocks.AIR : dy == 0 ? Blocks.GRASS_BLOCK : Blocks.STONE;
                    level.setBlock(column.above(dy), block.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Full size, COSMETIC: all three stand together and not one column is read nor one block written. */
    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "apex_perf_1")
    public static void threeCosmeticCastsAtFullSizeTouchNoTerrain(GameTestHelper helper) {
        reset(helper);
        stage(helper, true);
        Casts[] casts = new Casts[1];
        helper.runAtTickTime(1, () -> casts[0] = castAll(helper, ApexTerrainMode.COSMETIC));
        for (int tick = 2; tick <= 120; tick++) {
            helper.runAtTickTime(tick, () -> {
                helper.assertTrue(ApexService.liveCount(helper.getLevel().getServer()) == 3, "all three must stay live");
                Casts c = casts[0];
                int read = c.judgement().columnsRead() + c.horizon().columnsRead() + c.meridian().columnsRead();
                int written = changed(c.judgement(), 0) + changed(c.horizon(), 0) + changed(c.meridian(), 0);
                helper.assertTrue(read == 0 && written == 0, "COSMETIC must touch no terrain: read " + read + ", wrote " + written);
            });
        }
        helper.runAtTickTime(121, () -> {
            reset(helper);
            stage(helper, false);
            helper.succeed();
        });
    }

    /**
     * LASTING, the three shrunk onto one stage of grass: every tick of their terrain work, each cast's
     * column visits and edits stay inside its own budget and the three together inside the bucket.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = SAMPLE_TICKS + 40, batch = "apex_perf_2")
    public static void threeLastingCastsStayInsideTheirBudgetsEveryTick(GameTestHelper helper) {
        reset(helper);
        stage(helper, true);
        ground(helper, true);
        FinalJudgement.testRadius = 8.0D;
        EventHorizon.testRadius = 20.0D;
        Meridian.testRadius = 16.0D;
        int bucket = MagicalConfig.APEX_BLOCKS_PER_TICK.get();
        Casts[] casts = new Casts[1];
        int[] last = new int[6];
        int[] peak = new int[2];
        helper.runAtTickTime(1, () -> casts[0] = castAll(helper, ApexTerrainMode.LASTING));
        for (int tick = 2; tick <= SAMPLE_TICKS; tick++) {
            int at = tick;
            helper.runAtTickTime(tick, () -> {
                Casts c = casts[0];
                boolean crowded = ApexService.liveCount(helper.getLevel().getServer()) > 1;
                int[] now = {
                    changed(c.judgement(), last[0]), changed(c.horizon(), last[1]), changed(c.meridian(), last[2]),
                    c.judgement().columnsRead(), c.horizon().columnsRead(), c.meridian().columnsRead()};
                int[] visits = {FinalJudgement.COLUMN_VISITS, EventHorizon.COLUMN_VISITS, Meridian.COLUMN_VISITS};
                int edits = 0;
                for (int i = 0; i < 3; i++) {
                    int edited = now[i] - last[i];
                    int read = now[i + 3] - last[i + 3];
                    edits += edited;
                    helper.assertTrue(edited <= (crowded ? ApexTerrain.PER_CAST_PER_TICK : bucket),
                            "cast " + i + " edited " + edited + " blocks at tick " + at);
                    helper.assertTrue(read <= visits[i], "cast " + i + " read " + read + " columns at tick " + at);
                    peak[1] = Math.max(peak[1], read);
                }
                helper.assertTrue(edits <= bucket, "the three edited " + edits + " blocks at tick " + at + ", over the bucket of " + bucket);
                peak[0] = Math.max(peak[0], edits);
                System.arraycopy(now, 0, last, 0, 6);
            });
        }
        helper.runAtTickTime(SAMPLE_TICKS + 1, () -> {
            helper.assertTrue(last[0] > 0 && last[1] > 0 && last[2] > 0,
                    "every cast must have written something, or the budget was never tested: " + last[0] + ", " + last[1] + ", " + last[2]);
            helper.assertTrue(peak[0] > 0, "no tick edited anything");
            reset(helper);
            ground(helper, false);
            stage(helper, false);
            helper.succeed();
        });
    }

    /**
     * The Cyclone alone (the dimension holds three, so it has its own batch), LASTING on the grass
     * stage: every tick it tears no more than its own cap and its session's bucket, and the slowest
     * tick it took is logged with what it tore and threw.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = SAMPLE_TICKS + 40, batch = "apex_perf_3")
    public static void aStormStaysInsideItsBudgetsEveryTick(GameTestHelper helper) {
        reset(helper);
        stage(helper, true);
        ground(helper, true);
        int bucket = MagicalConfig.APEX_BLOCKS_PER_TICK.get();
        ServerPlayer caster = caster(helper, new BlockPos(2, 2, 8), "perf-cyclone-test", ApexTerrainMode.LASTING, true);
        Vec3 foot = Vec3.atBottomCenterOf(helper.absolutePos(STAGE_CENTRE).above());
        caster.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, foot);
        CycloneEntity[] storm = new CycloneEntity[1];
        int[] last = new int[2];
        int[] peak = new int[1];
        helper.runAtTickTime(1, () -> {
            storm[0] = CycloneEntity.create(caster, MagicContent.CYCLONE.resolve(MagicSkillTuning.DEFAULT), foot);
            helper.assertTrue(storm[0] != null, "the storm was refused");
            helper.getLevel().addFreshEntity(storm[0]);
            storm[0].formNow();
        });
        for (int tick = 2; tick <= SAMPLE_TICKS; tick++) {
            int at = tick;
            helper.runAtTickTime(tick, () -> {
                int changed = changed(storm[0], last[0]);
                int torn = storm[0].torn();
                int edited = changed - last[0];
                helper.assertTrue(edited <= bucket, "the storm edited " + edited + " blocks at tick " + at);
                helper.assertTrue(torn - last[1] <= Cyclone.TEARS_PER_TICK, "the storm tore " + (torn - last[1]) + " at tick " + at);
                peak[0] = Math.max(peak[0], edited);
                last[0] = changed;
                last[1] = torn;
            });
        }
        helper.runAtTickTime(SAMPLE_TICKS + 1, () -> {
            helper.assertTrue(last[1] > 0, "the storm tore nothing, so the budget was never tested");
            MagicalMod.LOGGER.info("ApexPerf cyclone: tore {}, placed {}, peak {} edits/tick, slowest tick {} us",
                    storm[0].torn(), storm[0].placed(), peak[0], storm[0].peakTickNanos() / 1000L);
            storm[0].discard();
            reset(helper);
            ground(helper, false);
            stage(helper, false);
            helper.succeed();
        });
    }

    /**
     * Ten Thousand Years and The Last Hour together, LASTING on the grass stage, shrunk and at the top
     * tempo so all four waves and the whole clock to the stroke run inside the sample: every tick each
     * reads no more columns than its own budgets allow (the Last Hour's stamp has its own) and edits
     * no more than its session's share, and the two together stay inside the bucket.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = CLOCK_SAMPLE_TICKS + 40, batch = "apex_perf_4")
    public static void theAgesAndTheHourStayInsideTheirBudgetsEveryTick(GameTestHelper helper) {
        reset(helper);
        stage(helper, true);
        ground(helper, true);
        TenThousandYears.testRadius = 20.0D;
        LastHour.testRadius = 20.0D;
        int bucket = MagicalConfig.APEX_BLOCKS_PER_TICK.get();
        MagicSkillTuning fast = new MagicSkillTuning(0, 4, 0, 0, 0);
        ServerPlayer elder = caster(helper, new BlockPos(-20, 2, 8), "perf-ages-test", ApexTerrainMode.LASTING, true);
        ServerPlayer keeper = caster(helper, new BlockPos(24, 2, 8), "perf-hour-test", ApexTerrainMode.LASTING, false);
        Vec3 centre = Vec3.atBottomCenterOf(helper.absolutePos(STAGE_CENTRE).above());
        TenThousandYearsEntity[] ages = new TenThousandYearsEntity[1];
        LastHourEntity[] hour = new LastHourEntity[1];
        int[] last = new int[4];
        int[] peak = new int[1];
        helper.runAtTickTime(1, () -> {
            ages[0] = TenThousandYearsEntity.create(elder, MagicContent.TEN_THOUSAND_YEARS.resolve(fast), centre.add(-3.0D, 0.0D, 0.0D), 0);
            hour[0] = LastHourEntity.create(keeper, MagicContent.LAST_HOUR.resolve(fast), centre.add(3.0D, 0.0D, 0.0D), 0.0D, 0);
            helper.assertTrue(ages[0] != null && hour[0] != null, "a cast was refused");
            helper.getLevel().addFreshEntity(ages[0]);
            helper.getLevel().addFreshEntity(hour[0]);
        });
        int[] visits = {TenThousandYears.COLUMN_VISITS, LastHour.STAMP_CHECKS + LastHour.COLUMN_VISITS};
        for (int tick = 2; tick <= CLOCK_SAMPLE_TICKS; tick++) {
            int at = tick;
            helper.runAtTickTime(tick, () -> {
                boolean crowded = ApexService.liveCount(helper.getLevel().getServer()) > 1;
                int[] now = {changed(ages[0], last[0]), changed(hour[0], last[1]), ages[0].columnsRead(), hour[0].columnsRead()};
                int edits = 0;
                for (int i = 0; i < 2; i++) {
                    int edited = now[i] - last[i];
                    int read = now[i + 2] - last[i + 2];
                    edits += edited;
                    helper.assertTrue(edited <= (crowded ? ApexTerrain.PER_CAST_PER_TICK : bucket),
                            "cast " + i + " edited " + edited + " blocks at tick " + at);
                    helper.assertTrue(read <= visits[i], "cast " + i + " read " + read + " columns at tick " + at);
                }
                helper.assertTrue(edits <= bucket, "the two edited " + edits + " blocks at tick " + at + ", over the bucket of " + bucket);
                peak[0] = Math.max(peak[0], edits);
                System.arraycopy(now, 0, last, 0, 4);
            });
        }
        helper.runAtTickTime(CLOCK_SAMPLE_TICKS + 1, () -> {
            helper.assertTrue(last[0] > 0 && last[1] > 0,
                    "both casts must have written something, or the budget was never tested: " + last[0] + ", " + last[1]);
            MagicalMod.LOGGER.info("ApexPerf ages and hour: ages wrote {}, hour wrote {}, peak {} edits/tick", last[0], last[1], peak[0]);
            reset(helper);
            ground(helper, false);
            stage(helper, false);
            helper.succeed();
        });
    }
}

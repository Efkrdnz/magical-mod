package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.LastHourEntity;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Last Hour against a real level. The clock is pure ({@code LastHourTest}); what is pinned here
 * is who the hand and the stroke strike and what they leave of the ground. XII faces +x
 * ({@code theta0} 0), so sector III - the one the stroke spares - lies along +z. The dial is shrunk
 * through {@link LastHour#testRadius} and the tempo bought to the top.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class LastHourGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final double SMALL = 16.0D;
    private static final Vec3 CENTRE = new Vec3(2.5D, 2.0D, 2.5D);
    private static final MagicSkillTuning FAST = new MagicSkillTuning(0, 4, 0, 0, 0);
    private static final TicketType<ChunkPos> STAGE = TicketType.create("magical_last_hour_stage", Comparator.comparingLong(ChunkPos::toLong));

    private LastHourGameTests() {}

    private static ServerPlayer caster(GameTestHelper helper, String name, ApexTerrainMode mode) {
        ApexService.clear(helper.getLevel().getServer());
        LastHour.testRadius = SMALL;
        stage(helper, true);
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(-14, 2, -14), name);
        ApexService.terrainOverride(player, mode);
        return player;
    }

    private static LastHourEntity cast(GameTestHelper helper, ServerPlayer caster, int startTick) {
        LastHourEntity hour = LastHourEntity.create(caster, MagicContent.LAST_HOUR.resolve(FAST), helper.absoluteVec(CENTRE), 0.0D, startTick);
        helper.assertTrue(hour != null, "the cast was refused");
        helper.getLevel().addFreshEntity(hour);
        return hour;
    }

    private static LastHour.Times clock() {
        return LastHour.times(ApexScale.tempo(FAST.speed()));
    }

    private static void done(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        LastHour.testRadius = 0.0D;
        stage(helper, false);
        helper.succeed();
    }

    /** A floor of {@code top} over stone, cleared above, under the whole dial. */
    private static void floor(GameTestHelper helper, Block top) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-16, 2, -16)), helper.absolutePos(new BlockPos(20, 8, 20)))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int x = -16; x <= 20; x++) {
            for (int z = -16; z <= 20; z++) {
                level.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(helper.absolutePos(new BlockPos(x, 1, z)), top.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void stage(GameTestHelper helper, boolean forced) {
        BlockPos from = helper.absolutePos(new BlockPos(-24, 0, -24));
        BlockPos to = helper.absolutePos(new BlockPos(28, 0, 28));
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

    private static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = helper.spawn(EntityType.HUSK, at);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024.0D);
        husk.setHealth(1024.0F);
        return husk;
    }

    /** Started at the tolling: the stroke strikes the hub and sector XII, and spares sector III. */
    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "last_hour_1")
    public static void theStrokeSparesTheHourSectorAndStrikesTheRest(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer caster = caster(helper, "last-hour-stroke-test", ApexTerrainMode.COSMETIC);
        Husk safe = husk(helper, new BlockPos(2, 2, 12));
        Husk twelve = husk(helper, new BlockPos(12, 2, 2));
        Husk hub = husk(helper, new BlockPos(2, 2, 4));
        LastHour.Times clock = clock();
        LastHourEntity[] hour = new LastHourEntity[1];
        helper.runAtTickTime(1, () -> hour[0] = cast(helper, caster, clock.tollFrom()));
        helper.runAtTickTime(1 + LastHour.TOLLING + 5, () -> {
            double stroke = LastHour.stroke(MagicContent.LAST_HOUR.resolve(FAST).damage());
            helper.assertTrue(hour[0].hitsOn(safe.getUUID()) == 0 && safe.getHealth() == safe.getMaxHealth(),
                    "the stroke must spare sector III");
            helper.assertTrue(hour[0].hitsOn(twelve.getUUID()) == 1, "the stroke must strike sector XII");
            helper.assertTrue(twelve.getMaxHealth() - twelve.getHealth() >= stroke - 1.0D,
                    "for the whole stroke: " + (twelve.getMaxHealth() - twelve.getHealth()));
            helper.assertTrue(hour[0].hitsOn(hub.getUUID()) == 1, "the stroke must strike the hub");
            done(helper);
        });
    }

    /**
     * Through all three turns a body in sector XII is struck once a turn, the hub not at all, and a
     * cosmetic dial leaves the grass as it was.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 360, batch = "last_hour_2")
    public static void aSectorIsStruckOncePerTurnAndTheHubWaits(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer caster = caster(helper, "last-hour-turns-test", ApexTerrainMode.COSMETIC);
        Husk twelve = husk(helper, new BlockPos(12, 2, 2));
        Husk hub = husk(helper, new BlockPos(2, 2, 4));
        LastHour.Times clock = clock();
        LastHourEntity[] hour = new LastHourEntity[1];
        int start = LastHour.WINDING - 1;
        helper.runAtTickTime(1, () -> hour[0] = cast(helper, caster, start));
        helper.runAtTickTime(1 + clock.turnStart()[1] - start, () -> helper.assertTrue(hour[0].hitsOn(twelve.getUUID()) == 1,
                "one turn, one eruption under sector XII: " + hour[0].hitsOn(twelve.getUUID())));
        helper.runAtTickTime(1 + clock.tollFrom() - start, () -> {
            helper.assertTrue(hour[0].hitsOn(twelve.getUUID()) == 3, "three turns, three eruptions: " + hour[0].hitsOn(twelve.getUUID()));
            helper.assertTrue(hour[0].hitsOn(hub.getUUID()) == 0, "the hub never erupts during the turns");
            for (int x = -12; x <= 16; x += 2) {
                for (int z = -12; z <= 16; z += 2) {
                    helper.assertTrue(helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.GRASS_BLOCK),
                            "a cosmetic dial must change no block, at " + x + "," + z);
                }
            }
            done(helper);
        });
    }

    /** The dial's lines and a turn's eruptions scorch the grass and never open a hole. */
    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "last_hour_3")
    public static void eruptionsScorchAndNeverDig(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        ServerPlayer caster = caster(helper, "last-hour-dig-test", ApexTerrainMode.LASTING);
        LastHour.Times clock = clock();
        int start = 0;
        helper.runAtTickTime(1, () -> cast(helper, caster, start));
        helper.runAtTickTime(1 + clock.turnStart()[1] - start + 20, () -> {
            int scorched = 0;
            for (int x = -13; x <= 17; x++) {
                for (int z = -13; z <= 17; z++) {
                    double dx = x + 0.5D - CENTRE.x;
                    double dz = z + 0.5D - CENTRE.z;
                    if (dx * dx + dz * dz > SMALL * SMALL) {
                        continue;
                    }
                    BlockPos ground = new BlockPos(x, 1, z);
                    helper.assertFalse(helper.getBlockState(ground).isAir(), "the clock must never dig, at " + x + "," + z);
                    if (!helper.getBlockState(ground).is(Blocks.GRASS_BLOCK)) {
                        scorched++;
                    }
                }
            }
            helper.assertTrue(scorched >= 40, "the lines and the eruptions must scorch the grass: " + scorched);
            done(helper);
        });
    }
}

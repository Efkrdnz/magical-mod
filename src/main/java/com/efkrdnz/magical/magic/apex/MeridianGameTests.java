package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.classes.MagicalClasses;
import com.efkrdnz.magical.entity.apex.CelestialMeridianEntity;
import com.efkrdnz.magical.gametest.GameTestChunks;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicFusionService;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Celestial Meridian against a real level. The arithmetic is pure ({@code MeridianTest}); what is
 * pinned here is what the sphere does to bodies and ground. A cast is raised already into its Turning
 * where a test is about the Turning, its circle set where the test needs it, and the sphere shrunk
 * through {@link Meridian#testRadius} so it stays on the stage. Bodies stand along +z from a centre
 * over (2, 2, 2), so a body there sits at angle pi/2: in the Day of a circle at pi/2, in the Night of
 * one at -pi/2.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class MeridianGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final double D = 420.0D;
    private static final double SMALL = 24.0D;
    private static final Vec3 CENTRE = new Vec3(2.5D, 4.0D, 2.5D);
    private static final BlockPos BODY = new BlockPos(2, 2, 10);
    private static final double DAY_AT_BODY = Math.PI * 0.5D;
    private static final double NIGHT_AT_BODY = -Math.PI * 0.5D;
    private static final TicketType<ChunkPos> STAGE = TicketType.create("magical_meridian_stage", Comparator.comparingLong(ChunkPos::toLong));

    private MeridianGameTests() {}

    private static ServerPlayer caster(GameTestHelper helper, String name, ApexTerrainMode mode, BlockPos at) {
        ApexService.clear(helper.getLevel().getServer());
        Meridian.testRadius = SMALL;
        stage(helper, true);
        ServerPlayer player = GameTestPlayers.survival(helper, at, name);
        ApexService.terrainOverride(player, mode);
        return player;
    }

    private static CelestialMeridianEntity cast(GameTestHelper helper, ServerPlayer caster, Vec3 centre, boolean solstice,
            double theta0, int startTick) {
        CelestialMeridianEntity meridian = CelestialMeridianEntity.create(caster, MagicContent.EQUINOX.resolve(MagicSkillTuning.DEFAULT),
                helper.absoluteVec(centre), solstice, theta0, startTick);
        helper.assertTrue(meridian != null, "the cast was refused");
        helper.getLevel().addFreshEntity(meridian);
        return meridian;
    }

    private static void done(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        Meridian.testRadius = 0.0D;
        stage(helper, false);
        helper.succeed();
    }

    /** A stone floor at y 1 over a run of z, cleared above, outside the template's walls. */
    private static void floor(GameTestHelper helper, int fromZ, int toZ) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-3, 2, fromZ)), helper.absolutePos(new BlockPos(7, 14, toZ)))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int x = -3; x <= 7; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    /** The bodies stand outside the template's chunks; a ticket of the test's own keeps them ticking. */
    private static void stage(GameTestHelper helper, boolean forced) {
        BlockPos from = helper.absolutePos(new BlockPos(-24, 0, -24));
        BlockPos to = helper.absolutePos(new BlockPos(28, 0, 40));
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

    /** Teleports a body half a block either way each tick until the sphere has it Frozen, noting the tick. */
    private static void shiverUntilFrozen(GameTestHelper helper, CelestialMeridianEntity[] meridian, Husk husk, int[] frozenAt, int from, int to) {
        Vec3 home = husk.position();
        for (int tick = from; tick <= to; tick++) {
            int at = tick;
            helper.runAtTickTime(tick, () -> {
                if (frozenAt[0] >= 0) {
                    return;
                }
                if (meridian[0].isFrozen(husk)) {
                    frozenAt[0] = at;
                    return;
                }
                husk.teleportTo(home.x + (at % 2 == 0 ? 0.5D : -0.5D), home.y, home.z);
            });
        }
    }

    /** No floor, no target, thirty up: the cast hangs its sphere in the air and is billed for it. */
    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "meridian_1")
    public static void aCasterThirtyUpWithNoFloorIsAdmitted(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "meridian-air-test", ApexTerrainMode.COSMETIC, new BlockPos(2, 32, 2));
        PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.EQUINOX.id());
        state.addMaxManaBonus(400);
        state.setMana(state.maxMana());
        caster.setYRot(0.0F);
        caster.setXRot(-20.0F);
        int mana = state.mana();
        int cost = MagicContent.EQUINOX.resolve(state.tuningFor(MagicContent.EQUINOX.id())).manaCost();
        MagicCastingService.castById(caster, MagicContent.EQUINOX.id(), false);
        helper.assertTrue(state.isSkillOnCooldown(MagicContent.EQUINOX.id()), "a cast in the air must go through");
        helper.assertTrue(state.mana() == mana - cost, "and be billed its price: " + mana + " -> " + state.mana() + " for " + cost);
        helper.assertTrue(ApexService.liveCount(helper.getLevel().getServer()) == 1, "the sphere must be live");
        done(helper);
    }

    /** The Day burns a body and sets it alight. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "meridian_2")
    public static void theDayBurnsAndSetsABodyAlight(GameTestHelper helper) {
        floor(helper, 3, 14);
        ServerPlayer caster = caster(helper, "meridian-day-test", ApexTerrainMode.COSMETIC, new BlockPos(-2, 2, 0));
        Husk husk = husk(helper, BODY);
        helper.runAtTickTime(1, () -> cast(helper, caster, CENTRE, false, DAY_AT_BODY, Meridian.DAWN_END));
        helper.runAtTickTime(1 + 15, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "a body in the Day must burn");
            helper.assertTrue(husk.getRemainingFireTicks() > 0, "and catch fire");
            done(helper);
        });
    }

    /** The Night fills the Rime of a body that keeps moving until it is Frozen and rooted. */
    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "meridian_3")
    public static void theNightFreezesWhatMoves(GameTestHelper helper) {
        floor(helper, 3, 14);
        ServerPlayer caster = caster(helper, "meridian-night-test", ApexTerrainMode.COSMETIC, new BlockPos(-2, 2, 0));
        Husk husk = husk(helper, BODY);
        CelestialMeridianEntity[] meridian = new CelestialMeridianEntity[1];
        int[] frozenAt = {-1};
        helper.runAtTickTime(1, () -> meridian[0] = cast(helper, caster, CENTRE, false, NIGHT_AT_BODY, Meridian.DAWN_END));
        shiverUntilFrozen(helper, meridian, husk, frozenAt, 2, 40);
        helper.runAtTickTime(41, () -> {
            helper.assertTrue(frozenAt[0] >= 0, "a body moving a block a tick in the Night must freeze");
            helper.assertTrue(husk.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(CelestialMeridianEntity.FROZEN_ROOT) != null,
                    "a Frozen body must be rooted");
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "the Night itself deals nothing");
            done(helper);
        });
    }

    /**
     * Frozen in the Night, then swept by the circle's leading edge into the Day: the crossing Shatters
     * it for a fifth of D and lets the root go. The circle starts sixty degrees short of the body.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "meridian_4")
    public static void aCrossingWhileFrozenShatters(GameTestHelper helper) {
        floor(helper, 3, 14);
        ServerPlayer caster = caster(helper, "meridian-shatter-test", ApexTerrainMode.COSMETIC, new BlockPos(-2, 2, 0));
        Husk husk = husk(helper, BODY);
        CelestialMeridianEntity[] meridian = new CelestialMeridianEntity[1];
        int[] frozenAt = {-1};
        float[] before = new float[1];
        helper.runAtTickTime(1, () -> meridian[0] = cast(helper, caster, CENTRE, false, -Math.PI / 3.0D, Meridian.DAWN_END));
        shiverUntilFrozen(helper, meridian, husk, frozenAt, 2, 30);
        helper.runAtTickTime(31, () -> {
            helper.assertTrue(frozenAt[0] >= 0, "the test needs the body Frozen before the circle reaches it");
            before[0] = husk.getHealth();
        });
        helper.runAtTickTime(1 + 50, () -> {
            float taken = before[0] - husk.getHealth();
            helper.assertTrue(taken >= Meridian.shatter(D) - 1.0D, "the crossing must Shatter a Frozen body, took " + taken);
            helper.assertFalse(meridian[0].isFrozen(husk), "a Shattered body is no longer Frozen");
            helper.assertTrue(husk.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(CelestialMeridianEntity.FROZEN_ROOT) == null,
                    "and its root is let go");
            done(helper);
        });
    }

    /** A Solstice's circle never turns, and its Day bites half again as hard. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "meridian_5")
    public static void theSolsticeNeverTurnsAndBitesHarder(GameTestHelper helper) {
        floor(helper, 3, 14);
        ServerPlayer caster = caster(helper, "meridian-solstice-test", ApexTerrainMode.COSMETIC, new BlockPos(-2, 2, 0));
        Husk husk = husk(helper, BODY);
        // fire resistance halves the pulse and keeps the husk's own burning out of the reading
        husk.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
        CelestialMeridianEntity[] meridian = new CelestialMeridianEntity[1];
        helper.runAtTickTime(1, () -> meridian[0] = cast(helper, caster, CENTRE, true, DAY_AT_BODY, Meridian.DAWN_END));
        // the sphere first ticks at 41, so its first pulse is the one at 50 and the next is at 60
        helper.runAtTickTime(1 + 15, () -> {
            for (int t : new int[] {0, Meridian.DAWN_END, 120, 200, Meridian.TURNING_END, Meridian.TOTAL}) {
                // the angle is synced as a float
                helper.assertTrue(Math.abs(meridian[0].angleAt(t) - DAY_AT_BODY) < 1.0E-6D,"a Solstice must never turn, at " + t + ": " + meridian[0].angleAt(t));
            }
            float taken = husk.getMaxHealth() - husk.getHealth();
            double expected = Meridian.dayPulse(D, 0, true) * 0.5D;
            helper.assertTrue(Math.abs(taken - expected) < 0.05D, "the first Day pulse of a Solstice is half again a plain one: took " + taken
                    + ", expected " + expected);
            done(helper);
        });
    }

    /** The caster's wolf in the Day is never touched; a stranger beside it is. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "meridian_6")
    public static void anAllyIsSpared(GameTestHelper helper) {
        floor(helper, 3, 14);
        ServerPlayer caster = caster(helper, "meridian-ally-test", ApexTerrainMode.COSMETIC, new BlockPos(-2, 2, 0));
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(5, 2, 10));
        wolf.tame(caster);
        wolf.setNoAi(true);
        Husk husk = husk(helper, BODY);
        float[] health = new float[1];
        helper.runAtTickTime(1, () -> {
            health[0] = wolf.getHealth();
            cast(helper, caster, CENTRE, false, DAY_AT_BODY, Meridian.DAWN_END);
        });
        helper.runAtTickTime(1 + 15, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the stranger must burn");
            helper.assertTrue(wolf.getHealth() >= health[0] && !wolf.isOnFire(), "the caster's wolf must be spared");
            done(helper);
        });
    }

    /** A counter acquits the one who answered it and the sphere burns on for everyone else. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "meridian_7")
    public static void aCounterAcquitsAndTheCastRunsOn(GameTestHelper helper) {
        floor(helper, 3, 14);
        ServerPlayer caster = caster(helper, "meridian-acquit-test", ApexTerrainMode.COSMETIC, new BlockPos(-2, 2, 0));
        ServerPlayer defender = GameTestPlayers.another(helper, new BlockPos(-1, 2, 10), "meridian-defender-test");
        Husk husk = husk(helper, new BlockPos(6, 2, 10));
        CelestialMeridianEntity[] meridian = new CelestialMeridianEntity[1];
        float[] health = new float[1];
        helper.runAtTickTime(1, () -> {
            meridian[0] = cast(helper, caster, CENTRE, false, DAY_AT_BODY, Meridian.COUNTER_FROM + 2);
            health[0] = defender.getHealth();
        });
        helper.runAtTickTime(3, () -> meridian[0].onCountered(helper.getLevel(), defender, MagicContent.JUDGEMENT, defender.position()));
        helper.runAtTickTime(3 + 30, () -> {
            helper.assertFalse(meridian[0].isRemoved(), "a counter must acquit, never end the cast");
            ApexCast live = ApexService.cast(meridian[0]);
            helper.assertTrue(live != null && live.acquittal().contains(defender), "the defender must be acquitted");
            helper.assertTrue(defender.getHealth() >= health[0], "the acquitted defender must not burn");
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "everyone else still burns");
            done(helper);
        });
    }

    /**
     * Writing the ground, a Solstice: the Day half's grass is scorched and the Night half's is snowed
     * over, each in patches, the two split along the circle.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "meridian_8")
    public static void theDayScorchesTheGroundAndTheNightSnowsItOver(GameTestHelper helper) {
        floor(helper, 6, 23);
        for (int x = -3; x <= 7; x++) {
            for (int z = 6; z <= 23; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
            }
        }
        ServerPlayer caster = caster(helper, "meridian-ground-test", ApexTerrainMode.LASTING, new BlockPos(-2, 2, 2));
        Meridian.testRadius = 16.0D;
        helper.runAtTickTime(1, () -> cast(helper, caster, new Vec3(2.5D, 3.5D, 14.5D), true, DAY_AT_BODY, Meridian.DAWN_END));
        helper.runAtTickTime(1 + (Meridian.SOLSTICE_WAVE_END - Meridian.DAWN_END) + 5, () -> {
            int scorched = 0;
            int snowed = 0;
            for (int x = -3; x <= 7; x++) {
                for (int z = 6; z <= 23; z++) {
                    BlockPos ground = new BlockPos(x, 1, z);
                    if (z > 14 && !helper.getBlockState(ground).is(Blocks.GRASS_BLOCK)) {
                        scorched++;
                    }
                    if (z < 14 && helper.getBlockState(ground.above()).is(Blocks.SNOW)) {
                        snowed++;
                    }
                    helper.assertFalse(z > 14 && helper.getBlockState(ground.above()).is(Blocks.SNOW), "no snow may lie in the Day, at " + x + "," + z);
                }
            }
            helper.assertTrue(scorched >= 5, "the Day must scorch the grass: " + scorched);
            helper.assertTrue(snowed >= 5, "the Night must snow it over: " + snowed);
            for (int x = -3; x <= 7; x++) {
                for (int z = 6; z <= 23; z++) {
                    helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
                }
            }
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "meridian_9")
    public static void theFusionConsumesCrucibleAndLeviathanCoil(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(2, 2, 2), "meridian-fusion-test");
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlockClass(MagicalClasses.MAGIC_ORIGINATOR);
        state.unlock(MagicContent.CRUCIBLE.id());
        state.unlock(MagicContent.LEVIATHAN_COIL.id());
        helper.assertTrue(MagicFusionService.create(player, state, MagicContent.CRUCIBLE.id(), MagicContent.LEVIATHAN_COIL.id()),
                "the fusion must succeed");
        helper.assertTrue(state.hasUnlocked(MagicContent.EQUINOX.id()), "Celestial Meridian must be created");
        helper.assertFalse(state.hasUnlocked(MagicContent.CRUCIBLE.id()), "Crucible must be consumed");
        helper.assertFalse(state.hasUnlocked(MagicContent.LEVIATHAN_COIL.id()), "Leviathan Coil must be consumed");
        helper.succeed();
    }

    /**
     * Real price, from a pool raised to 500: three catastrophes live in one dimension at once, each
     * billed exactly its cost, and a fourth refused before it is billed.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "meridian_10")
    public static void threeLiveAtTheirRealPriceAndAFourthIsRefused(GameTestHelper helper) {
        floor(helper, 3, 10);
        ApexService.clear(helper.getLevel().getServer());
        Meridian.testRadius = SMALL;
        stage(helper, true);
        ResourceLocation[] skills = {MagicContent.EQUINOX.id(), MagicContent.EVENT_HORIZON.id(), MagicContent.EQUINOX.id(), MagicContent.EVENT_HORIZON.id()};
        ServerPlayer[] casters = new ServerPlayer[4];
        for (int i = 0; i < 4; i++) {
            ServerPlayer player = GameTestPlayers.another(helper, new BlockPos(2, 2, 8), "apex-price-test-" + i);
            ApexService.terrainOverride(player, ApexTerrainMode.COSMETIC);
            PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
            state.addMaxManaBonus(400);
            state.setMana(state.maxMana());
            state.unlock(skills[i]);
            player.setYRot(0.0F);
            player.setXRot(-10.0F);
            casters[i] = player;
        }
        helper.runAtTickTime(2, () -> {
            for (int i = 0; i < 4; i++) {
                PlayerMagicState state = casters[i].getData(MagicalAttachments.MAGIC_STATE);
                int mana = state.mana();
                int barrier = state.barrier();
                int cost = MagicContent.get(skills[i]).resolve(state.tuningFor(skills[i])).manaCost();
                helper.assertTrue(cost > 100 && mana >= cost, "the test needs a price beyond the default pool, within this one");
                MagicCastingService.castById(casters[i], skills[i], false);
                if (i < 3) {
                    helper.assertTrue(state.isSkillOnCooldown(skills[i]), "cast " + i + " must go through");
                    helper.assertTrue(state.mana() == mana - cost, "cast " + i + " must be billed its price, " + mana + " -> " + state.mana() + " for " + cost);
                } else {
                    helper.assertFalse(state.isSkillOnCooldown(skills[i]), "a fourth catastrophe in the dimension must be refused");
                    helper.assertTrue(state.mana() == mana && state.barrier() == barrier, "a refused fourth must not be billed");
                }
            }
            helper.assertTrue(helper.getLevel().getEntities(MagicalEntities.CELESTIAL_MERIDIAN.get(), e -> true).size() >= 2,
                    "both spheres must stand");
            done(helper);
        });
    }
}

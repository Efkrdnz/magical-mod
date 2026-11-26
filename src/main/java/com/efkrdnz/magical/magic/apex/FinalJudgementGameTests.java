package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.JudgementBeamEntity;
import com.efkrdnz.magical.entity.SovereignAegisEntity;
import com.efkrdnz.magical.entity.apex.FinalJudgementEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicPrice;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.MagicTuningStat;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.skill.apex.FinalJudgementSkill;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Judgement against a real level, cast through {@link FinalJudgementEntity#create} with the real
 * resolved stats. Every test is a batch of its own: a radius of a hundred reaches every other test in
 * a batch, and the dimension holds only three casts, so each one ends every cast before and after.
 * Where a test does not need the ground to change it runs COSMETIC; the one that does shrinks the
 * radius through {@link FinalJudgement#testRadius} so the rim fits the stage it builds.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class FinalJudgementGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos CASTER = new BlockPos(2, 2, -20);
    private static final BlockPos TARGET = new BlockPos(2, 2, 2);
    private static final FinalJudgement.Times CLOCK = FinalJudgement.DEFAULT;

    private FinalJudgementGameTests() {}

    private static void floor(GameTestHelper helper, int fromZ, int toZ) {
        for (int x = -1; x <= 5; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    private static ServerPlayer caster(GameTestHelper helper, String name, ApexTerrainMode mode) {
        return caster(helper, name, mode, CASTER);
    }

    private static ServerPlayer caster(GameTestHelper helper, String name, ApexTerrainMode mode, BlockPos at) {
        ApexService.clear(helper.getLevel().getServer());
        FinalJudgement.testRadius = 0.0D;
        ServerPlayer player = GameTestPlayers.survival(helper, at, name);
        ApexService.terrainOverride(player, mode);
        return player;
    }

    private static FinalJudgementEntity judge(GameTestHelper helper, ServerPlayer caster, Vec3 anchor, LivingEntity lock) {
        return judge(helper, caster, anchor, lock, MagicSkillTuning.DEFAULT);
    }

    private static FinalJudgementEntity judge(GameTestHelper helper, ServerPlayer caster, Vec3 anchor, LivingEntity lock, MagicSkillTuning tuning) {
        MagicSkillDefinition skill = MagicContent.GABRIEL_JUDGEMENT;
        FinalJudgementEntity judgement = FinalJudgementEntity.create(caster, skill.resolve(tuning), anchor, lock);
        helper.assertTrue(judgement != null, "the cast was refused");
        helper.getLevel().addFreshEntity(judgement);
        return judgement;
    }

    private static Husk husk(GameTestHelper helper, BlockPos at, double health) {
        Husk husk = helper.spawn(EntityType.HUSK, at);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        husk.setHealth((float) health);
        return husk;
    }

    private static void pass(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        FinalJudgement.testRadius = 0.0D;
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "final_judgement_1")
    public static void aHuskInTheCoreDies(GameTestHelper helper) {
        floor(helper, -1, 5);
        ServerPlayer caster = caster(helper, "judge-core-test", ApexTerrainMode.COSMETIC);
        Husk husk = husk(helper, TARGET, 20.0D);
        helper.runAtTickTime(1, () -> judge(helper, caster, husk.position(), husk));
        helper.runAtTickTime(1 + CLOCK.impact() + 3, () -> {
            helper.assertFalse(husk.isAlive(), "a husk in the core must not survive the impact");
            pass(helper);
        });
    }

    /** A roof is no shelter: two blocks of stone over a body in the core and the pulses land all the same. */
    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "final_judgement_2")
    public static void aRoofIsNoShelterFromThePulse(GameTestHelper helper) {
        floor(helper, -1, 5);
        ServerPlayer caster = caster(helper, "judge-cover-test", ApexTerrainMode.COSMETIC);
        Husk husk = husk(helper, TARGET, 2000.0D);
        for (int x = -6; x <= 10; x++) {
            for (int z = -6; z <= 10; z++) {
                helper.setBlock(new BlockPos(x, 6, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 7, z), Blocks.STONE);
            }
        }
        float[] afterImpact = new float[1];
        helper.runAtTickTime(1, () -> judge(helper, caster, husk.position(), null));
        helper.runAtTickTime(1 + CLOCK.impact() + 2, () -> afterImpact[0] = husk.getHealth());
        helper.runAtTickTime(1 + CLOCK.impact() + 7, () -> {
            helper.assertTrue(husk.getHealth() < afterImpact[0],
                    "a roof must not turn the pulse aside: " + afterImpact[0] + " -> " + husk.getHealth());
            for (int x = -6; x <= 10; x++) {
                for (int z = -6; z <= 10; z++) {
                    helper.setBlock(new BlockPos(x, 6, z), Blocks.AIR);
                    helper.setBlock(new BlockPos(x, 7, z), Blocks.AIR);
                }
            }
            pass(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "final_judgement_3")
    public static void aWardTurnsTheBlastAndTheHeatAsideButNotTheCore(GameTestHelper helper) {
        floor(helper, -1, 22);
        ServerPlayer caster = caster(helper, "judge-ward-test", ApexTerrainMode.COSMETIC);
        ServerLevel level = helper.getLevel();
        // eighteen blocks off the axis: past the core of ten, inside the heat once its front passes
        ServerPlayer warded = GameTestPlayers.another(helper, new BlockPos(2, 2, 20), "judge-warded-test");
        PlayerMagicState state = warded.getData(MagicalAttachments.MAGIC_STATE);
        state.setMana(state.maxMana());
        MagicSkillDefinition protection = MagicContent.AEGIS_ULTIMATE_PROTECTION;
        float[] before = new float[1];
        helper.runAtTickTime(1, () -> judge(helper, caster, helper.absoluteVec(Vec3.atBottomCenterOf(TARGET)), null));
        helper.runAtTickTime(1 + CLOCK.impact() + 1, () -> {
            SovereignAegisEntity.toggleUltimate(level, warded, protection.resolve(state.tuningFor(protection.id())));
            helper.assertTrue(SovereignAegisEntity.hasUltimate(warded), "the test needs Ultimate Protection standing");
            before[0] = FinalJudgementEntity.vitality(warded);
        });
        helper.runAtTickTime(1 + CLOCK.impact() + 2 * FinalJudgement.HEAT_EVERY + 1, () -> {
            helper.assertTrue(FinalJudgementEntity.vitality(warded) >= before[0], "the blast and the heat are weather and must not pass a ward");
            helper.assertFalse(warded.isOnFire(), "heat a ward turned aside must not set its holder alight");
            Vec3 core = helper.absoluteVec(Vec3.atBottomCenterOf(TARGET));
            warded.moveTo(core.x, core.y, core.z);
            before[0] = FinalJudgementEntity.vitality(warded);
        });
        helper.runAtTickTime(1 + CLOCK.impact() + 2 * FinalJudgement.HEAT_EVERY + 1 + FinalJudgement.PULSE_EVERY + 1, () -> {
            helper.assertTrue(FinalJudgementEntity.vitality(warded) < before[0], "the core is the verdict and must pierce the ward");
            if (SovereignAegisEntity.hasUltimate(warded)) {
                SovereignAegisEntity.toggleUltimate(level, warded, protection.resolve(state.tuningFor(protection.id())));
            }
            pass(helper);
        });
    }

    /**
     * LASTING, on a stage of sand and grass with stone under it, the radius shrunk to eight: sand near
     * the centre turns to glass, the grass inside six tenths of R is all but certainly scorched, nothing
     * two blocks past the rim changes, and nothing under the anchor is carved.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "final_judgement_4")
    public static void theHeatGlazesTheCentreLeavesThePastTheRimAndDigsNothing(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "judge-heat-test", ApexTerrainMode.LASTING);
        FinalJudgement.testRadius = 8.0D;
        ServerLevel level = helper.getLevel();
        BlockPos centre = helper.absolutePos(TARGET).below();
        int reach = 12;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                BlockPos ground = centre.offset(dx, 0, dz);
                level.setBlock(ground.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(ground, (dz <= 0 ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int up = 1; up <= 6; up++) {
                    level.setBlock(ground.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        FinalJudgementEntity[] judgement = new FinalJudgementEntity[1];
        helper.runAtTickTime(1, () -> judgement[0] = judge(helper, caster, Vec3.atBottomCenterOf(centre.above()), null));
        helper.runAtTickTime(1 + CLOCK.impact() + CLOCK.frontTicks() + 5, () -> {
            int glass = 0;
            int grass = 0;
            int scorched = 0;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double r = Math.hypot(dx, dz);
                    BlockPos ground = centre.offset(dx, 0, dz);
                    var state = level.getBlockState(ground);
                    helper.assertTrue(level.getBlockState(ground.below()).is(Blocks.STONE), "the stone under the anchor was carved at " + dx + "," + dz);
                    if (r >= 10.0D) {
                        helper.assertTrue(state.is(dz <= 0 ? Blocks.SAND : Blocks.GRASS_BLOCK), "the ground past the rim changed at " + dx + "," + dz + ": " + state);
                    }
                    if (r <= 2.0D && dz <= 0 && state.is(Blocks.GLASS)) {
                        glass++;
                    }
                    if (r <= 4.0D && dz > 0) {
                        grass++;
                        if (state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT)) {
                            scorched++;
                        }
                    }
                }
            }
            helper.assertTrue(glass > 0, "no sand near the centre turned to glass");
            helper.assertTrue(scorched >= grass * 0.8D, "the inner scar is patchy: " + scorched + " of " + grass);
            helper.assertTrue(ApexService.cast(judgement[0]).terrain().changed() > 0, "the heat wrote nothing");
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    level.setBlock(centre.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            pass(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "final_judgement_5")
    public static void sneakingFixesTheAnchorAndANearAnchorIsTaken(GameTestHelper helper) {
        // outside the test's 5x5x5 box, which the runner walls in barrier that a ray would stop at;
        // spawned where it stands, because a fake player's teleport waits for a client that never answers
        floor(helper, 6, 40);
        ServerPlayer caster = caster(helper, "judge-aim-test", ApexTerrainMode.COSMETIC, new BlockPos(2, 2, 8));
        Husk husk = husk(helper, new BlockPos(2, 2, 22), 20.0D);
        caster.setYRot(0.0F);
        caster.setXRot(4.6F);
        FinalJudgementSkill.Anchor locked = FinalJudgementSkill.anchorFor(caster, false);
        helper.assertTrue(locked != null && locked.lock() == husk, "aimed at a husk, a plain cast must lock it");
        FinalJudgementSkill.Anchor ground = FinalJudgementSkill.anchorFor(caster, true);
        helper.assertTrue(ground != null && ground.lock() == null, "a sneaking cast must take the ground, not the body");
        // looking down at the floor eight blocks out: near ground is a fair anchor, the caster is spared
        caster.setXRot(11.4F);
        FinalJudgementSkill.Anchor near = FinalJudgementSkill.anchorFor(caster, true);
        helper.assertTrue(near != null && near.position().distanceTo(caster.position()) < 12.0D, "a near anchor must be taken");
        PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
        state.setMana(state.maxMana());
        int mana = state.mana();
        // and the debug waiver casts a 220-mana command from a pool of 100
        caster.setXRot(4.6F);
        helper.assertTrue(MagicContent.GABRIEL_JUDGEMENT.resolve(MagicSkillTuning.DEFAULT).manaCost() > state.maxMana(), "the test needs a cost beyond the pool");
        MagicPrice.waiving(caster, () -> MagicCastingService.debugCastSubSkill(caster, MagicContent.GABRIEL.id(), MagicContent.GABRIEL_JUDGEMENT.id(), true));
        helper.assertFalse(helper.getLevel().getEntities(MagicalEntities.FINAL_JUDGEMENT.get(), e -> true).isEmpty(),
                "magical-debug skill must cast a skill whose price is beyond the pool");
        helper.assertTrue(state.mana() == mana, "the waiver must take nothing");
        husk.discard();
        pass(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "final_judgement_6")
    public static void aCounterAcquitsTheDefenderAndTheCastGoesOn(GameTestHelper helper) {
        floor(helper, -1, 5);
        ServerPlayer caster = caster(helper, "judge-counter-test", ApexTerrainMode.COSMETIC);
        ServerPlayer defender = GameTestPlayers.another(helper, TARGET, "judge-defender-test");
        ServerLevel level = helper.getLevel();
        FinalJudgementEntity[] judgement = new FinalJudgementEntity[1];
        float[] before = new float[1];
        helper.runAtTickTime(1, () -> judgement[0] = judge(helper, caster, helper.absoluteVec(Vec3.atBottomCenterOf(TARGET)), null));
        helper.runAtTickTime(1 + CLOCK.counterFrom() + 3, () -> {
            helper.assertTrue(judgement[0].canBeCounteredBy(defender), "the commit window must be open");
            judgement[0].onCountered(level, defender, MagicContent.GABRIEL_ULTIMATE_PROTECTION, defender.position());
            helper.assertTrue(ApexService.cast(judgement[0]).acquittal().contains(defender), "the defender must be acquitted");
            before[0] = FinalJudgementEntity.vitality(defender);
        });
        helper.runAtTickTime(1 + CLOCK.impact() + 6, () -> {
            helper.assertFalse(judgement[0].isRemoved(), "a counter must not cancel a catastrophe");
            helper.assertTrue(FinalJudgementEntity.vitality(defender) >= before[0], "the acquitted defender must be spared the impact");
            pass(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "final_judgement_7")
    public static void tierFourJudgementIsItsOwnAndOnlyTheAegisAnswersIt(GameTestHelper helper) {
        floor(helper, -1, 5);
        ServerPlayer caster = caster(helper, "judge-old-test", ApexTerrainMode.COSMETIC);
        ServerPlayer defender = GameTestPlayers.another(helper, TARGET, "judge-old-defender-test");
        PlayerMagicState state = defender.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.JUDGEMENT.id());
        JudgementBeamEntity beam = JudgementBeamEntity.create(helper.getLevel(), caster, defender, MagicContent.JUDGEMENT.resolve(MagicSkillTuning.DEFAULT));
        helper.assertTrue(MagicContent.JUDGEMENT.id().equals(beam.counterSkillId()),
                "a Tier 4 Judgement must strike and be answered as judgement, not as Gabriel's command: " + beam.counterSkillId());
        helper.assertFalse(MagicCounterService.offerCounter(defender, beam, defender.position(), 8),
                "an apex skill that is not the Aegis must not answer Judgement");
        pass(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "final_judgement_8")
    public static void threeSizePointsWidenTheSentence(GameTestHelper helper) {
        floor(helper, -1, 5);
        ServerPlayer caster = caster(helper, "judge-size-test", ApexTerrainMode.COSMETIC);
        Vec3 anchor = helper.absoluteVec(Vec3.atBottomCenterOf(TARGET));
        FinalJudgementEntity plain = judge(helper, caster, anchor, null);
        double plainRadius = plain.radius();
        ApexService.clear(helper.getLevel().getServer());
        FinalJudgementEntity wide = judge(helper, caster, anchor, null, new MagicSkillTuning(0, 0, 3, 0, 0));
        helper.assertTrue(Math.abs(plainRadius - FinalJudgement.RADIUS_BASE) < 1.0E-3D, "no points must give the base radius: " + plainRadius);
        helper.assertTrue(Math.round(wide.radius()) == 124L, "three Size points must give a radius of 124: " + wide.radius());
        pass(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "final_judgement_9")
    public static void theTunedPriceIsTheBill(GameTestHelper helper) {
        floor(helper, 6, 40);
        ServerPlayer caster = caster(helper, "judge-price-test", ApexTerrainMode.COSMETIC, new BlockPos(2, 2, 8));
        caster.setYRot(0.0F);
        caster.setXRot(4.6F);
        PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.GABRIEL.id());
        state.unlock(MagicContent.GABRIEL_JUDGEMENT.id());
        for (int i = 0; i < 3; i++) {
            state.adjustTuning(MagicContent.GABRIEL_JUDGEMENT.id(), MagicTuningStat.EFFICIENCY, 1);
        }
        state.addMaxManaBonus(400);
        state.setMana(state.maxMana());
        int cost = MagicContent.GABRIEL_JUDGEMENT.resolve(state.tuningFor(MagicContent.GABRIEL_JUDGEMENT.id())).manaCost();
        helper.assertTrue(cost < 220 && cost >= 132, "three points of efficiency must lower the price above the floor: " + cost);
        int mana = state.mana();
        MagicCastingService.debugCastSubSkill(caster, MagicContent.GABRIEL.id(), MagicContent.GABRIEL_JUDGEMENT.id(), true);
        helper.assertFalse(helper.getLevel().getEntities(MagicalEntities.FINAL_JUDGEMENT.get(), e -> true).isEmpty(), "the cast must go through");
        helper.assertTrue(state.mana() == mana - cost, "the bill must be the tuned price: " + mana + " -> " + state.mana() + " for " + cost);
        pass(helper);
    }
}

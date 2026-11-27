package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.lion.AshmaneRules;
import com.efkrdnz.magical.beast.lion.Mane;
import com.efkrdnz.magical.beast.lion.SunRing;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.kinesis.EnemyLevel;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * The Ashmane Lion in a live level: what a rank sets, the mane that resists fire until it is spent
 * and is halved by water, the Apex's immunity and heat field, the Ancient answering a fire spell,
 * the roar that spends the mane and sets a body alight, the leap's burning ground at both ends, and
 * the Sun Roar's ring that burns in front and spares the gap behind. Each is its own batch; lions with
 * AI hunt only their own husk and are removed at the end.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class AshmaneLionGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos MIDDLE = new BlockPos(2, 2, 2);

    private AshmaneLionGameTests() {
    }

    private static AshmaneLionEntity lion(GameTestHelper helper, BlockPos at, BeastRank rank, boolean ai) {
        ServerLevel level = helper.getLevel();
        AshmaneLionEntity lion = new AshmaneLionEntity(MagicalEntities.ASHMANE_LION.get(), level);
        Vec3 stand = GameTestPlayers.onFloor(helper, at);
        lion.moveTo(stand.x, stand.y, stand.z, 0.0F, 0.0F);
        lion.setYBodyRot(0.0F);
        lion.setYHeadRot(0.0F);
        lion.setNoAi(!ai);
        lion.setRank(rank, true);
        level.addFreshEntity(lion);
        return lion;
    }

    private static Husk husk(GameTestHelper helper, Vec3 at) {
        Husk husk = EntityType.HUSK.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED);
        husk.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.setInvulnerable(true);
        helper.getLevel().addFreshEntity(husk);
        return husk;
    }

    private static float hurt(AshmaneLionEntity lion, net.minecraft.world.damagesource.DamageSource source, float amount) {
        float before = lion.getHealth();
        lion.invulnerableTime = 0;
        lion.hurt(source, amount);
        return before - lion.getHealth();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "lion_1")
    public static void aRankSetsHealthSizeStepAndLevel(GameTestHelper helper) {
        for (BeastRank rank : BeastRank.values()) {
            AshmaneLionEntity lion = lion(helper, MIDDLE, rank, false);
            double scale = AshmaneRules.scale(rank);
            helper.assertTrue(Math.abs(lion.getMaxHealth() - AshmaneRules.maxHealth(rank)) < 1.0E-4, rank + " max health " + lion.getMaxHealth());
            helper.assertTrue(Math.abs(lion.getScale() - scale) < 1.0E-4, rank + " scale " + lion.getScale());
            helper.assertTrue(Math.abs(lion.maxUpStep() - AshmaneRules.stepHeight(rank)) < 1.0E-4, rank + " step");
            helper.assertTrue(EnemyLevel.of(lion) == rank.number(), rank + " level");
            helper.assertTrue(lion.maneLevel() == 3, rank + " starts with a full mane");
            lion.discard();
        }
        AshmaneLionEntity grizzled = lion(helper, MIDDLE, BeastRank.ELDER, false);
        grizzled.setAge(BeastAge.GRIZZLED, true);
        helper.assertTrue(Math.abs(grizzled.getMaxHealth() - AshmaneRules.maxHealth(BeastRank.ELDER, BeastAge.GRIZZLED)) < 1.0E-3,
                "a Grizzled lion's health: " + grizzled.getMaxHealth());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "lion_2")
    public static void theManeResistsFireUntilSpentAndWaterHalvesIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AshmaneLionEntity lion = lion(helper, MIDDLE, BeastRank.ELDER, false);
        float fire = hurt(lion, level.damageSources().inFire(), 10.0F);
        helper.assertTrue(Math.abs(fire - 5.0F) < 1.0E-3, "an Elder takes half of fire: " + fire);
        Husk caster = husk(helper, lion.position().add(0, 0, 3));
        float before = lion.getHealth();
        lion.invulnerableTime = 0;
        MagicDamageService.hurt(lion, level.damageSources().indirectMagic(caster, caster), 10.0F, MagicContent.RIP_CURRENT.id());
        float water = before - lion.getHealth();
        helper.assertTrue(Math.abs(water - 15.0F) < 1.0E-3, "water bites: " + water);
        helper.assertTrue(Math.abs(lion.mane().value() - Mane.MAX * 0.5) < 1.0E-6, "and halves the mane: " + lion.mane().value());
        lion.setMane(0.0);
        float spent = hurt(lion, level.damageSources().inFire(), 10.0F);
        helper.assertTrue(Math.abs(spent - 10.0F) < 1.0E-3, "a spent mane resists nothing: " + spent);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "lion_3")
    public static void theApexIsFireAndBurnsWhatIsNearIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AshmaneLionEntity apex = lion(helper, MIDDLE, BeastRank.APEX, true);
        helper.assertTrue(apex.fireImmune(), "an Apex is immune to fire");
        float before = apex.getHealth();
        apex.invulnerableTime = 0;
        apex.hurt(level.damageSources().inFire(), 30.0F);
        helper.assertTrue(apex.getHealth() == before, "fire does nothing to it");
        Husk near = husk(helper, apex.position().add(0, 0, 4));
        apex.fixQuarry(near);
        helper.succeedWhen(() -> {
            helper.assertTrue(near.isOnFire(), "its heat field sets the husk alight");
            apex.discard();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "lion_4")
    public static void theAncientFeedsOnAFireSpell(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AshmaneLionEntity lion = lion(helper, MIDDLE, BeastRank.ANCIENT, false);
        lion.setMane(4.0);
        Husk caster = husk(helper, lion.position().add(0, 0, 3));
        float before = lion.getHealth();
        lion.invulnerableTime = 0;
        MagicDamageService.hurt(lion, level.damageSources().indirectMagic(caster, caster), 10.0F, MagicContent.WILDFIRE.id());
        helper.assertTrue(lion.getHealth() == before, "a fire spell does it no harm: " + (before - lion.getHealth()));
        helper.assertTrue(Math.abs(lion.mane().value() - 7.0) < 1.0E-6, "and feeds its mane: " + lion.mane().value());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "lion_5")
    public static void aRoarSpendsTheManeAndSetsABodyAlight(GameTestHelper helper) {
        AshmaneLionEntity lion = lion(helper, new BlockPos(2, 2, 1), BeastRank.DIRE, true);
        Husk front = husk(helper, lion.position().add(0, 0, 3));
        lion.fixQuarry(front);
        lion.force("roar", front);
        helper.runAfterDelay(AshmaneRules.ROAR_UNTIL + 2, () -> {
            helper.assertTrue(front.isOnFire(), "the cone set the husk alight");
            // Twelve, less a roar's four, plus the body it set alight.
            helper.assertTrue(Math.abs(lion.mane().value() - (Mane.MAX - Mane.ROAR_COST + Mane.BURN_GAIN)) < 1.0E-6,
                    "the roar spent the mane and the burn fed it: " + lion.mane().value());
            helper.assertFalse(lion.mane().canRoar(lion.tickCount), "it cannot roar again straight away");
            lion.discard();
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "lion_6")
    public static void aLeapLeavesBurningGroundAtBothEnds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(MIDDLE);
        BeastTestChunks.hold(level, origin);
        AshmaneLionEntity lion = lion(helper, MIDDLE, BeastRank.ELDER, false);
        Husk quarry = husk(helper, lion.position().add(0, 0, 8));
        lion.fixQuarry(quarry);
        helper.startSequence()
                .thenWaitUntil(() -> BeastTestChunks.ready(helper, origin, 16))
                .thenExecute(() -> {
                    lion.setNoAi(false);
                    lion.force("leap", quarry);
                })
                .thenIdle(AshmaneRules.LEAP_WINDUP + AshmaneRules.LEAP_LAND + 3)
                .thenExecute(() -> {
                    AABB around = lion.getBoundingBox().inflate(16);
                    List<LionFireEntity> patches = level.getEntitiesOfClass(LionFireEntity.class, around, f -> f.kind() == LionFireEntity.Kind.PATCH);
                    helper.assertTrue(patches.size() == 2, "a patch where it left and one where it landed: " + patches.size());
                    helper.assertTrue(lion.distanceTo(quarry) < 6.0, "it landed at its quarry: " + lion.distanceTo(quarry));
                    patches.forEach(LionFireEntity::discard);
                    lion.discard();
                    quarry.discard();
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 500, batch = "lion_7")
    public static void theSunRoarBurnsInFrontAndSparesTheGapBehind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(MIDDLE);
        BeastTestChunks.hold(level, origin);
        AshmaneLionEntity apex = lion(helper, MIDDLE, BeastRank.APEX, false);
        Husk front = husk(helper, apex.position().add(0, 0, 10));
        Husk behind = husk(helper, apex.position().add(0, 0, -10));
        apex.fixQuarry(front);
        helper.startSequence()
                .thenWaitUntil(() -> BeastTestChunks.ready(helper, origin, 24))
                .thenExecute(() -> {
                    apex.setNoAi(false);
                    apex.force("sun", front);
                })
                .thenIdle(AshmaneRules.SUN_RING + 2)
                .thenExecute(() -> helper.assertTrue(apex.mane().value() < 1.0E-6, "the Sun Roar spent the whole mane: " + apex.mane().value()))
                // The ring closes past ten blocks well inside 45 ticks.
                .thenIdle(43)
                .thenExecute(() -> {
                    helper.assertTrue(SunRing.radius(45) < 10.0, "the ring has passed ten blocks");
                    helper.assertTrue(front.isOnFire(), "the ring burned the husk in front");
                    helper.assertFalse(behind.isOnFire(), "and spared the one in the gap behind");
                    level.getEntitiesOfClass(LionFireEntity.class, apex.getBoundingBox().inflate(24)).forEach(LionFireEntity::discard);
                    apex.discard();
                    front.discard();
                    behind.discard();
                })
                .thenSucceed();
    }
}

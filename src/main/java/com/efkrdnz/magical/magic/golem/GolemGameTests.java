package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.efkrdnz.magical.entity.golem.GolemEntity;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import com.efkrdnz.magical.magic.blast.MagicExplosionService;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What only a live level can say about a golem: that the counter wheel reaches its health through the
 * real damage path, that its stone takes the edge off a blow with no attribute, that it slams what
 * comes close and the slam lands, that its kind are spared by its blasts, that it goes up when it
 * dies, and that a soul golem drinks a death beside it. Each test is its own batch, because a golem's
 * blast does not know where its template ends.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class GolemGameTests {
    private static final float HIT = 4.0F;

    private GolemGameTests() {}

    private static GolemEntity golem(GameTestHelper helper, MagicAttribute attribute, int rank, BlockPos at, boolean ai) {
        ServerLevel level = helper.getLevel();
        GolemEntity golem = GolemEntity.make(level, attribute, rank, Vec3.atBottomCenterOf(helper.absolutePos(at)), 0.0F);
        golem.setNoAi(!ai);
        level.addFreshEntity(golem);
        return golem;
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "golem_1")
    public static void theCounterWheelReachesTheGolemsHealth(GameTestHelper helper) {
        // Magic with no skill behind it is Arcane: Arcane counters Spatial, is the Arcane golem's own,
        // and is nothing to a Fire golem. Magic ignores armour, so the factor is all there is.
        GolemEntity spatial = golem(helper, MagicAttribute.SPATIAL, 1, new BlockPos(0, 1, 0), false);
        GolemEntity arcane = golem(helper, MagicAttribute.ARCANE, 1, new BlockPos(2, 1, 2), false);
        GolemEntity fire = golem(helper, MagicAttribute.FIRE, 1, new BlockPos(4, 1, 4), false);
        ServerLevel level = helper.getLevel();
        for (GolemEntity golem : List.of(spatial, arcane, fire)) {
            golem.hurtServer(level, level.damageSources().magic(), HIT);
        }
        helper.runAfterDelay(1, () -> {
            expect(helper, spatial, HIT * GolemResistance.WEAK, "a Spatial golem takes Arcane as its weakness");
            expect(helper, arcane, HIT * GolemResistance.OWN, "an Arcane golem takes Arcane as its own");
            expect(helper, fire, HIT, "a Fire golem takes Arcane as it comes");
            helper.succeed();
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "golem_2")
    public static void theStoneTakesTheEdgeOffABlowWithNoAttribute(GameTestHelper helper) {
        GolemEntity primordial = golem(helper, MagicAttribute.PRIMORDIAL, 1, new BlockPos(0, 1, 0), false);
        GolemEntity blood = golem(helper, MagicAttribute.BLOOD, 1, new BlockPos(4, 1, 4), false);
        ServerLevel level = helper.getLevel();
        // Starving is no attribute and ignores armour, so it reads the stone and nothing else.
        primordial.hurtServer(level, level.damageSources().starve(), HIT);
        blood.hurtServer(level, level.damageSources().starve(), HIT);
        helper.runAfterDelay(1, () -> {
            expect(helper, primordial, HIT * GolemNature.of(MagicAttribute.PRIMORDIAL).physical(), "primordial stone turns most of a blow");
            expect(helper, blood, HIT * GolemNature.of(MagicAttribute.BLOOD).physical(), "a blood golem takes a blow whole");
            helper.succeed();
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 120, batch = "golem_3")
    public static void itSlamsWhatComesCloseAndTheSlamLands(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 1, 4));
        husk.setNoAi(true);
        GolemEntity golem = golem(helper, MagicAttribute.WATER, 1, new BlockPos(2, 1, 1), true);
        golem.setTarget(husk);
        float before = husk.getHealth();
        boolean[] reared = new boolean[1];
        helper.onEachTick(() -> {
            if (golem.slamLeft() > 0) {
                reared[0] = true;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(reared[0], "the golem must rear before it slams");
            helper.assertTrue(husk.getHealth() < before || !husk.isAlive(), "the slam must land on the husk");
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "golem_4")
    public static void aGolemsBlastSparesItsKind(GameTestHelper helper) {
        GolemEntity owner = golem(helper, MagicAttribute.SWORD, 1, new BlockPos(0, 1, 0), false);
        GolemEntity other = golem(helper, MagicAttribute.FIRE, 1, new BlockPos(3, 1, 3), false);
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(4, 1, 2));
        pig.setNoAi(true);
        float pigBefore = pig.getHealth();
        Vec3 centre = other.getBoundingBox().getCenter();
        MagicExplosionService.explode(helper.getLevel(), centre, new BlastSpec(MagicAttribute.SWORD, 12.0F, 3.0F, 0.0F, 1.0F), owner);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(other.getHealth() == other.getMaxHealth(), "another golem must be spared: " + other.getHealth());
            helper.assertTrue(pig.getHealth() < pigBefore, "anything else in the radius is not: " + pig.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "golem_5")
    public static void aGolemGoesUpWhenItDies(GameTestHelper helper) {
        // Water digs least of any attribute, so the crater stays inside the template.
        GolemEntity golem = golem(helper, MagicAttribute.WATER, 1, new BlockPos(2, 1, 2), false);
        ServerLevel level = helper.getLevel();
        golem.hurtServer(level, level.damageSources().magic(), 10000.0F);
        helper.runAfterDelay(1, () -> {
            AABB around = golem.getBoundingBox().inflate(4.0D);
            List<MagicExplosionEntity> blasts = level.getEntitiesOfClass(MagicExplosionEntity.class, around);
            helper.assertTrue(!blasts.isEmpty(), "a dead golem must go up");
            BlastSpec spec = blasts.get(0).spec();
            BlastSpec expected = GolemRank.of(1).death(MagicAttribute.WATER, true);
            helper.assertTrue(spec.attribute() == MagicAttribute.WATER, "in its own attribute");
            helper.assertTrue(spec.power() == expected.power() && spec.radius() == expected.radius(), "at its rank's size: " + spec);
            helper.succeed();
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "golem_6")
    public static void aSoulGolemDrinksADeathBesideIt(GameTestHelper helper) {
        GolemEntity soul = golem(helper, MagicAttribute.SOUL, 1, new BlockPos(0, 1, 0), false);
        ServerLevel level = helper.getLevel();
        soul.setHealth(soul.getMaxHealth() * 0.5F);
        float before = soul.getHealth();
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(4, 1, 4));
        pig.hurtServer(level, level.damageSources().genericKill(), 1000.0F);
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(soul.getHealth() > before, "a death beside a soul golem must mend it: " + before + " -> " + soul.getHealth());
            helper.succeed();
        });
    }

    private static void expect(GameTestHelper helper, GolemEntity golem, float taken, String what) {
        float lost = golem.getMaxHealth() - golem.getHealth();
        helper.assertTrue(Math.abs(lost - taken) < 0.01F, what + ": took " + lost + ", expected " + taken);
    }
}

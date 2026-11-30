package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.BlackFlameProjectileEntity;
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

    private static GolemEntity titan(GameTestHelper helper, List<MagicAttribute> attributes, int rank, BlockPos at) {
        ServerLevel level = helper.getLevel();
        GolemEntity titan = GolemEntity.titan(level, attributes, rank, Vec3.atBottomCenterOf(helper.absolutePos(at)), 0.0F);
        titan.setNoAi(true);
        level.addFreshEntity(titan);
        return titan;
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "golem_7")
    public static void aTitanIsTwoAttributesAndKnowsTheirFusions(GameTestHelper helper) {
        GolemEntity titan = titan(helper, List.of(MagicAttribute.FIRE, MagicAttribute.WATER), 6, new BlockPos(2, 1, 2));
        helper.assertTrue(titan.isTitan(), "a rank 6 golem is a titan");
        helper.assertTrue(titan.attributes().equals(List.of(MagicAttribute.FIRE, MagicAttribute.WATER)), "its attributes: " + titan.attributes());
        helper.assertTrue(titan.getMaxHealth() * GolemRank.of(6).fortitude() == GolemRank.of(6).health(), "its health: " + titan.getMaxHealth());
        helper.assertTrue(titan.book().contains(com.efkrdnz.magical.magic.MagicContent.SCALDING_GEYSER.id()),
                "a Fire and Water titan must know Scalding Geyser: " + titan.book());
        helper.succeed();
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 60, batch = "golem_8")
    public static void aFireAndDarkTitanThrowsBlackFlames(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(4, 1, 4));
        husk.setNoAi(true);
        GolemEntity titan = titan(helper, List.of(MagicAttribute.FIRE, MagicAttribute.DARK), 6, new BlockPos(0, 1, 0));
        titan.setTarget(husk);
        helper.assertTrue(titan.call("black_flames"), "a Fire and Dark titan must be able to call Black Flames");
        boolean[] thrown = new boolean[1];
        helper.onEachTick(() -> {
            AABB around = titan.getBoundingBox().inflate(16.0D);
            if (!helper.getLevel().getEntitiesOfClass(BlackFlameProjectileEntity.class, around).isEmpty()) {
                thrown[0] = true;
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(thrown[0], "no Black Flames were thrown"));
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "golem_9")
    public static void aFireAndWaterTitanCannotCallBlackFlames(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(4, 1, 4));
        husk.setNoAi(true);
        GolemEntity titan = titan(helper, List.of(MagicAttribute.FIRE, MagicAttribute.WATER), 6, new BlockPos(0, 1, 0));
        titan.setTarget(husk);
        helper.assertTrue(!titan.call("black_flames"), "Black Flames are Fire and Dark's alone");
        helper.assertTrue(titan.call("confluence"), "but every pair has a confluence");
        helper.succeed();
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 100, batch = "golem_10")
    public static void aSignatureLaysItsStrikes(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(4, 1, 4));
        husk.setNoAi(true);
        GolemEntity golem = golem(helper, MagicAttribute.WATER, 1, new BlockPos(0, 1, 0), false);
        golem.setTarget(husk);
        helper.assertTrue(golem.call("signature"), "a golem with a target can call its signature");
        int[] blasts = new int[1];
        helper.onEachTick(() -> {
            AABB around = golem.getBoundingBox().inflate(16.0D);
            blasts[0] = Math.max(blasts[0], helper.getLevel().getEntitiesOfClass(MagicExplosionEntity.class, around).size());
        });
        helper.succeedWhen(() -> helper.assertTrue(blasts[0] >= 2, "a Tidal Ring is several strikes, saw " + blasts[0]));
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "golem_11")
    public static void aTitanTakesTheMeanOfItsAttributes(GameTestHelper helper) {
        List<MagicAttribute> attributes = List.of(MagicAttribute.SPATIAL, MagicAttribute.FIRE);
        GolemEntity titan = titan(helper, attributes, 6, new BlockPos(2, 1, 2));
        ServerLevel level = helper.getLevel();
        titan.hurtServer(level, level.damageSources().magic(), HIT);
        helper.runAfterDelay(1, () -> {
            float lost = titan.getMaxHealth() - titan.getHealth();
            float expected = HIT * GolemResistance.factor(attributes, MagicAttribute.ARCANE) / GolemRank.of(6).fortitude();
            helper.assertTrue(Math.abs(lost - expected) < 0.01F, "took " + lost + ", expected " + expected);
            helper.succeed();
        });
    }

    private static void calm(GameTestHelper helper) {
        for (com.efkrdnz.magical.entity.apex.CycloneEntity storm
                : helper.getLevel().getEntities(com.efkrdnz.magical.registry.MagicalEntities.CYCLONE.get(), storm -> true)) {
            storm.discard();
        }
        com.efkrdnz.magical.magic.apex.ApexService.clear(helper.getLevel().getServer());
    }

    private static GolemEntity stormTitan(GameTestHelper helper, List<MagicAttribute> attributes, BlockPos at) {
        ServerLevel level = helper.getLevel();
        GolemEntity titan = GolemEntity.titan(level, attributes, 7, Vec3.atBottomCenterOf(helper.absolutePos(at)), 0.0F);
        titan.setNoAi(true);
        com.efkrdnz.magical.magic.apex.ApexService.terrainOverride(titan.getUUID(), com.efkrdnz.magical.magic.apex.ApexTerrainMode.COSMETIC);
        level.addFreshEntity(titan);
        return titan;
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 200, batch = "golem_12", skyAccess = true)
    public static void aPrimordialAndWindTitanRaisesTheCycloneOfItsThirdAttribute(GameTestHelper helper) {
        calm(helper);
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(4, 1, 4));
        husk.setNoAi(true);
        GolemEntity titan = stormTitan(helper, List.of(MagicAttribute.PRIMORDIAL, MagicAttribute.WIND, MagicAttribute.FIRE), new BlockPos(0, 1, 0));
        GolemEntity kin = golem(helper, MagicAttribute.WATER, 1, new BlockPos(4, 1, 0), false);
        titan.setTarget(husk);
        GolemEntity fireStone = stormTitan(helper, List.of(MagicAttribute.PRIMORDIAL, MagicAttribute.FIRE, MagicAttribute.DARK), new BlockPos(0, 1, 4));
        fireStone.setTarget(husk);
        helper.assertTrue(!fireStone.call("cyclone"), "without Wind a titan raises no storm");
        helper.assertTrue(titan.call("cyclone"), "a Primordial and Wind titan must be able to call the Cyclone");
        // the stage's chunks were only just held, so the titan starts ticking when they are: wait for
        // its storm rather than for a tick (a storm forms over 140, so it is still forming when seen)
        boolean[] done = new boolean[1];
        helper.onEachTick(() -> {
            com.efkrdnz.magical.entity.apex.CycloneEntity storm = titan.storm();
            if (done[0] || storm == null) {
                return;
            }
            done[0] = true;
            try {
                helper.assertTrue(storm.owner() == titan, "the storm must be the titan's");
                helper.assertTrue(storm.state().element() == com.efkrdnz.magical.magic.primordial.StormElement.EMBER
                        && storm.state().stacks() == GolemSpells.STORM_STACKS, "its third attribute, Fire, makes it Ember: " + storm.state());
                com.efkrdnz.magical.magic.apex.ApexCast cast = com.efkrdnz.magical.magic.apex.ApexService.cast(storm);
                helper.assertTrue(cast != null && cast.caster() == titan && cast.player() == null, "the cast is the titan's");
                helper.assertTrue(cast.terrain().mode() == com.efkrdnz.magical.magic.apex.ApexTerrainMode.COSMETIC, "the override reaches a creature's cast");
                List<net.minecraft.world.entity.LivingEntity> victims = cast.victims(storm.getBoundingBox().inflate(16.0D));
                helper.assertTrue(victims.contains(husk), "what it hunts is in the storm");
                helper.assertTrue(!victims.contains(kin) && !victims.contains(titan) && !victims.contains(fireStone), "its kind are spared");
                helper.assertTrue(!titan.call("cyclone"), "one storm at a time");
                helper.succeed();
            } finally {
                calm(helper);
            }
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "golem_13")
    public static void theWindRoundAWindGolemTurnsAnArrowAside(GameTestHelper helper) {
        GolemEntity golem = golem(helper, MagicAttribute.WIND, 1, new BlockPos(2, 1, 1), false);
        ServerLevel level = helper.getLevel();
        net.minecraft.world.entity.projectile.Arrow arrow = EntityType.ARROW.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        Vec3 from = helper.absoluteVec(new Vec3(2.5D, 2.2D, 4.5D));
        arrow.moveTo(from.x, from.y, from.z, 0.0F, 0.0F);
        arrow.setDeltaMovement(0.0D, 0.0D, -1.6D);
        level.addFreshEntity(arrow);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(golem.getHealth() == golem.getMaxHealth(), "an arrow landed on a wind golem: " + golem.getHealth()
                    + ", by " + (golem.getLastDamageSource() == null ? "nothing" : golem.getLastDamageSource().getMsgId()
                    + " direct " + golem.getLastDamageSource().getDirectEntity()) + ", arrow owner " + arrow.getOwner()
                    + ", deflects " + golem.nature().deflects() + ", arrow v " + arrow.getDeltaMovement());
            helper.assertTrue(arrow.getOwner() == golem, "the arrow it turned aside is the golem's now");
            helper.succeed();
        });
    }

    @GameTest(template = "unwaking_empty", timeoutTicks = 120, batch = "golem_14", skyAccess = true)
    public static void aTitanIsNotMovedByItsOwnStorm(GameTestHelper helper) {
        calm(helper);
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(4, 1, 4));
        husk.setNoAi(true);
        GolemEntity titan = stormTitan(helper, List.of(MagicAttribute.PRIMORDIAL, MagicAttribute.WIND, MagicAttribute.FIRE), new BlockPos(2, 1, 2));
        titan.setTarget(husk);
        Vec3 start = titan.position();
        helper.assertTrue(titan.call("cyclone"), "call");
        double[] worst = new double[1];
        boolean[] formed = new boolean[1];
        helper.onEachTick(() -> {
            com.efkrdnz.magical.entity.apex.CycloneEntity storm = titan.storm();
            if (storm != null && !formed[0]) {
                storm.formNow();
                formed[0] = true;
            }
            worst[0] = Math.max(worst[0], titan.position().distanceTo(start));
        });
        helper.runAfterDelay(100, () -> {
            com.efkrdnz.magical.entity.apex.CycloneEntity storm = titan.storm();
            String where = storm == null ? "no storm" : "storm at " + storm.position() + " phase " + storm.phase();
            calm(helper);
            helper.assertTrue(worst[0] < 0.5D, "a titan was moved by its own storm: " + worst[0] + " (" + where + ", start " + start + ", now " + titan.position() + ", husk moved " + husk.position() + ")");
            helper.succeed();
        });
    }

    private static void expect(GameTestHelper helper, GolemEntity golem, float taken, String what) {
        float lost = golem.getMaxHealth() - golem.getHealth();
        helper.assertTrue(Math.abs(lost - taken) < 0.01F, what + ": took " + lost + ", expected " + taken);
    }
}

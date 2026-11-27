package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.wolf.ThunderhornRules;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.kinesis.EnemyLevel;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Thunderhorn Wolf in a live level: what a rank sets, what its element and weakness do to a hit,
 * how far a hold reaches it, whose lightning goes through a ward, the Ancient's dodge, the chain, and
 * the rod. Each is its own batch; every wolf is spawned with no AI so nothing it decides by itself
 * moves a number under the test.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class ThunderhornWolfGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos MIDDLE = new BlockPos(2, 2, 2);

    private ThunderhornWolfGameTests() {
    }

    private static ThunderhornWolfEntity wolf(GameTestHelper helper, BlockPos at, BeastRank rank) {
        ServerLevel level = helper.getLevel();
        ThunderhornWolfEntity wolf = new ThunderhornWolfEntity(MagicalEntities.THUNDERHORN_WOLF.get(), level);
        Vec3 stand = GameTestPlayers.onFloor(helper, at);
        wolf.moveTo(stand.x, stand.y, stand.z, 0.0F, 0.0F);
        wolf.setNoAi(true);
        wolf.setRank(rank, true);
        level.addFreshEntity(wolf);
        return wolf;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "thunderhorn_1")
    public static void aRankSetsHealthSizeStepAndLevel(GameTestHelper helper) {
        for (BeastRank rank : BeastRank.values()) {
            ThunderhornWolfEntity wolf = wolf(helper, MIDDLE, rank);
            double scale = ThunderhornRules.scale(rank);
            helper.assertTrue(Math.abs(wolf.getMaxHealth() - ThunderhornRules.maxHealth(rank)) < 1.0E-4,
                    rank + " max health " + wolf.getMaxHealth());
            helper.assertTrue(wolf.getHealth() == wolf.getMaxHealth(), rank + " starts whole");
            helper.assertTrue(Math.abs(wolf.getScale() - scale) < 1.0E-4, rank + " scale " + wolf.getScale());
            helper.assertTrue(Math.abs(wolf.getBbHeight() - 1.6 * scale) < 1.0E-3, rank + " box grows with the scale: " + wolf.getBbHeight());
            helper.assertTrue(Math.abs(wolf.maxUpStep() - ThunderhornRules.stepHeight(rank)) < 1.0E-4, rank + " step " + wolf.maxUpStep());
            helper.assertTrue(EnemyLevel.of(wolf) == rank.number(), rank + " level " + EnemyLevel.of(wolf));
            helper.assertTrue(wolf.charges() == ThunderhornRules.hornLevels(rank), rank + " horns lit");
            helper.assertTrue(Math.abs(wolf.getAttributeValue(Attributes.ATTACK_DAMAGE)
                    - ThunderhornRules.hit(rank, ThunderhornRules.BITE_SHARE)) < 1.0E-4, rank + " bite");
            wolf.discard();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "thunderhorn_2")
    public static void itsElementIsResistedAndItsWeaknessBites(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ThunderhornWolfEntity elder = wolf(helper, MIDDLE, BeastRank.ELDER);
        float before = elder.getHealth();
        elder.hurt(level.damageSources().lightningBolt(), 10.0F);
        float lightning = before - elder.getHealth();
        helper.assertTrue(Math.abs(lightning - 5.0F) < 1.0E-3, "an Elder takes half of lightning: " + lightning);

        elder.invulnerableTime = 0;
        before = elder.getHealth();
        // Tectonic Verdict is kinetic and grounded: (1 + 1.5) / 2 of the hit.
        MagicDamageService.hurt(elder, level.damageSources().magic(), 10.0F, MagicContent.TECTONIC_VERDICT.id());
        float grounded = before - elder.getHealth();
        helper.assertTrue(Math.abs(grounded - 12.5F) < 1.0E-3, "a grounded spell bites: " + grounded);

        ThunderhornWolfEntity apex = wolf(helper, new BlockPos(2, 2, 4), BeastRank.APEX);
        apex.setCharges(0);
        before = apex.getHealth();
        apex.hurt(level.damageSources().lightningBolt(), 30.0F);
        apex.invulnerableTime = 0;
        apex.hurt(level.damageSources().inFire(), 30.0F);
        helper.assertTrue(apex.getHealth() == before, "an Apex is immune to lightning and fire: " + apex.getHealth());
        helper.assertTrue(apex.fireImmune(), "an Apex does not burn");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "thunderhorn_3")
    public static void aHoldShortensWithRankAndTheApexSitsThroughNone(GameTestHelper helper) {
        ThunderhornWolfEntity dire = wolf(helper, MIDDLE, BeastRank.DIRE);
        ThunderhornWolfEntity elder = wolf(helper, new BlockPos(0, 2, 2), BeastRank.ELDER);
        ThunderhornWolfEntity apex = wolf(helper, new BlockPos(4, 2, 2), BeastRank.APEX);
        for (ThunderhornWolfEntity wolf : new ThunderhornWolfEntity[]{dire, elder, apex}) {
            MagicStatusService.apply(wolf, MagicStatus.ROOTED, 200, null, null);
            MagicStatusService.apply(wolf, MagicStatus.REVEALED, 200, null, null);
        }
        int direRoot = MagicStatusService.remainingTicks(dire, MagicStatus.ROOTED);
        int elderRoot = MagicStatusService.remainingTicks(elder, MagicStatus.ROOTED);
        helper.assertTrue(direRoot > 190, "a Dire sits through the whole root: " + direRoot);
        helper.assertTrue(elderRoot > 90 && elderRoot <= 100, "an Elder sits through half: " + elderRoot);
        helper.assertFalse(MagicStatusService.has(apex, MagicStatus.ROOTED), "an Apex sits through no hold");
        helper.assertTrue(MagicStatusService.has(apex, MagicStatus.REVEALED), "what is not a hold is untouched");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "thunderhorn_4")
    public static void onlyAnApexsLightningGoesThroughAWard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ThunderhornWolfEntity apex = wolf(helper, MIDDLE, BeastRank.APEX);
        ThunderhornWolfEntity ancient = wolf(helper, new BlockPos(0, 2, 2), BeastRank.ANCIENT);
        helper.assertTrue(Apex.piercesProtection(BeastDamageTypes.lightning(level, null, apex)), "an Apex's lightning pierces");
        helper.assertFalse(Apex.piercesProtection(BeastDamageTypes.lightning(level, null, ancient)), "an Ancient's does not");
        helper.assertFalse(Apex.piercesProtection(level.damageSources().mobAttack(apex)), "an Apex's bite does not");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "thunderhorn_5")
    public static void anAncientDodgesASpellOnceAndSpendsAHorn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ThunderhornWolfEntity ancient = wolf(helper, MIDDLE, BeastRank.ANCIENT);
        // The frame round a 5x5 template has walls and a step where a sidestep lands, and the
        // footing check (rightly) refuses them: give the wolf a level lane to either side.
        BlockPos feet = ancient.blockPosition();
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setBlockAndUpdate(feet.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 3; dy++) {
                    level.setBlockAndUpdate(feet.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        Husk caster = husk(helper, new BlockPos(2, 2, 6));
        int horns = ancient.charges();
        Vec3 before = ancient.position();
        float health = ancient.getHealth();
        ancient.hurt(level.damageSources().indirectMagic(caster, caster), 10.0F);
        helper.assertTrue(ancient.getHealth() == health, "the first spell finds it aside: " + ancient.getHealth());
        double moved = ancient.position().distanceTo(before);
        helper.assertTrue(moved > 3.0, "it stepped about four blocks: " + moved);
        helper.assertTrue(ancient.charges() == horns - 1, "the dodge spent a horn: " + ancient.charges());
        ancient.invulnerableTime = 0;
        ancient.hurt(level.damageSources().indirectMagic(caster, caster), 10.0F);
        helper.assertTrue(ancient.getHealth() < health, "an Ancient dodges once every three seconds");
        ancient.invulnerableTime = 0;
        health = ancient.getHealth();
        ancient.hurt(level.damageSources().magic(), 2.0F);
        helper.assertTrue(ancient.getHealth() < health, "poison is magic nobody aimed: no dodge");
        ancient.invulnerableTime = 0;
        health = ancient.getHealth();
        ancient.hurt(level.damageSources().mobAttack(ancient), 4.0F);
        helper.assertTrue(ancient.getHealth() < health, "a blow is not a spell");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "thunderhorn_6")
    public static void anAncientsStrikeChainsAndSparesItsPack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ThunderhornWolfEntity ancient = wolf(helper, new BlockPos(0, 2, 0), BeastRank.ANCIENT);
        ThunderhornWolfEntity packmate = wolf(helper, new BlockPos(4, 2, 4), BeastRank.FERAL);
        Husk first = husk(helper, new BlockPos(2, 2, 2));
        Husk second = husk(helper, new BlockPos(2, 2, 5));
        Husk third = husk(helper, new BlockPos(2, 2, 8));
        float packHealth = packmate.getHealth();
        ancient.strikeAt(level, first.position());
        helper.assertTrue(first.getHealth() < first.getMaxHealth(), "the strike lands on the first husk");
        helper.assertTrue(second.getHealth() < second.getMaxHealth(), "the chain jumps to the second");
        helper.assertTrue(third.getHealth() < third.getMaxHealth(), "and on to the third");
        helper.assertTrue(packmate.getHealth() == packHealth, "no wolf is hurt by a wolf's lightning");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "thunderhorn_7")
    public static void aRodDrawsTheStrikeAndOnlyAnAncientMeltsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean griefing = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(true, level.getServer());
        try {
            BlockPos rod = new BlockPos(4, 2, 4);
            helper.setBlock(rod, Blocks.LIGHTNING_ROD);
            Husk spared = husk(helper, new BlockPos(0, 2, 0));
            ThunderhornWolfEntity elder = wolf(helper, new BlockPos(0, 2, 4), BeastRank.ELDER);
            elder.strikeAt(level, spared.position());
            helper.assertTrue(spared.getHealth() == spared.getMaxHealth(), "the rod drew the strike off the husk");
            helper.assertBlockPresent(Blocks.LIGHTNING_ROD, rod);
            ThunderhornWolfEntity ancient = wolf(helper, new BlockPos(4, 2, 0), BeastRank.ANCIENT);
            ancient.strikeAt(level, spared.position());
            helper.assertBlockNotPresent(Blocks.LIGHTNING_ROD, rod);
        } finally {
            level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(griefing, level.getServer());
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "thunderhorn_8")
    public static void darkHornsRelight(GameTestHelper helper) {
        ThunderhornWolfEntity feral = wolf(helper, MIDDLE, BeastRank.FERAL);
        feral.setNoAi(false);
        feral.setCharges(0);
        helper.runAfterDelay(ThunderhornRules.relightTicks(BeastRank.FERAL) + 5, () -> {
            helper.assertTrue(feral.charges() == 1, "one level relights after the clock: " + feral.charges());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "thunderhorn_9")
    public static void anApexStreaksAcrossTheGroundAndSpendsNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ThunderhornWolfEntity apex = wolf(helper, MIDDLE, BeastRank.APEX);
        BlockPos feet = apex.blockPosition();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 16; dz++) {
                level.setBlockAndUpdate(feet.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 4; dy++) {
                    level.setBlockAndUpdate(feet.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        int horns = apex.charges();
        Vec3 start = apex.position();
        helper.assertTrue(apex.streakToward(level, start.add(0, 0, 30)), "an Apex with lit horns streaks");
        double moved = apex.position().distanceTo(start);
        helper.assertTrue(moved > 11.0 && moved <= ThunderhornRules.streak(BeastRank.APEX) + 1.0E-3,
                "as far as its rank runs and no further: " + moved);
        helper.assertTrue(apex.charges() == horns, "a streak spends no horn");
        long streaks = level.getEntitiesOfClass(ThunderArcEntity.class, apex.getBoundingBox().inflate(16),
                arc -> arc.kind() == ThunderArcEntity.Kind.STREAK).size();
        helper.assertTrue(streaks >= 3, "every leg leaves a streak: " + streaks);
        helper.assertTrue(apex.liveTrails() == 0, "a streak is not a trail the Overcharge detonates");

        ThunderhornWolfEntity dark = wolf(helper, new BlockPos(0, 2, 2), BeastRank.APEX);
        dark.setCharges(0);
        helper.assertFalse(dark.streakToward(level, dark.position().add(0, 0, 10)), "dark horns, and it runs like a wolf");
        ThunderhornWolfEntity dire = wolf(helper, new BlockPos(4, 2, 2), BeastRank.DIRE);
        helper.assertFalse(dire.streakToward(level, dire.position().add(0, 0, 10)), "a Dire does not streak");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "thunderhorn_10")
    public static void anAgeTradesBodyForRuleAndIsSavedByName(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (com.efkrdnz.magical.beast.BeastAge age : com.efkrdnz.magical.beast.BeastAge.values()) {
            ThunderhornWolfEntity elder = wolf(helper, MIDDLE, BeastRank.ELDER);
            elder.setAge(age, true);
            helper.assertTrue(Math.abs(elder.getMaxHealth() - ThunderhornRules.maxHealth(BeastRank.ELDER, age)) < 1.0E-3,
                    age + " health " + elder.getMaxHealth());
            helper.assertTrue(elder.getHealth() == elder.getMaxHealth(), age + " starts whole");
            helper.assertTrue(Math.abs(elder.getScale() - ThunderhornRules.scale(BeastRank.ELDER, age)) < 1.0E-4, age + " scale");
            helper.assertTrue(Math.abs(elder.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)
                    - ThunderhornRules.speed(BeastRank.ELDER, age)) < 1.0E-6, age + " speed");
            helper.assertTrue(EnemyLevel.of(elder) == BeastRank.ELDER.number(), "an age never moves the level");

            net.minecraft.nbt.CompoundTag saved = elder.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            ThunderhornWolfEntity loaded = new ThunderhornWolfEntity(MagicalEntities.THUNDERHORN_WOLF.get(), level);
            loaded.load(saved);
            helper.assertTrue(loaded.beastAge() == age && loaded.beastRank() == BeastRank.ELDER, age + " survives a save");
            // The words depend on the server's language table; what must hold is that an age's name
            // is the Prime's with a word in front.
            String name = elder.getName().getString();
            ThunderhornWolfEntity prime = wolf(helper, MIDDLE, BeastRank.ELDER);
            String primeName = prime.getName().getString();
            prime.discard();
            helper.assertTrue(age == com.efkrdnz.magical.beast.BeastAge.PRIME
                    ? name.equals(primeName) : name.endsWith(primeName) && name.length() > primeName.length() + 1,
                    "name: " + name + " against " + primeName);
            elder.discard();
        }

        // a wolf saved before ages loads as a Prime, and a summon names its age
        ThunderhornWolfEntity old = new ThunderhornWolfEntity(MagicalEntities.THUNDERHORN_WOLF.get(), level);
        net.minecraft.nbt.CompoundTag summon = new net.minecraft.nbt.CompoundTag();
        summon.putInt("Rank", 3);
        old.load(summon);
        helper.assertTrue(old.beastAge() == com.efkrdnz.magical.beast.BeastAge.PRIME, "no Age is a Prime");
        summon.putString("Age", "grizzled");
        ThunderhornWolfEntity summoned = new ThunderhornWolfEntity(MagicalEntities.THUNDERHORN_WOLF.get(), level);
        summoned.load(summon);
        helper.assertTrue(summoned.beastAge() == com.efkrdnz.magical.beast.BeastAge.GRIZZLED
                && summoned.getHealth() == summoned.getMaxHealth()
                && Math.abs(summoned.getMaxHealth() - ThunderhornRules.maxHealth(BeastRank.ELDER, com.efkrdnz.magical.beast.BeastAge.GRIZZLED)) < 1.0E-3,
                "a summon with {Rank:3,Age:\"grizzled\"} is a whole Grizzled Elder: " + summoned.getHealth() + "/" + summoned.getMaxHealth());

        // aging a hurt wolf keeps how hurt it is
        ThunderhornWolfEntity hurt = wolf(helper, MIDDLE, BeastRank.ELDER);
        hurt.setHealth(hurt.getMaxHealth() * 0.5F);
        hurt.setAge(com.efkrdnz.magical.beast.BeastAge.GRIZZLED, false);
        helper.assertTrue(Math.abs(hurt.getHealth() / hurt.getMaxHealth() - 0.5F) < 1.0E-3, "a hurt wolf stays half hurt");
        helper.succeed();
    }

    private static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = new Husk(EntityType.HUSK, helper.getLevel());
        Vec3 stand = GameTestPlayers.onFloor(helper, at);
        husk.moveTo(stand.x, stand.y, stand.z, 0.0F, 0.0F);
        husk.setNoAi(true);
        helper.getLevel().addFreshEntity(husk);
        return husk;
    }
}

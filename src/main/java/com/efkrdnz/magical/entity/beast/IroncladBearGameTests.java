package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.bear.IroncladRules;
import com.efkrdnz.magical.beast.bear.PlateArmour;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.kinesis.EnemyLevel;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Ironclad Bear in a live level: what a rank sets, the back that stops magic, the flank that turns
 * light hits away until three heavy blows take it off, heat then chill, the apex going through, the
 * Ancient keeping magic and giving it back on its ring, nothing pushing it on all fours, a charge into
 * a wall taking the Elder's head plate, and the Ironfall's plates landing before the bear does. Each
 * is its own batch. The bear faces south (yaw 0); its back is north, its left east.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class IroncladBearGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos MIDDLE = new BlockPos(2, 2, 2);

    private IroncladBearGameTests() {
    }

    private static IroncladBearEntity bear(GameTestHelper helper, BlockPos at, BeastRank rank, boolean ai) {
        ServerLevel level = helper.getLevel();
        IroncladBearEntity bear = new IroncladBearEntity(MagicalEntities.IRONCLAD_BEAR.get(), level);
        Vec3 stand = GameTestPlayers.onFloor(helper, at);
        bear.moveTo(stand.x, stand.y, stand.z, 0.0F, 0.0F);
        bear.setYBodyRot(0.0F);
        bear.setYHeadRot(0.0F);
        bear.setNoAi(!ai);
        bear.setRank(rank, true);
        level.addFreshEntity(bear);
        return bear;
    }

    /** A husk standing still where a hit comes from, which the bear will not wander off after. */
    private static Husk husk(GameTestHelper helper, Vec3 at) {
        Husk husk = EntityType.HUSK.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED);
        husk.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.setInvulnerable(true);
        helper.getLevel().addFreshEntity(husk);
        return husk;
    }

    /** A point on a side of the bear: north is its back, east its left, south its head. */
    private static Vec3 side(IroncladBearEntity bear, double dx, double dz) {
        double reach = bear.getBbWidth() * 0.5 + 1.0;
        return bear.position().add(dx * reach, 0.2, dz * reach);
    }

    private static float hurt(IroncladBearEntity bear, DamageSource source, float amount) {
        float before = bear.getHealth();
        bear.invulnerableTime = 0;
        bear.hurt(source, amount);
        return before - bear.getHealth();
    }

    private static float hurtBySkill(IroncladBearEntity bear, DamageSource source, float amount, net.minecraft.resources.ResourceLocation skill) {
        float before = bear.getHealth();
        bear.invulnerableTime = 0;
        MagicDamageService.hurt(bear, source, amount, skill);
        return before - bear.getHealth();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "ironclad_1")
    public static void aRankSetsHealthSizeStepAndLevel(GameTestHelper helper) {
        for (BeastRank rank : BeastRank.values()) {
            IroncladBearEntity bear = bear(helper, MIDDLE, rank, false);
            double scale = IroncladRules.scale(rank);
            helper.assertTrue(Math.abs(bear.getMaxHealth() - IroncladRules.maxHealth(rank)) < 1.0E-4, rank + " max health " + bear.getMaxHealth());
            helper.assertTrue(Math.abs(bear.getScale() - scale) < 1.0E-4, rank + " scale " + bear.getScale());
            helper.assertTrue(Math.abs(bear.getBbHeight() - 1.9 * scale) < 1.0E-3, rank + " box grows: " + bear.getBbHeight());
            helper.assertTrue(Math.abs(bear.maxUpStep() - IroncladRules.stepHeight(rank)) < 1.0E-4, rank + " step " + bear.maxUpStep());
            helper.assertTrue(EnemyLevel.of(bear) == rank.number(), rank + " level");
            for (PlateArmour.Zone zone : PlateArmour.Zone.values()) {
                helper.assertTrue(PlateArmour.shows(bear.plates(), zone, rank) == PlateArmour.covers(zone, rank), rank + " " + zone + " plate");
            }
            bear.discard();
        }
        IroncladBearEntity grizzled = bear(helper, MIDDLE, BeastRank.ELDER, false);
        grizzled.setAge(BeastAge.GRIZZLED, true);
        helper.assertTrue(Math.abs(grizzled.getMaxHealth() - IroncladRules.maxHealth(BeastRank.ELDER, BeastAge.GRIZZLED)) < 1.0E-3,
                "a Grizzled bear keeps more hide: " + grizzled.getMaxHealth());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "ironclad_2")
    public static void magicDoesNothingToTheBackAndTheApexGoesThrough(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        IroncladBearEntity bear = bear(helper, MIDDLE, BeastRank.FERAL, false);
        Husk behind = husk(helper, side(bear, 0, -1));
        float magic = hurt(bear, level.damageSources().indirectMagic(behind, behind), 10.0F);
        helper.assertTrue(magic == 0.0F, "magic on the back does nothing: " + magic);
        float blow = hurt(bear, level.damageSources().mobAttack(behind), 10.0F);
        helper.assertTrue(Math.abs(blow - 5.0F) < 1.0E-3, "a blow on the back lands at half: " + blow);
        Husk front = husk(helper, side(bear, 0, 1));
        float bare = hurt(bear, level.damageSources().indirectMagic(front, front), 10.0F);
        helper.assertTrue(Math.abs(bare - 10.0F) < 1.0E-3, "a Feral's front is just bear: " + bare);
        float apex = hurtBySkill(bear, level.damageSources().indirectMagic(behind, behind), 10.0F, MagicContent.EVENT_HORIZON.id());
        helper.assertTrue(apex > 9.0F, "apex magic goes through the back plate: " + apex);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "ironclad_3")
    public static void aFlankTurnsLightHitsUntilThreeHeavyBlowsTakeItOff(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        IroncladBearEntity bear = bear(helper, MIDDLE, BeastRank.DIRE, false);
        Husk left = husk(helper, side(bear, 1, 0));
        DamageSource blow = level.damageSources().mobAttack(left);
        helper.assertTrue(bear.zoneOf(left.position()) == PlateArmour.Zone.LEFT, "east of a bear facing south is its left: " + bear.zoneOf(left.position()));
        helper.startSequence()
                .thenExecute(() -> {
                    helper.assertTrue(hurt(bear, blow, 4.0F) == 0.0F, "a light hit bounces off a flank");
                    helper.assertTrue(Math.abs(hurt(bear, blow, 8.0F) - 4.0F) < 1.0E-3, "a heavy blow goes through at half");
                })
                .thenIdle(PlateArmour.CRACK_GAP + 1)
                .thenExecute(() -> hurt(bear, blow, 8.0F))
                .thenIdle(PlateArmour.CRACK_GAP + 1)
                .thenExecute(() -> {
                    hurt(bear, blow, 8.0F);
                    helper.assertTrue(bear.armour().broken(PlateArmour.Zone.LEFT), "three heavy blows crack it off");
                    helper.assertFalse(PlateArmour.shows(bear.plates(), PlateArmour.Zone.LEFT, BeastRank.DIRE), "and it is gone from the body");
                    float bare = hurt(bear, blow, 4.0F);
                    helper.assertTrue(Math.abs(bare - 4.0F) < 1.0E-3, "the flank is just bear now: " + bare);
                    helper.assertTrue(bear.armour().plated(PlateArmour.Zone.RIGHT, BeastRank.DIRE), "the other flank is untouched");
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "ironclad_4")
    public static void heatThenChillShattersAPlate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        IroncladBearEntity bear = bear(helper, MIDDLE, BeastRank.ELDER, false);
        Husk behind = husk(helper, side(bear, 0, -1));
        DamageSource spell = level.damageSources().indirectMagic(behind, behind);
        float heat = hurtBySkill(bear, spell, 10.0F, MagicContent.WILDFIRE.id());
        helper.assertTrue(heat == 0.0F, "fire on the back is still magic on the back: " + heat);
        helper.assertTrue(bear.armour().hot(PlateArmour.Zone.BACK, bear.tickCount), "but the plate is hot");
        float cold = hurtBySkill(bear, spell, 10.0F, MagicContent.RIME_SNAP.id());
        helper.assertTrue(bear.armour().broken(PlateArmour.Zone.BACK), "a hot plate chilled shatters");
        helper.assertTrue(cold > 9.0F, "and the cold goes through whole: " + cold);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "ironclad_5")
    public static void theAncientKeepsMagicAndGivesItBackOnItsRing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        IroncladBearEntity bear = bear(helper, MIDDLE, BeastRank.ANCIENT, true);
        Husk behind = husk(helper, side(bear, 0, -1));
        float magic = hurt(bear, level.damageSources().indirectMagic(behind, behind), 30.0F);
        helper.assertTrue(magic == 0.0F, "the back stops it: " + magic);
        helper.assertTrue(Math.abs(bear.armour().stored() - 30.0) < 1.0E-3, "and keeps it: " + bear.armour().stored());
        helper.assertTrue(bear.storedShare() > 0.0F, "the seams light with it");
        Husk front = husk(helper, side(bear, 0, 1));
        bear.fixQuarry(front);
        bear.force("slam", front);
        helper.runAfterDelay(IroncladRules.SLAM_AT + 2, () -> {
            AABB around = bear.getBoundingBox().inflate(6);
            boolean charged = !helper.getLevel().getEntitiesOfClass(StoneRingEntity.class, around, StoneRingEntity::charged).isEmpty();
            helper.assertTrue(charged, "the slam throws a charged ring");
            helper.assertTrue(bear.armour().stored() == 0.0, "and the back is empty");
            bear.discard();
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "ironclad_6")
    public static void onAllFoursNothingPushesIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        IroncladBearEntity bear = bear(helper, MIDDLE, BeastRank.DIRE, false);
        bear.setDeltaMovement(Vec3.ZERO);
        bear.push(2.0, 1.0, 0.0);
        bear.knockback(3.0, 1.0, 0.0);
        Vec3 v = bear.getDeltaMovement();
        helper.assertTrue(Math.abs(v.x) < 1.0E-6 && Math.abs(v.z) < 1.0E-6 && v.y <= 0.0, "nothing moves it: " + v);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "ironclad_7")
    public static void aChargeIntoAWallTakesTheElderHeadPlate(GameTestHelper helper) {
        IroncladBearEntity bear = bear(helper, new BlockPos(2, 2, 1), BeastRank.ELDER, true);
        for (int x = -1; x <= 5; x++) {
            for (int y = 2; y <= 5; y++) {
                helper.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
            }
        }
        Husk beyond = husk(helper, helper.absoluteVec(new Vec3(2.5, 2.0, 7.5)));
        bear.fixQuarry(beyond);
        bear.force("charge", beyond);
        helper.succeedWhen(() -> {
            helper.assertTrue(bear.armour().broken(PlateArmour.Zone.HEAD), "the head plate cracked on the wall");
            bear.discard();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "ironclad_8")
    public static void everyPlateLandsBeforeTheIronfallDoes(GameTestHelper helper) {
        // The plates fall round a landing nine blocks out, past the template's own chunk: keep the
        // chunks round it ticking, or they hang where they were thrown.
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(MIDDLE);
        java.util.List<net.minecraft.world.level.ChunkPos> forced = new java.util.ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos((origin.getX() >> 4) + dx, (origin.getZ() >> 4) + dz);
                if (level.setChunkForced(chunk.x, chunk.z, true)) {
                    forced.add(chunk);
                }
            }
        }
        IroncladBearEntity bear = bear(helper, MIDDLE, BeastRank.APEX, true);
        Husk quarry = husk(helper, bear.position().add(0, 0, 9));
        bear.fixQuarry(quarry);
        helper.runAfterDelay(5, () -> bear.force("ironfall", quarry));
        helper.runAfterDelay(5 + IroncladRules.IRONFALL_PLATES_LAND + 2, () -> {
            AABB around = quarry.getBoundingBox().inflate(12);
            var plates = helper.getLevel().getEntitiesOfClass(IronPlateEntity.class, around);
            helper.assertTrue(plates.size() == IronPlateEntity.PLATES.length, "every plate is out: " + plates.size());
            for (IronPlateEntity plate : plates) {
                helper.assertTrue(Math.abs(plate.getY() - quarry.getY()) < 1.0, "a plate is down: " + plate.getY() + " vs " + quarry.getY());
            }
            helper.assertTrue(bear.getY() > quarry.getY() + 1.0, "while the bear is still in the air: " + bear.getY());
            helper.assertFalse(bear.armour().plated(PlateArmour.Zone.BACK, BeastRank.APEX), "its back is bare while they are away");
            plates.forEach(IronPlateEntity::discard);
            bear.discard();
            quarry.discard();
            forced.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
            helper.succeed();
        });
    }
}

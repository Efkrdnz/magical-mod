package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.bear.IroncladRules;
import com.efkrdnz.magical.beast.lion.AshmaneRules;
import com.efkrdnz.magical.beast.wolf.ThunderhornRules;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * The arena and the beasts' showpieces in a live level: two sides hurt each other and never their
 * own, the wolf's Bolt Lance runs through its quarry and comes out a wolf on the far side (and the
 * Ancient's comes back), Skyfall comes down on its quarry from the sky, the bear's Fault Line throws
 * up what it runs under, and the lion's Blaze Rush sets alight what it runs through. Each is its own
 * batch; the moves that run past the template's chunk wait for the ground round them first.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class BeastShowpieceGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos MIDDLE = new BlockPos(2, 2, 2);

    private BeastShowpieceGameTests() {
    }

    private static <T extends Mob> T stand(GameTestHelper helper, T mob, Vec3 at) {
        mob.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        mob.setYBodyRot(0.0F);
        mob.setYHeadRot(0.0F);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static ThunderhornWolfEntity wolf(GameTestHelper helper, Vec3 at, BeastRank rank) {
        ThunderhornWolfEntity wolf = new ThunderhornWolfEntity(MagicalEntities.THUNDERHORN_WOLF.get(), helper.getLevel());
        wolf.setNoAi(true);
        wolf.setRank(rank, true);
        return stand(helper, wolf, at);
    }

    /** A husk that stands still and has health enough to take every hit and say so. */
    private static Husk husk(GameTestHelper helper, Vec3 at) {
        Husk husk = EntityType.HUSK.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        husk.setHealth(1000.0F);
        return stand(helper, husk, at);
    }

    private static void sweep(ServerLevel level, Vec3 around, Entity... keep) {
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(around, around).inflate(40);
        for (Class<? extends Entity> type : List.of(ThunderArcEntity.class, FaultLineEntity.class, LionFireEntity.class)) {
            level.getEntitiesOfClass(type, box).forEach(Entity::discard);
        }
        for (Entity entity : keep) {
            entity.discard();
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "showpiece_1")
    public static void twoSidesHurtEachOtherAndNeverTheirOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 floor = GameTestPlayers.onFloor(helper, MIDDLE);
        ThunderhornWolfEntity red = wolf(helper, floor, BeastRank.FERAL);
        ThunderhornWolfEntity friend = wolf(helper, floor.add(1.5, 0, 0), BeastRank.FERAL);
        ThunderhornWolfEntity blue = wolf(helper, floor.add(0, 0, 1.5), BeastRank.FERAL);
        helper.assertFalse(FloorBeasts.mayHurt(red, blue), "outside the arena no beast hurts another");
        BeastArena.join(level, red, BeastArena.RED);
        BeastArena.join(level, friend, BeastArena.RED);
        BeastArena.join(level, blue, BeastArena.BLUE);
        try {
            helper.assertTrue(BeastArena.foes(red, blue), "red and blue are foes");
            helper.assertTrue(FloorBeasts.mayHurt(red, blue), "across the arena a beast's spell lands");
            helper.assertFalse(FloorBeasts.mayHurt(red, friend), "but never on its own side");
            float before = blue.getHealth();
            ThunderhornWolfEntity.zap(level, red, null, blue, 5.0, true);
            helper.assertTrue(blue.getHealth() < before, "the red wolf's lightning hurt the blue one: " + blue.getHealth());
            float friendBefore = friend.getHealth();
            ThunderhornWolfEntity.zap(level, red, null, friend, 5.0, true);
            helper.assertTrue(friend.getHealth() == friendBefore, "and not the red one beside it");
        } finally {
            BeastArena.clear(level.getServer());
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "showpiece_2")
    public static void theLanceRunsThroughItsQuarryAndComesOutAWolf(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(MIDDLE);
        BeastTestChunks.hold(level, origin);
        BeastTestChunks.openUp(helper);
        ThunderhornWolfEntity wolf = wolf(helper, GameTestPlayers.onFloor(helper, new BlockPos(2, 2, 0)), BeastRank.DIRE);
        Husk quarry = husk(helper, wolf.position().add(0, 0, 3));
        wolf.fixQuarry(quarry);
        boolean[] wasBolt = new boolean[1];
        double[] furthest = {wolf.getZ()};
        helper.onEachTick(() -> {
            wasBolt[0] |= wolf.boltForm() == ThunderhornWolfEntity.BOLT_LANCE;
            furthest[0] = Math.max(furthest[0], wolf.getZ());
        });
        helper.startSequence()
                .thenWaitUntil(() -> BeastTestChunks.ready(helper, origin, 16))
                .thenExecute(() -> {
                    wolf.setNoAi(false);
                    wolf.force("lance", quarry);
                })
                .thenIdle(ThunderhornRules.LANCE_WINDUP + 16)
                .thenExecute(() -> {
                    helper.assertTrue(wasBolt[0], "it was its own lightning while it ran");
                    helper.assertTrue(quarry.getHealth() < quarry.getMaxHealth(), "the lance struck the husk: " + quarry.getHealth());
                    helper.assertTrue(wolf.boltForm() == 0, "and it is a wolf again");
                    helper.assertTrue(furthest[0] > quarry.getZ() + 1.0, "it came out the far side of what it ran through: "
                            + furthest[0] + " vs " + quarry.getZ());
                    sweep(level, wolf.position(), wolf, quarry);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "showpiece_3")
    public static void theAncientsLanceComesStraightBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(MIDDLE);
        BeastTestChunks.hold(level, origin);
        BeastTestChunks.openUp(helper);
        ThunderhornWolfEntity wolf = wolf(helper, GameTestPlayers.onFloor(helper, MIDDLE), BeastRank.ANCIENT);
        Husk quarry = husk(helper, wolf.position().add(0, 0, 6));
        wolf.fixQuarry(quarry);
        float[] afterFirst = new float[1];
        helper.startSequence()
                .thenWaitUntil(() -> BeastTestChunks.ready(helper, origin, 20))
                .thenExecute(() -> {
                    wolf.setNoAi(false);
                    wolf.force("lance", quarry);
                })
                .thenIdle(ThunderhornRules.LANCE_WINDUP + 5)
                .thenExecute(() -> afterFirst[0] = quarry.getHealth())
                .thenIdle(16)
                .thenExecute(() -> {
                    helper.assertTrue(quarry.getHealth() < afterFirst[0], "the second pass struck it again: "
                            + afterFirst[0] + " then " + quarry.getHealth());
                    helper.assertTrue(wolf.boltForm() == 0, "and it is a wolf again");
                    helper.assertTrue(wolf.getZ() < quarry.getZ(), "back on the side it began: " + wolf.getZ());
                    sweep(level, wolf.position(), wolf, quarry);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "showpiece_4")
    public static void skyfallComesDownOnItsQuarry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(MIDDLE);
        BeastTestChunks.hold(level, origin);
        BeastTestChunks.openUp(helper);
        // Both inside the plot: past its walls stand the next test's.
        ThunderhornWolfEntity wolf = wolf(helper, GameTestPlayers.onFloor(helper, new BlockPos(2, 2, 0)), BeastRank.ANCIENT);
        Husk quarry = husk(helper, wolf.position().add(0, 0, 4));
        wolf.fixQuarry(quarry);
        double ground = wolf.getY();
        helper.startSequence()
                .thenWaitUntil(() -> BeastTestChunks.ready(helper, origin, 16))
                .thenExecute(() -> {
                    wolf.setNoAi(false);
                    wolf.force("skyfall", quarry);
                })
                .thenIdle(ThunderhornRules.SKYFALL_WINDUP + 4)
                .thenExecute(() -> {
                    helper.assertTrue(wolf.boltForm() == ThunderhornWolfEntity.BOLT_SKY, "it hangs in the sky as lightning");
                    helper.assertTrue(wolf.getY() > ground + ThunderhornRules.SKYFALL_MIN_ROOM - 1, "up in the sky: " + wolf.getY());
                    helper.assertTrue(quarry.getHealth() == quarry.getMaxHealth(), "nothing has landed yet: " + quarry.getHealth()
                            + " (" + quarry.getLastDamageSource() + ")");
                })
                .thenIdle(ThunderhornRules.skyfallHang(BeastRank.ANCIENT) + 4)
                .thenExecute(() -> {
                    helper.assertTrue(quarry.getHealth() < quarry.getMaxHealth(), "it came down on the husk: " + quarry.getHealth());
                    helper.assertTrue(wolf.boltForm() == 0, "a wolf again");
                    helper.assertTrue(wolf.distanceTo(quarry) < 6.0, "where it struck: " + wolf.distanceTo(quarry));
                    sweep(level, wolf.position(), wolf, quarry);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "showpiece_5")
    public static void theFaultLineThrowsUpWhatItRunsUnder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(MIDDLE);
        BeastTestChunks.hold(level, origin);
        BeastTestChunks.openUp(helper);
        IroncladBearEntity bear = new IroncladBearEntity(MagicalEntities.IRONCLAD_BEAR.get(), level);
        bear.setNoAi(true);
        bear.setRank(BeastRank.ELDER, true);
        stand(helper, bear, GameTestPlayers.onFloor(helper, MIDDLE));
        Husk quarry = husk(helper, bear.position().add(0, 0, 7));
        bear.fixQuarry(quarry);
        helper.startSequence()
                .thenWaitUntil(() -> BeastTestChunks.ready(helper, origin, 20))
                .thenExecute(() -> {
                    bear.setNoAi(false);
                    bear.force("fault", quarry);
                })
                .thenIdle(IroncladRules.slamAt(BeastRank.ELDER) + 2)
                .thenExecute(() -> helper.assertFalse(level.getEntitiesOfClass(FaultLineEntity.class, bear.getBoundingBox().inflate(6)).isEmpty(),
                        "the slam split the ground"))
                .thenIdle(IroncladRules.faultTicks(10))
                .thenExecute(() -> {
                    helper.assertTrue(quarry.getHealth() < quarry.getMaxHealth(), "the line struck the husk: " + quarry.getHealth());
                    sweep(level, bear.position(), bear, quarry);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "showpiece_6")
    public static void theBlazeRushSetsAlightWhatItRunsThrough(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(MIDDLE);
        BeastTestChunks.hold(level, origin);
        BeastTestChunks.openUp(helper);
        AshmaneLionEntity lion = new AshmaneLionEntity(MagicalEntities.ASHMANE_LION.get(), level);
        lion.setNoAi(true);
        lion.setRank(BeastRank.DIRE, true);
        stand(helper, lion, GameTestPlayers.onFloor(helper, MIDDLE));
        Husk quarry = husk(helper, lion.position().add(0, 0, 5));
        lion.fixQuarry(quarry);
        double maneBefore = lion.mane().value();
        helper.startSequence()
                .thenWaitUntil(() -> BeastTestChunks.ready(helper, origin, 16))
                .thenExecute(() -> {
                    lion.setNoAi(false);
                    lion.force("rush", quarry);
                })
                .thenIdle(AshmaneRules.RUSH_WINDUP + 2)
                .thenExecute(() -> helper.assertTrue(lion.isRushing(), "it is rushing"))
                .thenIdle(12)
                .thenExecute(() -> {
                    helper.assertTrue(quarry.isOnFire(), "the rush set the husk alight");
                    helper.assertTrue(quarry.getHealth() < quarry.getMaxHealth(), "and hurt it: " + quarry.getHealth());
                    helper.assertFalse(lion.isRushing(), "the rush is over");
                    helper.assertTrue(lion.mane().value() < maneBefore, "it cost the mane: " + lion.mane().value());
                    helper.assertFalse(level.getEntitiesOfClass(LionFireEntity.class, lion.getBoundingBox().inflate(16),
                            f -> f.kind() == LionFireEntity.Kind.PATCH).isEmpty(), "and left burning ground");
                    sweep(level, lion.position(), lion, quarry);
                })
                .thenSucceed();
    }
}

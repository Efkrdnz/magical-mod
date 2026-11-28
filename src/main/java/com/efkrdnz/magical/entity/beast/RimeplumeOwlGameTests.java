package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.beast.owl.RimeplumeRules;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.kinesis.EnemyLevel;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Rimeplume Owl in a live level: what a rank sets; its gaze freezing a still body in front of it
 * and leaving one behind it alone; moving thawing it; a Feral only slowing; the quills; the screech
 * shattering what is frozen; the Ancient's head snapping to a shot behind it; Dead Stillness freezing
 * what stood still and sparing what moved; the Elder's rime on the ground and its give-back; and a
 * swoop from the air. Each is its own batch; owls and husks stay inside the plot.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class RimeplumeOwlGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos FRONT_EDGE = new BlockPos(2, 2, 0);

    private RimeplumeOwlGameTests() {
    }

    private static RimeplumeOwlEntity owl(GameTestHelper helper, BlockPos at, BeastRank rank, boolean ai) {
        ServerLevel level = helper.getLevel();
        RimeplumeOwlEntity owl = new RimeplumeOwlEntity(MagicalEntities.RIMEPLUME_OWL.get(), level);
        Vec3 stand = GameTestPlayers.onFloor(helper, at);
        owl.moveTo(stand.x, stand.y, stand.z, 0.0F, 0.0F);
        owl.setYBodyRot(0.0F);
        owl.setYHeadRot(0.0F);
        owl.setNoAi(!ai);
        owl.setRank(rank, true);
        level.addFreshEntity(owl);
        owl.setGazeYaw(0.0F);
        return owl;
    }

    private static Husk husk(GameTestHelper helper, Vec3 at) {
        Husk husk = EntityType.HUSK.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED);
        husk.moveTo(at.x, at.y, at.z, 180.0F, 0.0F);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        husk.setHealth(1000.0F);
        helper.getLevel().addFreshEntity(husk);
        return husk;
    }

    private static boolean slowed(Husk husk) {
        return husk.getAttribute(Attributes.MOVEMENT_SPEED)
                .getModifier(ResourceLocation.fromNamespaceAndPath("magical", "rime_chill")) != null;
    }

    private static void sweep(GameTestHelper helper, Entity... bodies) {
        ServerLevel level = helper.getLevel();
        net.minecraft.world.phys.AABB box = helper.getBounds().inflate(24);
        level.getEntitiesOfClass(IceQuillEntity.class, box).forEach(Entity::discard);
        level.getEntitiesOfClass(FrostShellEntity.class, box).forEach(Entity::discard);
        RimeGround.thawAll(level);
        for (Entity e : bodies) {
            e.discard();
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20, batch = "owl_1")
    public static void aRankSetsHealthSizeAndLevel(GameTestHelper helper) {
        for (BeastRank rank : BeastRank.values()) {
            RimeplumeOwlEntity owl = owl(helper, new BlockPos(2, 2, 2), rank, false);
            helper.assertTrue(Math.abs(owl.getMaxHealth() - RimeplumeRules.maxHealth(rank)) < 1.0E-4, rank + " health " + owl.getMaxHealth());
            helper.assertTrue(Math.abs(owl.getScale() - RimeplumeRules.scale(rank)) < 1.0E-4, rank + " scale " + owl.getScale());
            helper.assertTrue(Math.abs(owl.getBbHeight() - 1.9 * RimeplumeRules.scale(rank)) < 1.0E-3, rank + " box " + owl.getBbHeight());
            helper.assertTrue(EnemyLevel.of(owl) == rank.number(), rank + " level");
            owl.discard();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "owl_2")
    public static void itsGazeFreezesWhatStandsStillInFrontAndNotBehind(GameTestHelper helper) {
        // Far enough off that the owl does not feel crowded and take off; inside the plot's walls.
        RimeplumeOwlEntity owl = owl(helper, FRONT_EDGE, BeastRank.DIRE, true);
        Husk front = husk(helper, owl.position().add(0, 0, 4.0));
        // Off to its side and a little behind: outside the cone its head can see.
        Husk behind = husk(helper, owl.position().add(-1.7, 0, -0.2));
        owl.fixQuarry(front);
        helper.startSequence()
                .thenIdle(100)
                .thenExecute(() -> {
                    helper.assertTrue(owl.chillOf(front) >= 1.0, "the husk it watched is frozen: " + owl.chillOf(front));
                    helper.assertTrue(slowed(front), "and slowed");
                    helper.assertTrue(front.getTicksFrozen() > 0, "and frosted");
                    helper.assertTrue(front.getHealth() < front.getMaxHealth(), "and the cold bites");
                    helper.assertTrue(owl.chillOf(behind) == 0.0, "the one behind its head is not: " + owl.chillOf(behind));
                    sweep(helper, owl, front, behind);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "owl_3")
    public static void movingThawsIt(GameTestHelper helper) {
        RimeplumeOwlEntity owl = owl(helper, FRONT_EDGE, BeastRank.ELDER, true);
        Husk husk = husk(helper, owl.position().add(0, 0, 4.0));
        owl.fixQuarry(husk);
        Vec3 home = husk.position();
        int[] tick = {0};
        helper.startSequence()
                .thenExecute(() -> owl.setChill(husk, 1.0))
                .thenExecute(() -> helper.assertTrue(slowed(husk), "frozen, it is slowed"))
                .thenExecuteFor(30, () -> {
                    // Pacing a block back and forth: moving every tick.
                    tick[0]++;
                    husk.teleportTo(home.x + (tick[0] % 2 == 0 ? 0.0 : 0.4), home.y, home.z);
                })
                .thenExecute(() -> {
                    helper.assertTrue(owl.chillOf(husk) == 0.0, "moving thawed it: " + owl.chillOf(husk));
                    helper.assertFalse(slowed(husk), "and the slow is gone");
                    sweep(helper, owl, husk);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "owl_4")
    public static void aFeralOnlySlows(GameTestHelper helper) {
        RimeplumeOwlEntity owl = owl(helper, FRONT_EDGE, BeastRank.FERAL, true);
        Husk husk = husk(helper, owl.position().add(0, 0, 4.0));
        owl.fixQuarry(husk);
        helper.startSequence()
                .thenIdle(120)
                .thenExecute(() -> {
                    helper.assertTrue(Math.abs(owl.chillOf(husk) - RimeplumeRules.FERAL_CHILL_CAP) < 1.0E-6,
                            "a Feral's gaze stops short of frozen: " + owl.chillOf(husk));
                    helper.assertTrue(slowed(husk), "but it slows");
                    helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "and never bites: " + husk.getHealth());
                    sweep(helper, owl, husk);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "owl_5")
    public static void aVolleyThrowsItsQuills(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RimeplumeOwlEntity owl = owl(helper, FRONT_EDGE, BeastRank.ELDER, true);
        Husk husk = husk(helper, owl.position().add(0, 0, 4));
        owl.fixQuarry(husk);
        helper.startSequence()
                .thenExecute(() -> owl.force("volley", husk))
                .thenIdle(RimeplumeRules.VOLLEY_RELEASE + 1)
                .thenExecute(() -> {
                    int quills = level.getEntitiesOfClass(IceQuillEntity.class, owl.getBoundingBox().inflate(10)).size();
                    helper.assertTrue(quills >= 1 && quills <= RimeplumeRules.quills(BeastRank.ELDER), "the volley is in the air: " + quills);
                })
                .thenIdle(10)
                .thenExecute(() -> {
                    helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "a quill struck the husk: " + husk.getHealth());
                    sweep(helper, owl, husk);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "owl_6")
    public static void theScreechShattersWhatIsFrozen(GameTestHelper helper) {
        RimeplumeOwlEntity owl = owl(helper, FRONT_EDGE, BeastRank.ELDER, true);
        Husk husk = husk(helper, owl.position().add(0, 0, 3));
        owl.fixQuarry(husk);
        float[] before = new float[1];
        helper.startSequence()
                .thenExecute(() -> {
                    owl.setChill(husk, 1.0);
                    before[0] = husk.getHealth();
                    owl.force("screech", husk);
                })
                .thenIdle(RimeplumeRules.SCREECH_UNTIL + 2)
                .thenExecute(() -> {
                    float took = before[0] - husk.getHealth();
                    double shatter = RimeplumeRules.spellHit(BeastRank.ELDER, com.efkrdnz.magical.beast.BeastAge.PRIME, RimeplumeRules.SHATTER_SHARE);
                    helper.assertTrue(took >= shatter * 0.9, "the screech shattered it: " + took + " of " + shatter);
                    helper.assertTrue(owl.chillOf(husk) < 0.5, "and the ice is gone: " + owl.chillOf(husk));
                    sweep(helper, owl, husk);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "owl_7")
    public static void theAncientsHeadSnapsToAShotBehindIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RimeplumeOwlEntity owl = owl(helper, new BlockPos(2, 2, 3), BeastRank.ANCIENT, true);
        Husk archer = husk(helper, owl.position().add(0, 0, -3));
        owl.setTarget(null);
        owl.fixQuarry(null);
        // Watched every tick: once its head is on the archer it may well take off from so close.
        boolean[] snapped = new boolean[1];
        helper.onEachTick(() -> snapped[0] |= Math.abs(com.efkrdnz.magical.beast.owl.Gaze.difference(owl.gazeYaw(), 180.0)) < 25.0);
        helper.startSequence()
                .thenExecute(() -> {
                    Arrow arrow = new Arrow(EntityType.ARROW, level);
                    arrow.setOwner(archer);
                    arrow.setPos(archer.getX(), archer.getY() + 1.5, archer.getZ() + 0.8);
                    arrow.setDeltaMovement(0, 0, 0.05);
                    arrow.setNoGravity(true);
                    level.addFreshEntity(arrow);
                })
                .thenIdle(12)
                .thenExecute(() -> {
                    helper.assertTrue(snapped[0], "its head went to the archer behind it: " + owl.gazeYaw());
                    level.getEntitiesOfClass(Arrow.class, owl.getBoundingBox().inflate(8)).forEach(Entity::discard);
                    sweep(helper, owl, archer);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "owl_8")
    public static void deadStillnessFreezesWhatStoodStillAndSparesWhatMoved(GameTestHelper helper) {
        RimeplumeOwlEntity owl = owl(helper, new BlockPos(2, 2, 2), BeastRank.APEX, true);
        Husk still = husk(helper, owl.position().add(-1.8, 0, 2.2));
        Husk moving = husk(helper, owl.position().add(1.8, 0, 2.2));
        Vec3 home = moving.position();
        owl.fixQuarry(still);
        int[] tick = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (moving.isAlive()) {
                moving.teleportTo(home.x, home.y, home.z + (tick[0] % 2 == 0 ? 0.0 : 0.3));
            }
        });
        helper.startSequence()
                .thenExecute(() -> owl.force("stillness", still))
                .thenIdle(RimeplumeRules.STILLNESS_FREEZE + 2)
                .thenExecute(() -> {
                    helper.assertTrue(MagicStatusService.has(still, MagicStatus.ROOTED), "the still husk is frozen solid");
                    helper.assertFalse(MagicStatusService.has(moving, MagicStatus.ROOTED), "the one that kept moving is not");
                    helper.assertTrue(still.getHealth() < still.getMaxHealth(), "and the cold took its share");
                    sweep(helper, owl, still, moving);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "owl_9")
    public static void theElderRimesTheGroundAndGivesItBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RimeplumeOwlEntity owl = owl(helper, FRONT_EDGE, BeastRank.ELDER, true);
        Husk husk = husk(helper, owl.position().add(0, 0, 4.0));
        owl.fixQuarry(husk);
        BlockPos under = BlockPos.containing(husk.getX(), husk.getY() - 0.2, husk.getZ());
        net.minecraft.world.level.block.state.BlockState before = level.getBlockState(under);
        helper.startSequence()
                // Cold enough to rime but not frozen, or the Elder screeches and shatters it first.
                .thenExecute(() -> owl.setChill(husk, 0.8))
                .thenIdle(RimeplumeRules.RIME_EVERY + 2)
                .thenExecute(() -> helper.assertTrue(level.getBlockState(under).is(Blocks.PACKED_ICE), "the ground under it is ice: "
                        + level.getBlockState(under)))
                .thenExecute(() -> {
                    owl.discard();
                    RimeGround.thawAll(level);
                    helper.assertTrue(level.getBlockState(under) == before, "and it is given back: " + level.getBlockState(under));
                    husk.discard();
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "owl_10")
    public static void aSwoopComesDownOnItsQuarry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        BeastTestChunks.hold(level, origin);
        BeastTestChunks.openUp(helper);
        RimeplumeOwlEntity owl = owl(helper, FRONT_EDGE, BeastRank.DIRE, false);
        Husk husk = husk(helper, owl.position().add(0, 0, 4));
        owl.fixQuarry(husk);
        boolean[] flew = new boolean[1];
        helper.onEachTick(() -> flew[0] |= owl.gait() != RimeplumeOwlEntity.GAIT_GROUND);
        helper.startSequence()
                .thenWaitUntil(() -> BeastTestChunks.ready(helper, origin, 16))
                .thenExecute(() -> {
                    owl.setNoAi(false);
                    owl.force("swoop", husk);
                })
                .thenWaitUntil(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "waiting for the swoop to land"))
                .thenExecute(() -> {
                    helper.assertTrue(flew[0], "it went up to do it");
                    sweep(helper, owl, husk);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "owl_11")
    public static void frostfallComesDownAsANova(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        BeastTestChunks.hold(level, origin);
        BeastTestChunks.openUp(helper);
        RimeplumeOwlEntity owl = owl(helper, FRONT_EDGE, BeastRank.ELDER, false);
        Husk husk = husk(helper, owl.position().add(0, 0, 4));
        owl.fixQuarry(husk);
        boolean[] rang = new boolean[1];
        boolean[] high = new boolean[1];
        double ground = owl.getY();
        helper.onEachTick(() -> {
            rang[0] |= !level.getEntitiesOfClass(IceSpikesEntity.class, owl.getBoundingBox().inflate(24),
                    e -> e.kind() == IceSpikesEntity.Kind.RING).isEmpty();
            high[0] |= owl.getY() > ground + RimeplumeRules.STOOP_HEIGHT * 0.6;
        });
        helper.startSequence()
                .thenWaitUntil(() -> BeastTestChunks.ready(helper, origin, 16))
                .thenExecute(() -> {
                    owl.setNoAi(false);
                    owl.force("frostfall", husk);
                })
                .thenWaitUntil(() -> helper.assertTrue(rang[0], "waiting for the nova"))
                .thenIdle(RimeplumeRules.NOVA_FRONT + 2)
                .thenExecute(() -> {
                    helper.assertTrue(high[0], "it climbed high to stoop");
                    helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the stoop and the nova struck the husk: " + husk.getHealth());
                    helper.assertTrue(owl.chillOf(husk) > 0.0, "and chilled it");
                    level.getEntitiesOfClass(IceSpikesEntity.class, owl.getBoundingBox().inflate(32)).forEach(Entity::discard);
                    sweep(helper, owl, husk);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "owl_12")
    public static void theGlacialGazeFreezesWhatItSweepsThrough(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RimeplumeOwlEntity owl = owl(helper, FRONT_EDGE, BeastRank.ANCIENT, true);
        Husk husk = husk(helper, owl.position().add(0, 0, 4));
        owl.fixQuarry(husk);
        boolean[] beamed = new boolean[1];
        double[] coldest = new double[1];
        helper.onEachTick(() -> {
            beamed[0] |= owl.beam() == RimeplumeOwlEntity.BEAM_LIVE;
            coldest[0] = Math.max(coldest[0], owl.chillOf(husk));
        });
        helper.startSequence()
                .thenExecute(() -> owl.force("glare", husk))
                .thenIdle(RimeplumeRules.GLARE_WINDUP + RimeplumeRules.GLARE_SWEEP + 2)
                .thenExecute(() -> {
                    helper.assertTrue(beamed[0], "the beam was lit");
                    helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the beam struck the husk: " + husk.getHealth());
                    // Frozen through the tick the beam crossed it; out of the gaze since, it has begun to fade.
                    helper.assertTrue(coldest[0] >= 1.0, "and froze it through: " + coldest[0]);
                    helper.assertFalse(level.getEntitiesOfClass(IceSpikesEntity.class, owl.getBoundingBox().inflate(24),
                            e -> e.kind() == IceSpikesEntity.Kind.ARC).isEmpty(), "ice along the arc it swept");
                    level.getEntitiesOfClass(IceSpikesEntity.class, owl.getBoundingBox().inflate(32)).forEach(Entity::discard);
                    sweep(helper, owl, husk);
                })
                .thenSucceed();
    }
}

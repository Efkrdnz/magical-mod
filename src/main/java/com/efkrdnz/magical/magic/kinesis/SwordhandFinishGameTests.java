package com.efkrdnz.magical.magic.kinesis;

import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.both;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.done;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.husk;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.left;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.right;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.state;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.tap;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.wielder;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.finish.Grip;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.skill.kinesis.HandFinds;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What swords finish: it dies where it stood, when the sword is home, and the hands and the swords come back. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class SwordhandFinishGameTests {
    private static final String TEMPLATE = SwordhandGameTests.TEMPLATE;
    private static final int READY = 14;
    /** Ticks after a press by which a plain swing has landed. */
    private static final int LANDED = 7;

    private SwordhandFinishGameTests() {}

    private static Husk dying(GameTestHelper helper, BlockPos at) {
        Husk husk = husk(helper, at);
        husk.setHealth(1.0F);
        husk.setNoAi(true);
        return husk;
    }

    private static void full(ServerPlayer player) {
        state(player).setMana(state(player).maxMana());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "kinesis_swordhand_fa")
    public static void aKillingCutWaitsForTheSwordAndTheBodyStandsWhereItStood(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-finish-test", Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.GOLDEN_SWORD);
        Husk husk = dying(helper, new BlockPos(2, 1, 5));
        Vec3 stood = husk.position();
        helper.runAtTickTime(READY, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            tap(player);
        });
        helper.runAtTickTime(READY + LANDED, () -> {
            helper.assertTrue(husk.isAlive() && FinishService.has(husk), "the cut killed it on the spot, or missed" + KinesisGameTests.ticking(helper, husk));
            helper.assertTrue(husk.isNoAi() && HeldEntityService.get(husk) != null, "it is not held still");
            helper.assertTrue(ReadyHands.free(player) == 0, "a hand is free");
            helper.assertTrue(right(player).is(Items.IRON_SWORD) && left(player).is(Items.DIAMOND_SWORD), "the hands let go of their swords");
            player.teleportTo(player.getX() - 1.0D, player.getY(), player.getZ());
        });
        helper.runAtTickTime(READY + LANDED + 15, () -> {
            helper.assertTrue(husk.isAlive() && husk.position().distanceTo(stood) < 0.8D, "it was taken away from where it stood");
            husk.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 50.0F);
            helper.assertTrue(husk.isAlive(), "somebody else killed it meanwhile");
        });
        helper.runAtTickTime(READY + LANDED + Grip.EDGE.climax() + 3, () -> {
            helper.assertTrue(husk.isDeadOrDying() && husk.isRemoved() && !FinishService.has(husk), "it did not die when the sword was home");
            helper.assertTrue(husk.getLastHurtByMob() == player, "nobody is to blame for it");
        });
        helper.runAtTickTime(READY + LANDED + Grip.EDGE.total() + 6, () -> {
            helper.assertTrue(ReadyHands.free(player) == HandPair.BOTH, "the hands did not come back");
            helper.assertTrue(right(player).is(Items.IRON_SWORD) && left(player).is(Items.DIAMOND_SWORD), "nor the swords in them");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 90, batch = "kinesis_swordhand_fb")
    public static void aPressWhileItGoesHomeHurriesIt(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-finish-hurry-test", Items.IRON_SWORD);
        Husk husk = dying(helper, new BlockPos(2, 1, 5));
        helper.runAtTickTime(READY, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            tap(player);
        });
        helper.runAtTickTime(READY + LANDED + 8, () -> {
            helper.assertTrue(FinishService.has(husk), "the cut did not begin one" + KinesisGameTests.ticking(helper, husk));
            KinesisHand.gesture(player, KinesisGesture.RIGHT);
            KinesisHand.gesture(player, KinesisGesture.RIGHT_UP);
            helper.assertTrue(husk.isDeadOrDying(), "pressing again did not hurry it");
        });
        helper.runAtTickTime(READY + LANDED + 24, () -> {
            helper.assertTrue((ReadyHands.free(player) & HandPair.RIGHT) != 0, "the hand is still at it");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 90, batch = "kinesis_swordhand_fc")
    public static void whatHasNoEdgeFinishesNothing(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-finish-mace-test", Items.TRIDENT);
        Husk husk = dying(helper, new BlockPos(2, 1, 5));
        helper.runAtTickTime(READY, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            tap(player);
        });
        helper.runAtTickTime(READY + LANDED + 2, () -> {
            helper.assertTrue(husk.isDeadOrDying() && !FinishService.has(husk), "a point finished it, or missed" + KinesisGameTests.ticking(helper, husk));
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_swordhand_fd")
    public static void theHostGoesInOneByOneAndOutTogetherAndItsWielderFightsOn(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-finish-host-test", SwordhandGameTests.SIX);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 2))));
        Husk husk = dying(helper, new BlockPos(4, 1, 18));
        Husk other = husk(helper, new BlockPos(4, 1, 6));
        other.setNoAi(true);
        other.setPos(other.position().add(3.0D, 0.0D, 0.0D));
        int[] began = {-1};
        helper.runAtTickTime(READY, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            both(player);
        });
        helper.onEachTick(() -> {
            int now = (int) helper.getTick();
            if (began[0] < 0 && FinishService.has(husk)) {
                began[0] = now;
                helper.assertTrue(FinishService.isHosting(player), "it is not the Host's");
                helper.assertTrue(FinishService.hands(player) == 0, "it took the hands");
            }
            if (began[0] >= 0 && now == began[0] + 20) {
                helper.assertTrue(husk.isAlive(), "it died too soon");
                full(player);
                KinesisGameTests.look(player, other.getBoundingBox().getCenter());
                tap(player);
            }
            if (began[0] >= 0 && now == began[0] + 32) {
                helper.assertTrue(other.getHealth() < 400.0F, "its wielder cannot fight meanwhile");
            }
            if (began[0] >= 0 && now == began[0] + Grip.HOST.climax() + 3) {
                helper.assertTrue(husk.isRemoved() && !FinishService.has(husk), "it did not die of it");
            }
            if (began[0] >= 0 && now == began[0] + Grip.HOST.total() + 4) {
                helper.assertFalse(FinishService.isHosting(player), "the Host is still in it");
                done(helper, player);
            }
        });
        helper.runAtTickTime(80, () -> helper.assertTrue(began[0] >= 0, "the Host never killed it, or not so" + KinesisGameTests.ticking(helper, husk)));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_fe")
    public static void aPairIsToldOfOnceAndStaysFound(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-found-test", Items.IRON_SWORD);
        helper.assertTrue(state(player).foundBonds().isEmpty(), "it was found before anybody looked");
        helper.assertTrue(HandFinds.look(player) == 1 && state(player).foundBonds().contains(HandBond.STEEL), "holding both halves found nothing");
        helper.assertTrue(HandFinds.look(player) == 0, "it is told of twice");
        PlayerMagicState loaded = PlayerMagicState.load(state(player).save());
        helper.assertTrue(loaded.foundBonds().contains(HandBond.STEEL) && loaded.copy().foundBonds().size() == 1, "a save forgets it");
        done(helper, player);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "kinesis_swordhand_fp")
    public static void aLungeThroughARowPutsThemAllOnThePoint(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-finish-skewer-test", Items.IRON_SWORD);
        Husk first = dying(helper, new BlockPos(2, 1, 5));
        Husk second = dying(helper, new BlockPos(2, 1, 6));
        second.setPos(second.position().add(0.0D, 0.0D, 0.2D));
        helper.runAtTickTime(READY, () -> {
            KinesisGameTests.look(player, first.getBoundingBox().getCenter());
            player.setSprinting(true);
            tap(player);
        });
        helper.runAtTickTime(READY + LANDED + 2, () -> {
            helper.assertTrue(FinishService.has(first) && FinishService.has(second), "the lunge did not take both"
                    + KinesisGameTests.ticking(helper, first) + KinesisGameTests.ticking(helper, second));
            helper.assertTrue(FinishService.grip(player) == Grip.POINT, "a thrust is not on the point: " + FinishService.grip(player));
            // On the blade: the nearest nearer the hand, along the line the wielder looks down.
            helper.assertTrue(first.distanceTo(player) < second.distanceTo(player), "the row is not in order on the blade");
            player.setSprinting(false);
        });
        helper.runAtTickTime(READY + LANDED + Grip.POINT.climax() + 4, () -> {
            helper.assertTrue(first.isRemoved() && second.isRemoved() && !FinishService.has(first) && !FinishService.has(second),
                    "they did not die at the turn of the blade");
            helper.assertTrue(first.getLastHurtByMob() == player, "nobody is to blame for it");
        });
        helper.runAtTickTime(READY + LANDED + Grip.POINT.total() + 6, () -> {
            helper.assertTrue((ReadyHands.free(player) & HandPair.RIGHT) != 0, "the hand did not come back");
            helper.assertTrue(right(player).is(Items.IRON_SWORD), "nor the sword in it");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 90, batch = "kinesis_swordhand_fq")
    public static void aSlashIsNeverThePoint(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-finish-slash-test", Items.IRON_SWORD);
        Husk husk = dying(helper, new BlockPos(2, 1, 5));
        helper.runAtTickTime(READY, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            player.setSprinting(false);
            tap(player);
        });
        helper.runAtTickTime(READY + LANDED, () -> {
            helper.assertTrue(FinishService.has(husk), "the cut did not begin one" + KinesisGameTests.ticking(helper, husk));
            helper.assertTrue(FinishService.grip(player) == Grip.EDGE, "a slash is on the point: " + FinishService.grip(player));
        });
        helper.runAtTickTime(READY + LANDED + Grip.EDGE.total() + 6, () -> done(helper, player));
    }
}

package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Brawl stance against a real level: what each blow does, what it costs, and when there is none. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class KinesisBrawlGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private KinesisBrawlGameTests() {}

    private static ServerPlayer brawler(GameTestHelper helper, String name, MagicSkillDefinition rung) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, rung);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setSprinting(false);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setOnGround(true);
        ReadyHands.forget(player.getUUID());
        ReadyHands.choose(player, HandStance.BRAWL);
        helper.assertTrue(ReadyHands.out(player), "choosing a stance did not call the hands");
        return player;
    }

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    private static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = KinesisGameTests.husk(helper, at);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200.0D);
        husk.setHealth(200.0F);
        return husk;
    }

    private static void left(ServerPlayer player) {
        KinesisHand.gesture(player, KinesisGesture.LEFT);
    }

    private static void right(ServerPlayer player) {
        KinesisHand.gesture(player, KinesisGesture.RIGHT);
    }

    private static float lost(Husk husk) {
        return husk.getMaxHealth() - husk.getHealth();
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        ReadyHands.forget(player.getUUID());
        KinesisGameTests.done(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_brawl_1")
    public static void aPunchLandsOnceAndOneHandIsBusyWithIt(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-punch-test", MagicContent.TELEKINESIS);
        Husk near = husk(helper, new BlockPos(2, 1, 2));
        Husk far = husk(helper, new BlockPos(2, 1, 9));
        float[] first = new float[1];
        helper.runAtTickTime(5, () -> {
            KinesisGameTests.look(player, near.getBoundingBox().getCenter());
            int mana = state(player).mana();
            left(player);
            left(player);
            helper.assertTrue(state(player).mana() == mana - MagicContent.TELEKINESIS_BRAWL.resolve(com.efkrdnz.magical.magic.MagicSkillTuning.DEFAULT).manaCost(),
                    "one press of a busy hand cost " + (mana - state(player).mana()));
            helper.assertTrue(lost(near) == 0.0F, "the punch landed before it was thrown");
        });
        helper.runAtTickTime(14, () -> {
            first[0] = lost(near);
            helper.assertTrue(first[0] > 0.0F, "the punch hit nothing" + KinesisGameTests.ticking(helper, near));
            helper.assertTrue(lost(far) == 0.0F, "a Tier 1 punch reached nine blocks");
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(lost(near) == first[0], "one punch landed twice");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_brawl_2")
    public static void leftRightLeftLiftsAndAGrabTakesWhatItLifted(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-lift-test", MagicContent.TELEKINESIS);
        Husk husk = husk(helper, new BlockPos(2, 1, 2));
        double start = husk.getY();
        helper.runAtTickTime(5, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            left(player);
        });
        helper.runAtTickTime(10, () -> right(player));
        helper.runAtTickTime(16, () -> {
            husk.setDeltaMovement(0.0D, 0.0D, 0.0D);
            husk.teleportTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 2.5D)).x, start, helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 2.5D)).z);
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            left(player);
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(husk.getY() > start + 0.8D, "the uppercut lifted it " + (husk.getY() - start) + KinesisGameTests.ticking(helper, husk));
            // Looking somewhere else entirely.
            player.setYRot(180.0F);
            state(player).equip(0, MagicContent.TELEKINESIS.id());
            KinesisGameTests.press(helper, player, MagicContent.TELEKINESIS);
            helper.assertTrue(KinesisHand.of(player).heldThings() == 1, "the grab did not take what was lifted");
            KinesisGameTests.release(player);
        });
        helper.runAtTickTime(50, () -> done(helper, player));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_brawl_3")
    public static void oneSideTwiceAndThenTheOtherSweepsToBothSides(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-sweep-test", MagicContent.TELEKINESIS_3);
        Husk left = husk(helper, new BlockPos(5, 1, 2));
        Husk right = husk(helper, new BlockPos(-1, 1, 2));
        Husk behind = husk(helper, new BlockPos(2, 1, -3));
        float[] before = new float[2];
        helper.runAtTickTime(5, () -> right(player));
        helper.runAtTickTime(17, () -> right(player));
        helper.runAtTickTime(24, () -> {
            before[0] = lost(left);
            before[1] = lost(right);
            left(player);
        });
        helper.runAtTickTime(34, () -> {
            helper.assertTrue(lost(left) > before[0] && lost(right) > before[1], "the sweep missed: " + lost(left) + " and " + lost(right));
            helper.assertTrue(lost(behind) == 0.0F, "the sweep went round behind");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_brawl_4")
    public static void bothTogetherIsASlamThatBreaksNothing(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-slam-test", MagicContent.TELEKINESIS_4);
        Husk a = husk(helper, new BlockPos(0, 1, 5));
        Husk b = husk(helper, new BlockPos(4, 1, 5));
        helper.runAtTickTime(5, () -> {
            player.setXRot(20.0F);
            left(player);
        });
        helper.runAtTickTime(6, () -> right(player));
        helper.runAtTickTime(12, () -> helper.assertTrue(lost(a) == 0.0F, "the punch landed as well as the slam"));
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(lost(a) > 0.0F && lost(b) > 0.0F, "the slam cost them " + lost(a) + " and " + lost(b));
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-3, 1, 0), new BlockPos(7, 1, 10))) {
                helper.assertTrue(helper.getBlockState(pos).is(Blocks.STONE), "the slam broke " + pos);
            }
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_brawl_5")
    public static void aPlungeTakesTheFallAndHitsByIt(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-plunge-test", MagicContent.TELEKINESIS_2);
        Husk husk = husk(helper, new BlockPos(2, 1, 2));
        helper.runAtTickTime(5, () -> {
            player.setOnGround(false);
            player.fallDistance = 6.0F;
            left(player);
            right(player);
        });
        helper.runAtTickTime(7, () -> {
            player.setHealth(player.getMaxHealth());
            state(player).setBarrier(0);
            player.causeFallDamage(10.0F, 1.0F, player.damageSources().fall());
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "the fall was billed");
            float ten = lost(husk);
            float slam = Brawl.damage(MagicContent.TELEKINESIS_BRAWL.resolve(com.efkrdnz.magical.magic.MagicSkillTuning.DEFAULT).damage(), 1, Strike.CRASH);
            helper.assertTrue(ten > slam, "ten blocks of fall were worth " + ten + " against " + slam);
            player.invulnerableTime = 0;
            player.causeFallDamage(10.0F, 1.0F, player.damageSources().fall());
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "one plunge paid for a second fall");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_brawl_6")
    public static void aLungeCarriesTheWielder(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-lunge-test", MagicContent.TELEKINESIS);
        helper.runAtTickTime(5, () -> {
            player.setSprinting(true);
            player.setDeltaMovement(0.0D, 0.0D, 0.0D);
            right(player);
            helper.assertTrue(player.getDeltaMovement().z > 0.8D, "the lunge moved its wielder by " + player.getDeltaMovement());
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_brawl_7")
    public static void thereIsNoBlowWithASwordInHandInAnotherStanceWithABrokenHandOrWithoutMana(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-refuse-test", MagicContent.TELEKINESIS_3);
        Husk husk = husk(helper, new BlockPos(2, 1, 2));
        helper.runAtTickTime(5, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            left(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            ReadyHands.choose(player, HandStance.GUARD);
            left(player);
            ReadyHands.choose(player, HandStance.BRAWL);
            int mana = state(player).mana();
            state(player).setMana(0);
            left(player);
            state(player).setMana(mana);
            ReadyHands.dismiss(player);
            left(player);
        });
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(lost(husk) == 0.0F, "a blow landed for " + lost(husk));
            ReadyHands.call(player);
            left(player);
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(lost(husk) > 0.0F, "and then none landed at all");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_brawl_9")
    public static void aPlungeWhoseFallWasBrokenPaysForNoOtherFall(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-broken-test", MagicContent.TELEKINESIS_2);
        Husk husk = husk(helper, new BlockPos(2, 1, 2));
        helper.runAtTickTime(5, () -> {
            player.setOnGround(false);
            player.fallDistance = 6.0F;
            left(player);
            right(player);
        });
        // A ladder, a web, a pearl: the fall is over without a landing.
        helper.runAtTickTime(8, () -> player.fallDistance = 0.0F);
        helper.runAtTickTime(11, () -> {
            player.setHealth(player.getMaxHealth());
            state(player).setBarrier(0);
            player.invulnerableTime = 0;
            player.causeFallDamage(10.0F, 1.0F, player.damageSources().fall());
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "a later fall was taken by a plunge that was over");
            helper.assertTrue(lost(husk) == 0.0F, "and it struck as one");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_brawl_10")
    public static void aSlamStopsAtAWallAndTheRightHandLeavesAUsableOffHandAlone(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-wall-test", MagicContent.TELEKINESIS_4);
        Husk near = husk(helper, new BlockPos(0, 1, 5));
        Husk behind = husk(helper, new BlockPos(5, 1, 5));
        for (int z = 1; z <= 9; z++) {
            for (int y = 2; y <= 6; y++) {
                helper.setBlock(new BlockPos(3, y, z), Blocks.STONE);
            }
        }
        helper.runAtTickTime(5, () -> {
            player.setXRot(20.0F);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            int mana = state(player).mana();
            right(player);
            helper.assertTrue(state(player).mana() == mana, "a right blow was thrown over a shield");
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            left(player);
            right(player);
        });
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(lost(near) > 0.0F, "the slam missed what it could see");
            helper.assertTrue(lost(behind) == 0.0F, "the slam went through the wall for " + lost(behind));
            for (int z = 1; z <= 9; z++) {
                for (int y = 2; y <= 6; y++) {
                    helper.setBlock(new BlockPos(3, y, z), Blocks.AIR);
                }
            }
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_brawl_8")
    public static void aStrikingHandDoesNotGrab(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "brawl-busy-test", MagicContent.TELEKINESIS_3);
        Husk husk = husk(helper, new BlockPos(2, 1, 8));
        helper.runAtTickTime(5, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            left(player);
            right(player);
            MagicCastingService.castById(player, MagicContent.TELEKINESIS_3.id(), false);
            helper.assertTrue(KinesisHand.of(player) == null, "hands in a slam took hold of something");
            done(helper, player);
        });
    }
}

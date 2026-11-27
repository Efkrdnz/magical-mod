package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.MayhemService;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Brawl with the Authority of Chaos: the meter, the way into Mayhem and out of it, and a blow in it that kills. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class KinesisMayhemGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private KinesisMayhemGameTests() {}

    private static ServerPlayer brawler(GameTestHelper helper, String name, boolean chaos) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, MagicContent.TELEKINESIS_5);
        if (chaos) {
            state(player).setAuthority(AuthorityContent.CHAOS);
        }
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

    private static Husk husk(GameTestHelper helper, BlockPos at, float health) {
        Husk husk = KinesisGameTests.husk(helper, at);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        husk.setHealth(health);
        return husk;
    }

    private static void press(ServerPlayer player, KinesisGesture gesture) {
        KinesisHand.gesture(player, gesture);
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        ReadyHands.forget(player.getUUID());
        KinesisGameTests.done(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_mayhem_1")
    public static void chaosGathersOnlyWithTheAuthority(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "mayhem-gather-test", false);
        Husk husk = husk(helper, new BlockPos(2, 1, 2), 400.0F);
        helper.runAtTickTime(5, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            press(player, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the punch hit nothing");
            helper.assertTrue(MayhemService.meter(player).chaos() == 0.0D, "Chaos gathered with no Authority of Chaos");
            state(player).setAuthority(AuthorityContent.CHAOS);
            helper.assertTrue(state(player).hasUnlocked(MagicContent.BRAWL_MAYHEM.id()), "the Authority brought no Mayhem");
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            press(player, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(MayhemService.meter(player).chaos() > 0.0D, "a punch with the Authority gathered nothing");
            helper.assertTrue(!MayhemService.raging(player), "a punch is not Mayhem");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_mayhem_2")
    public static void bothHeldWithAFullMeterIsMayhemAndAPunchInItKills(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "mayhem-rage-test", true);
        Husk husk = husk(helper, new BlockPos(2, 1, 3), 500.0F);
        int[] mana = new int[1];
        // Low enough that the slam both buttons begin cannot fill it before the hold is read.
        helper.runAtTickTime(4, () -> MayhemService.set(player, 60.0D, false));
        helper.runAtTickTime(5, () -> {
            player.setXRot(-60.0F);
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(!MayhemService.raging(player), "a meter that is not full went into Mayhem");
            press(player, KinesisGesture.LEFT_UP);
            press(player, KinesisGesture.RIGHT_UP);
            MayhemService.set(player, 100.0D, false);
            mana[0] = state(player).mana();
        });
        helper.runAtTickTime(40, () -> {
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(48, () -> helper.assertTrue(!MayhemService.raging(player), "it was Mayhem before both were held long enough"));
        helper.runAtTickTime(56, () -> {
            helper.assertTrue(MayhemService.raging(player), "both held with a full meter was not Mayhem");
            helper.assertTrue(state(player).mana() < mana[0], "Mayhem cost nothing");
            press(player, KinesisGesture.LEFT_UP);
            press(player, KinesisGesture.RIGHT_UP);
        });
        helper.runAtTickTime(80, () -> {
            // The slam that the hold began threw it: it is put back where a punch reaches.
            net.minecraft.world.phys.Vec3 back = helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 3.5D));
            husk.setDeltaMovement(0.0D, 0.0D, 0.0D);
            husk.teleportTo(back.x, back.y, back.z);
            husk.setHealth(husk.getMaxHealth());
            player.setXRot(0.0F);
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            press(player, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(85, () -> helper.assertTrue(FinishService.has(husk) || !husk.isAlive(), "a punch in Mayhem did not kill (raging " + MayhemService.raging(player) + ", health " + husk.getHealth() + ", "
                + husk.distanceTo(player) + " away)" + KinesisGameTests.ticking(helper, husk)));
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(!husk.isAlive() || husk.isRemoved(), "the death was put off for good");
            helper.assertTrue(MayhemService.raging(player), "the kill put Mayhem out");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_mayhem_3")
    public static void bothHeldAgainEndsItAndTheChaosIsKept(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "mayhem-quench-test", true);
        helper.runAtTickTime(4, () -> MayhemService.set(player, 100.0D, true));
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(MayhemService.raging(player), "the debug rage did not rage");
            player.setXRot(-60.0F);
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(!MayhemService.raging(player), "both held again did not end it");
            helper.assertTrue(MayhemService.meter(player).chaos() > 50.0D, "what was left of it was thrown away");
            press(player, KinesisGesture.LEFT_UP);
            press(player, KinesisGesture.RIGHT_UP);
            ReadyHands.choose(player, HandStance.GUARD);
            MayhemService.set(player, 100.0D, true);
        });
        helper.runAtTickTime(28, () -> {
            helper.assertTrue(!MayhemService.raging(player), "Mayhem outlived the Brawl stance");
            done(helper, player);
        });
    }
}

package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.rend.RiftService;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SiphonService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The stance modes against a real level: walking them, the Rift keeping its planes apart, and Reap's Siphon. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class RiftGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private RiftGameTests() {}

    private static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = KinesisGameTests.husk(helper, at);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0D);
        husk.setHealth(200.0F);
        return husk;
    }

    /** Whether a blow from one body lands on another. */
    private static boolean struck(GameTestHelper helper, net.minecraft.world.entity.LivingEntity by, net.minecraft.world.entity.LivingEntity on) {
        float before = on.getHealth();
        on.invulnerableTime = 0;
        on.hurtServer(helper.getLevel(), by instanceof ServerPlayer player ? helper.getLevel().damageSources().playerAttack(player)
                : helper.getLevel().damageSources().mobAttack(by), 4.0F);
        return on.getHealth() < before;
    }

    private static void finish(GameTestHelper helper, ServerPlayer player) {
        RiftService.leave(player.server, player.getUUID(), false);
        RiftService.cool(player.getUUID());
        RendGameTests.done(helper, player);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "kinesis_rift_1")
    public static void sneakAndScrollWalksTheModesOfTheStanceTheHandsAreIn(GameTestHelper helper) {
        ServerPlayer player = RendGameTests.render(helper, "rift-modes-test");
        helper.runAtTickTime(3, () -> {
            helper.assertTrue(ReadyHands.mode(player) == StanceMode.CRACK, "Rend did not start in Crack");
            KinesisHand.gesture(player, KinesisGesture.MODE_NEXT);
            helper.assertTrue(ReadyHands.mode(player) == StanceMode.STORAGE, "a step forward is " + ReadyHands.mode(player));
            KinesisHand.gesture(player, KinesisGesture.MODE_PREV);
            KinesisHand.gesture(player, KinesisGesture.MODE_PREV);
            helper.assertTrue(ReadyHands.mode(player) == StanceMode.SQUEEZE, "a step back from the first is " + ReadyHands.mode(player));
            ReadyHands.choose(player, HandStance.GUARD);
            KinesisHand.gesture(player, KinesisGesture.MODE_NEXT);
            helper.assertTrue(ReadyHands.mode(player) == null, "Guard has modes");
            ReadyHands.choose(player, HandStance.REND);
            helper.assertTrue(ReadyHands.mode(player) == StanceMode.SQUEEZE, "Rend forgot its mode while away");
            finish(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_rift_2")
    public static void theRiftKeepsItsPlaneApartFromTheWorldAndLetsGoOfItAll(GameTestHelper helper) {
        ServerPlayer player = RendGameTests.render(helper, "rift-plane-test");
        RendGameTests.mode(player, StanceMode.RIFT);
        Husk pulled = husk(helper, new BlockPos(2, 1, 6));
        Husk outside = husk(helper, new BlockPos(4, 1, 2));
        helper.runAtTickTime(3, () -> {
            RiftService.cool(player.getUUID());
            int mana = RendGameTests.state(player).mana();
            KinesisHand.gesture(player, KinesisGesture.RIGHT);
            helper.assertTrue(RiftService.inRift(player), "a button in Rift did not step in");
            helper.assertTrue(RendGameTests.state(player).mana() < mana, "stepping in was free");
            helper.assertTrue(!struck(helper, player, outside), "a blow from the Rift reached out into the world");
            outside.setTarget(player);
            helper.assertTrue(outside.getTarget() == null, "something of the world hunts what is in the Rift");
            KinesisGameTests.look(player, pulled.getBoundingBox().getCenter());
            KinesisHand.gesture(player, KinesisGesture.LEFT);
            helper.assertTrue(RiftService.plane(pulled) != null && RiftService.plane(pulled).equals(player.getUUID()), "the look pulled nothing in");
            helper.assertTrue(struck(helper, player, pulled), "what was pulled in cannot be fought by its wielder");
            helper.assertTrue(!struck(helper, outside, pulled), "the world reached in and struck what was pulled in");
            helper.assertTrue(pulled.getTarget() == player, "what was pulled in does not turn on its wielder");
            KinesisHand.gesture(player, KinesisGesture.RIGHT);
            helper.assertTrue(!RiftService.inRift(player) && !RiftService.inRift(pulled), "stepping out left something in the Rift");
            helper.assertTrue(struck(helper, player, outside), "back in the world, its wielder cannot touch the world");
            finish(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_rift_3")
    public static void theRiftIsLeftWhenItCannotBePaidForOrItsHandsTurnAway(GameTestHelper helper) {
        ServerPlayer player = RendGameTests.render(helper, "rift-upkeep-test");
        RendGameTests.mode(player, StanceMode.RIFT);
        helper.runAtTickTime(3, () -> {
            RiftService.cool(player.getUUID());
            KinesisHand.gesture(player, KinesisGesture.RIGHT);
            helper.assertTrue(RiftService.inRift(player), "it did not step in");
            RendGameTests.state(player).setMana(0);
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(!RiftService.inRift(player), "it stayed in the Rift with nothing to pay");
            RendGameTests.state(player).setMana(RendGameTests.state(player).maxMana());
            RiftService.cool(player.getUUID());
            KinesisHand.gesture(player, KinesisGesture.RIGHT);
            helper.assertTrue(RiftService.inRift(player), "it did not step in again");
            KinesisHand.gesture(player, KinesisGesture.MODE_NEXT);
        });
        helper.runAtTickTime(34, () -> {
            helper.assertTrue(!RiftService.inRift(player), "the hands turned to something else and it stayed in");
            finish(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_rift_4")
    public static void aSiphonDrinksLifeWhileItsButtonIsDown(GameTestHelper helper) {
        ServerPlayer player = SoulGameTests.reaper(helper, "reap-siphon-test");
        RendGameTests.state(player).setKinesisMode(HandStance.REAP.name(), StanceMode.SIPHON.name());
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        helper.runAtTickTime(3, () -> {
            player.setHealth(10.0F);
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            KinesisHand.gesture(player, KinesisGesture.LEFT);
            helper.assertTrue(SiphonService.drinking(player), "a click in Siphon drank nothing");
        });
        helper.runAtTickTime(3 + SiphonService.PULSE * 3 + 2, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the body lost nothing");
            helper.assertTrue(player.getHealth() > 10.0F, "the wielder was not healed");
            KinesisHand.gesture(player, KinesisGesture.LEFT_UP);
            helper.assertTrue(!SiphonService.drinking(player), "letting go did not end it");
            SiphonService.forget(player.getUUID());
            RendGameTests.done(helper, player);
        });
    }
}

package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.resound.ThunderclapEntity;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.kinesis.sound.Crossing;
import com.efkrdnz.magical.magic.kinesis.sound.Cup;
import com.efkrdnz.magical.magic.kinesis.sound.Feedback;
import com.efkrdnz.magical.magic.kinesis.sound.Resonance;
import com.efkrdnz.magical.magic.kinesis.sound.SoundGesture;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.sound.BurstService;
import com.efkrdnz.magical.magic.skill.kinesis.sound.Kindred;
import com.efkrdnz.magical.magic.skill.kinesis.sound.ResoundService;
import com.efkrdnz.magical.magic.sound.Instrument;
import com.efkrdnz.magical.magic.sound.Riff;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Resound against a real level: the snap, the ring where two cross, the snap in time, the Riff, the clap and what grows between two palms, and the Resound Hold. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class ResoundGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private ResoundGameTests() {}

    private static ServerPlayer sounder(GameTestHelper helper, String name) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, MagicContent.TELEKINESIS_5);
        state(player).setAuthority(AuthorityContent.SOUND);
        state(player).setMana(state(player).maxMana());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setOnGround(true);
        ReadyHands.forget(player.getUUID());
        ResoundService.forget(player.getUUID());
        ReadyHands.choose(player, HandStance.RESOUND);
        helper.assertTrue(ReadyHands.out(player), "choosing a stance did not call the hands");
        return player;
    }

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    private static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = KinesisGameTests.husk(helper, at);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0D);
        husk.setHealth(400.0F);
        return husk;
    }

    private static void press(ServerPlayer player, KinesisGesture gesture) {
        KinesisHand.gesture(player, gesture);
    }

    private static void tap(ServerPlayer player) {
        press(player, KinesisGesture.RIGHT);
        press(player, KinesisGesture.RIGHT_UP);
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        KinesisGameTests.release(player);
        ResoundService.forget(player.getUUID());
        ReadyHands.forget(player.getUUID());
        helper.getLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(40.0D), husk -> KinesisGameTests.isOurs(helper, husk)).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(Pig.class, player.getBoundingBox().inflate(40.0D)).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(ThunderclapEntity.class, player.getBoundingBox().inflate(120.0D)).forEach(Entity::discard);
        KinesisGameTests.done(helper);
    }

    // ---- the stance ----

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_resound_1")
    public static void theStanceComesWithTheAuthorityAndGoesWithIt(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-stance-test");
        helper.assertTrue(ReadyHands.stance(player) == HandStance.RESOUND, "the stance is " + ReadyHands.stance(player));
        helper.assertTrue(state(player).hasUnlocked(MagicContent.RESOUND_SNAP.id()), "the Authority brought no Snap");
        press(player, KinesisGesture.FARTHER);
        press(player, KinesisGesture.FARTHER);
        helper.assertTrue(ResoundService.cup(player) == Cup.NEEDLE, "two notches from a Voice is " + ResoundService.cup(player));
        state(player).clearAuthority();
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(ReadyHands.stance(player) != HandStance.RESOUND, "the stance outlived its Authority");
            helper.assertTrue(!state(player).hasUnlocked(MagicContent.RESOUND_SNAP.id()), "Snap outlived its Authority");
            done(helper, player);
        });
    }

    // ---- the snap ----

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_resound_2")
    public static void aSnapGoesOffWhereItIsAimedAndIsPaidFor(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-snap-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 12));
        Husk far = husk(helper, new BlockPos(2, 1, 4));
        int mana = state(player).mana();
        helper.runAtTickTime(4, () -> {
            KinesisGameTests.look(player, husk.getEyePosition());
            far.discard();
            tap(player);
            helper.assertTrue(ResoundService.hands(player) == HandPair.RIGHT, "the hands at it are " + ResoundService.hands(player));
        });
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(husk.getHealth() < 400.0F && husk.getHealth() > 380.0F, "a snap took " + (400.0F - husk.getHealth()));
            helper.assertTrue(state(player).mana() < mana, "it was free");
            helper.assertTrue(ResoundService.hands(player) == 0, "the hand never came back");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_resound_3")
    public static void whereTwoHandsCrossIsARingOfFourTimesTheForce(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-cross-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 10));
        Husk aside = husk(helper, new BlockPos(6, 1, 10));
        helper.runAtTickTime(4, () -> {
            Vec3 at = husk.getBoundingBox().getCenter();
            for (int side : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
                BurstService.loose(player, new BurstService.Sound(side, at.add(side == HandPair.LEFT ? 1.8D : -1.8D, 0.0D, 0.0D), 3.5D, 7.0F, 0.0D, 4.0F, 12,
                        0xFFFFFF, MagicContent.RESOUND_SNAP));
            }
        });
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(400.0F - husk.getHealth() > 28.0F, "in the ring it took " + (400.0F - husk.getHealth()));
            helper.assertTrue(400.0F - aside.getHealth() < 14.0F, "aside of it, it took " + (400.0F - aside.getHealth()));
            helper.assertTrue(BurstService.live() == 0, BurstService.live() + " shells never ended");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_resound_12")
    public static void oneHandAndThenTheOtherCrossInWhatIsLookedAt(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-both-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 12));
        helper.runAtTickTime(4, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.LEFT_UP);
        });
        helper.runAtTickTime(8, () -> tap(player));
        helper.runAtTickTime(30, () -> {
            float took = 400.0F - husk.getHealth();
            helper.assertTrue(took > 7.0F * Crossing.TIMES, "in the ring of two snaps it took " + took);
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_resound_4")
    public static void aSnapInTimeSendsAnArrowBackAndOneOutOfTimeDoesNot(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-parry-test");
        Husk archer = husk(helper, new BlockPos(2, 1, 16));
        Arrow[] arrow = new Arrow[1];
        helper.runAtTickTime(4, () -> arrow[0] = arrow(helper, player, archer, 14.0D));
        helper.runAtTickTime(6, () -> tap(player));
        helper.runAtTickTime(9, () -> {
            helper.assertTrue(arrow[0].getOwner() == archer, "an arrow a dozen blocks off was stopped");
            arrow[0].discard();
            arrow[0] = arrow(helper, player, archer, 7.0D);
        });
        helper.runAtTickTime(16, () -> tap(player));
        helper.runAtTickTime(19, () -> {
            helper.assertTrue(arrow[0].isAlive() && arrow[0].getOwner() == player, "the arrow is still " + arrow[0].getOwner() + "'s");
            helper.assertTrue(arrow[0].getDeltaMovement().z > 1.0D, "it flies at " + arrow[0].getDeltaMovement());
            arrow[0].discard();
            done(helper, player);
        });
    }

    private static Arrow arrow(GameTestHelper helper, ServerPlayer player, Husk archer, double off) {
        Arrow arrow = new Arrow(helper.getLevel(), archer, new ItemStack(net.minecraft.world.item.Items.ARROW), null);
        arrow.setPos(player.getX(), player.getY() + 1.2D, player.getZ() + off);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(0.0D, 0.0D, -0.6D);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    // ---- the riff ----

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_resound_5")
    public static void aHandKeptDownPlaysTheRiffUntilItIsUp(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-riff-test");
        state(player).sound().setRiff(Riff.of(3, new int[] {Instrument.BASEDRUM.ordinal()}, new int[] {12}));
        Husk husk = husk(helper, new BlockPos(2, 1, 4));
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        float[] before = new float[1];
        helper.runAtTickTime(4, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            press(player, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(4 + 13, () -> {
            before[0] = husk.getHealth();
            helper.assertTrue(ResoundService.hands(player) == HandPair.LEFT, "the hands at it are " + ResoundService.hands(player));
            state(player).setMana(state(player).maxMana());
        });
        helper.runAtTickTime(34, () -> {
            helper.assertTrue(before[0] - husk.getHealth() > 12.0F, "played at, it took " + (before[0] - husk.getHealth()));
            helper.assertTrue(state(player).mana() < state(player).maxMana(), "playing is free");
            press(player, KinesisGesture.LEFT_UP);
        });
        helper.runAtTickTime(42, () -> before[0] = husk.getHealth());
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(husk.getHealth() >= before[0], "it plays on");
            helper.assertTrue(ResoundService.hands(player) == 0, "the hand never came back");
            done(helper, player);
        });
    }

    // ---- the clap ----

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_resound_6")
    public static void aClapThrowsWhatIsBeforeItAndNotWhatIsBehind(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-clap-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        Pig behind = helper.spawn(EntityType.PIG, new BlockPos(2, 2, -3));
        Vec3 stood = husk.position();
        helper.runAtTickTime(4, () -> {
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.RIGHT);
            press(player, KinesisGesture.LEFT_UP);
            press(player, KinesisGesture.RIGHT_UP);
            helper.assertTrue(ResoundService.hands(player) == HandPair.BOTH, "the hands at it are " + ResoundService.hands(player));
        });
        helper.runAtTickTime(4 + Feedback.APART + SoundGesture.CLAP.total() + 12, () -> {
            helper.assertTrue(400.0F - husk.getHealth() > 10.0F, "a clap took " + (400.0F - husk.getHealth()));
            helper.assertTrue(husk.position().distanceTo(stood) > 1.0D, "it was not thrown");
            helper.assertTrue(behind.getHealth() == behind.getMaxHealth(), "what is behind was struck");
            helper.assertTrue(ResoundService.hands(player) == 0, "the hands never came back");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_resound_7")
    public static void aThunderclapCrossesTheFieldAndACosmeticOneBreaksNothing(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-thunder-test");
        ApexService.terrainOverride(player, ApexTerrainMode.COSMETIC);
        Husk husk = husk(helper, new BlockPos(2, 1, 20));
        BlockPos pane = helper.absolutePos(new BlockPos(2, 2, 10));
        BlockState glass = Blocks.GLASS.defaultBlockState();
        helper.getLevel().setBlock(pane, glass, 2);
        helper.runAtTickTime(4, () -> ResoundService.debugClap(player, 1.0D));
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(400.0F - husk.getHealth() > 40.0F, "a Thunderclap took " + (400.0F - husk.getHealth()));
            helper.assertTrue(helper.getLevel().getBlockState(pane).equals(glass), "a cosmetic one broke " + helper.getLevel().getBlockState(pane));
            helper.getLevel().removeBlock(pane, false);
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "kinesis_resound_8")
    public static void aSoundHeldTooLongBreaksInTheHandsAndKillsNobody(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-break-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 5));
        for (int t = 5; t < 160; t += 5) {
            helper.runAtTickTime(t, () -> state(player).setMana(state(player).maxMana()));
        }
        helper.runAtTickTime(4, () -> {
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.RIGHT);
            state(player).setBarrier(0);
            player.setHealth(2.0F);
        });
        helper.runAtTickTime(4 + Feedback.APART + Feedback.FULL, () -> helper.assertTrue(ResoundService.hands(player) == HandPair.BOTH, "it ended early"));
        helper.runAtTickTime(4 + Feedback.APART + Feedback.BREAKS + 20, () -> {
            helper.assertTrue(ResoundService.hands(player) == 0, "it never broke");
            helper.assertTrue(ReadyHands.free(player) == 0, "the hands came through it");
            helper.assertTrue(player.isAlive() && player.getHealth() <= 2.0F, "its wielder has " + player.getHealth());
            helper.assertTrue(husk.getHealth() < 400.0F, "what was near felt nothing");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_resound_13")
    public static void aClapThatCannotBePaidForLeavesTheSnapAndItsClock(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-poor-test");
        helper.runAtTickTime(4, () -> {
            state(player).setBarrier(0);
            state(player).setMana(MagicContent.RESOUND_SNAP.baseManaCost() + 1);
            press(player, KinesisGesture.LEFT);
            int left = state(player).mana();
            press(player, KinesisGesture.RIGHT);
            helper.assertTrue(state(player).mana() <= left, "it was given back " + (state(player).mana() - left));
            helper.assertTrue(ResoundService.hands(player) == HandPair.LEFT, "the hands at it are " + ResoundService.hands(player));
        });
        helper.runAtTickTime(30, () -> done(helper, player));
    }

    // ---- the Hold ----

    private static void take(GameTestHelper helper, ServerPlayer player, Entity body) {
        KinesisHand.choose(player, KinesisHold.RESOUND);
        KinesisGameTests.look(player, body.getBoundingBox().getCenter());
        KinesisGameTests.press(helper, player, MagicContent.TELEKINESIS_5);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "kinesis_resound_9")
    public static void aForkedBodyRingsForItsWholeKindAndNoOther(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-fork-test");
        Husk held = husk(helper, new BlockPos(2, 1, 6));
        Husk kin = husk(helper, new BlockPos(4, 1, 12));
        Pig other = helper.spawn(EntityType.PIG, new BlockPos(0, 2, 12));
        helper.runAtTickTime(2, () -> take(helper, player, held));
        KinesisGameTests.keepHolding(helper, player, 10, 100);
        helper.runAtTickTime(34, () -> {
            press(player, KinesisGesture.LEFT);
            helper.assertTrue(KinesisHand.of(player).phase() == KinesisHand.Phase.FORK, "the phase is " + KinesisHand.of(player).phase());
        });
        helper.runAtTickTime(64, () -> {
            helper.assertTrue(held.getHealth() < 400.0F, "what was flicked felt nothing");
            helper.assertTrue(kin.getHealth() < 400.0F, "its kind felt nothing");
            helper.assertTrue(other.getHealth() == other.getMaxHealth(), "another kind rang");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_resound_10")
    public static void theNoteAThingCannotStandTakesItApart(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-shatter-test");
        Husk held = husk(helper, new BlockPos(2, 1, 6));
        int wanted = Resonance.noteOf(Kindred.kind(held));
        int steps = Math.abs(wanted - Resonance.START);
        helper.assertTrue(steps > 0, "a husk gives at the note it starts on");
        helper.runAtTickTime(2, () -> take(helper, player, held));
        KinesisGameTests.keepHolding(helper, player, 10, 160);
        helper.runAtTickTime(34, () -> {
            press(player, KinesisGesture.RIGHT);
            helper.assertTrue(KinesisHand.of(player).phase() == KinesisHand.Phase.RESONATE, "the phase is " + KinesisHand.of(player).phase());
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(held.isAlive(), "any note does");
            for (int i = 0; i < steps; i++) {
                press(player, wanted > Resonance.START ? KinesisGesture.FARTHER : KinesisGesture.NEARER);
            }
        });
        helper.runAtTickTime(60 + Resonance.GIVES + 6, () -> {
            helper.assertTrue(!held.isAlive(), "it stands its note: " + held.getHealth());
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_resound_11")
    public static void theHandsThatArePutAwayStopWhatTheyWereAt(GameTestHelper helper) {
        ServerPlayer player = sounder(helper, "resound-away-test");
        helper.runAtTickTime(4, () -> {
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(ResoundService.hands(player) == HandPair.BOTH, "there is nothing between them");
            ReadyHands.choose(player, HandStance.GUARD);
        });
        helper.runAtTickTime(28, () -> {
            helper.assertTrue(ResoundService.hands(player) == 0, "they ring on in another stance");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ThunderclapEntity.class, player.getBoundingBox().inflate(120.0D)).isEmpty(), "and clapped");
            done(helper, player);
        });
    }
}

package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The powers of the Hold wheel against a real level; the stage is {@link KinesisGameTests}'s. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class KinesisHoldGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private KinesisHoldGameTests() {}

    private static PlayerMagicState state(ServerPlayer caster) {
        return caster.getData(MagicalAttachments.MAGIC_STATE);
    }

    /** A hand up on {@code body} at tick 2 with {@code hold} chosen, kept up until {@code until}. */
    private static void grab(GameTestHelper helper, ServerPlayer caster, MagicSkillDefinition rung, KinesisHold hold, Entity body, int until) {
        helper.runAtTickTime(2, () -> {
            KinesisHand.choose(caster, hold);
            KinesisGameTests.look(caster, body.getBoundingBox().getCenter());
            KinesisGameTests.press(helper, caster, rung);
        });
        KinesisGameTests.keepHolding(helper, caster, 10, until);
    }

    private static void both(GameTestHelper helper, ServerPlayer caster, Entity second) {
        helper.runAtTickTime(6, () -> {
            KinesisGameTests.look(caster, second.getBoundingBox().getCenter());
            caster.setShiftKeyDown(true);
        });
        helper.runAtTickTime(9, () -> {
            caster.setShiftKeyDown(false);
            holds(helper, caster, 2);
        });
    }

    private static void holds(GameTestHelper helper, ServerPlayer caster, int things) {
        KinesisHand hand = KinesisHand.of(caster);
        helper.assertTrue(hand != null && hand.heldThings() == things, "the hand holds " + (hand == null ? "nothing" : hand.heldThings()));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_launch")
    public static void aLaunchThrowsWithNoSwingAndOpensTheHand(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-launch-test", MagicContent.TELEKINESIS_3);
        for (int x = -4; x <= 8; x++) {
            for (int y = 2; y <= 10; y++) {
                helper.setBlock(new BlockPos(x, y, 16), Blocks.STONE);
            }
        }
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 6));
        grab(helper, caster, MagicContent.TELEKINESIS_3, KinesisHold.CAST, husk, 30);
        helper.runAtTickTime(4, () -> caster.setXRot(-8.0F));
        helper.runAtTickTime(20, () -> KinesisHand.gesture(caster, KinesisGesture.LEFT));
        helper.runAtTickTime(24, () -> helper.assertTrue(KinesisHand.of(caster) == null, "a launch opens the hand"));
        helper.runAtTickTime(28, () -> helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth() - 4.0F, "the wall cost it " + (husk.getMaxHealth() - husk.getHealth())
                    + KinesisGameTests.ticking(helper, husk));
            KinesisGameTests.force(helper, false);
        }));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_whirl")
    public static void aWhirlStrikesWhatItPassesAndFliesWhenTheButtonComesUp(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-whirl-test", MagicContent.TELEKINESIS);
        Husk held = KinesisGameTests.husk(helper, new BlockPos(2, 1, 5));
        Husk beside = KinesisGameTests.husk(helper, new BlockPos(5, 1, 0));
        grab(helper, caster, MagicContent.TELEKINESIS, KinesisHold.CAST, held, 80);
        helper.runAtTickTime(12, () -> KinesisHand.gesture(caster, KinesisGesture.RIGHT));
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(beside.getHealth() < beside.getMaxHealth(), "nothing it passed was struck" + KinesisGameTests.ticking(helper, beside));
            double off = held.position().subtract(caster.position()).horizontalDistance();
            helper.assertTrue(off > 1.5D && off < 5.0D, "it is whirled " + off + " off");
            helper.assertTrue(KinesisHand.of(caster).phase() == KinesisHand.Phase.WHIRL, "it stopped by itself");
            caster.setXRot(-20.0F);
            KinesisHand.gesture(caster, KinesisGesture.RIGHT_UP);
        });
        helper.runAtTickTime(68, () -> {
            helper.assertTrue(KinesisHand.of(caster) == null, "the hand is still up");
            double off = held.position().subtract(caster.position()).horizontalDistance();
            helper.assertTrue(off > 5.0D, "let go, it went " + off);
            KinesisGameTests.release(caster);
            KinesisGameTests.done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_shake")
    public static void aShakeTakesWhatItCarriesOnceAndItsGoodEffects(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-shake-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 5));
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        husk.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        husk.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 4000, 1));
        grab(helper, caster, MagicContent.TELEKINESIS_3, KinesisHold.WRING, husk, 60);
        helper.runAtTickTime(12, () -> KinesisHand.gesture(caster, KinesisGesture.LEFT));
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(husk.getMainHandItem().isEmpty(), "it still has its sword");
            AABB stage = new AABB(helper.absolutePos(new BlockPos(-6, 0, -4))).minmax(new AABB(helper.absolutePos(new BlockPos(10, 14, 24))));
            int loose = helper.getLevel().getEntitiesOfClass(ItemEntity.class, stage, item -> item.getItem().is(Items.IRON_SWORD)).size();
            int kept = caster.getInventory().countItem(Items.IRON_SWORD);
            helper.assertTrue(loose + kept == 1, "one sword became " + loose + " loose and " + kept + " kept");
            helper.assertTrue(!husk.hasEffect(MobEffects.DAMAGE_RESISTANCE), "it kept its resistance");
            MobEffectInstance taken = caster.getEffect(MobEffects.DAMAGE_RESISTANCE);
            helper.assertTrue(taken != null && taken.getDuration() <= 1200, "the wielder took " + taken);
            holds(helper, caster, 1);
            KinesisGameTests.release(caster);
            KinesisGameTests.done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_pour")
    public static void whatAilsTheWielderIsPouredIntoTheBody(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-pour-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 5));
        grab(helper, caster, MagicContent.TELEKINESIS_3, KinesisHold.WRING, husk, 60);
        helper.runAtTickTime(12, () -> {
            caster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 1));
            // Poison is nothing to the undead, so it stays where it is.
            caster.addEffect(new MobEffectInstance(MobEffects.POISON, 600, 0));
            KinesisHand.gesture(caster, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(18, () -> {
            helper.assertTrue(!caster.hasEffect(MobEffects.WEAKNESS) && husk.hasEffect(MobEffects.WEAKNESS), "the weakness was not poured");
            helper.assertTrue(caster.hasEffect(MobEffects.POISON) && !husk.hasEffect(MobEffects.POISON), "the poison went nowhere");
            KinesisGameTests.release(caster);
            KinesisGameTests.done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_pour_refused")
    public static void whatTheBodyCannotTakeIsRefusedForNothing(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-pour-refused-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 5));
        grab(helper, caster, MagicContent.TELEKINESIS_3, KinesisHold.WRING, husk, 20);
        helper.runAtTickTime(12, () -> {
            caster.addEffect(new MobEffectInstance(MobEffects.POISON, 600, 0));
            int mana = state(caster).mana();
            KinesisHand.gesture(caster, KinesisGesture.RIGHT);
            helper.assertTrue(state(caster).mana() == mana && KinesisHand.of(caster).phase() == KinesisHand.Phase.HOLD,
                    "poison that a husk cannot take was paid for");
            KinesisGameTests.release(caster);
            KinesisGameTests.done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_seen_through")
    public static void aPowerThatWasPaidForOutlastsTheKey(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-through-test", MagicContent.TELEKINESIS_2);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 5));
        grab(helper, caster, MagicContent.TELEKINESIS_2, KinesisHold.CRUSH, husk, 12);
        helper.runAtTickTime(14, () -> {
            KinesisHand.gesture(caster, KinesisGesture.LEFT);
            KinesisGameTests.release(caster);
        });
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(!husk.isAlive(), "the clench was called back with " + husk.getHealth() + " left");
            helper.assertTrue(KinesisHand.of(caster) == null, "the hand stayed up with no key");
            KinesisGameTests.done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_drink_life")
    public static void lifeDrunkHealsTheWielderAndStopsWithTheButton(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-life-test", MagicContent.TELEKINESIS_2);
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 5));
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60.0D);
        pig.setHealth(60.0F);
        grab(helper, caster, MagicContent.TELEKINESIS_2, KinesisHold.DRAIN, pig, 80);
        float[] seen = new float[2];
        helper.runAtTickTime(12, () -> {
            caster.setHealth(8.0F);
            caster.getFoodData().setFoodLevel(6);
            KinesisHand.gesture(caster, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(pig.getHealth() < 58.0F && caster.getHealth() > 8.5F, "the pig has " + pig.getHealth() + " and the wielder " + caster.getHealth());
            holds(helper, caster, 1);
            KinesisHand.gesture(caster, KinesisGesture.LEFT_UP);
        });
        helper.runAtTickTime(48, () -> {
            seen[0] = pig.getHealth();
            helper.assertTrue(KinesisHand.of(caster).phase() == KinesisHand.Phase.HOLD, "it is still drinking");
        });
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(pig.getHealth() >= seen[0], "it went on drinking with the button up");
            KinesisGameTests.release(caster);
            KinesisGameTests.done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_drink_mana")
    public static void aBodyHasOnlySoMuchManaAndTheUndeadNoLife(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-mana-test", MagicContent.TELEKINESIS_2);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 5));
        grab(helper, caster, MagicContent.TELEKINESIS_2, KinesisHold.DRAIN, husk, 11);
        helper.runAtTickTime(12, () -> {
            state(caster).setMana(50);
            KinesisHand.gesture(caster, KinesisGesture.LEFT);
            helper.assertTrue(KinesisHand.of(caster).phase() == KinesisHand.Phase.HOLD, "there is no life in a husk");
            helper.assertTrue(state(caster).mana() == 50, "a refusal cost " + (50 - state(caster).mana()));
            helper.assertTrue(ManaWell.left(caster, husk) == 10, "a husk has " + ManaWell.left(caster, husk));
            KinesisHand.gesture(caster, KinesisGesture.RIGHT);
        });
        for (int t = 13; t < 70; t += 8) {
            helper.runAtTickTime(t, () -> com.efkrdnz.magical.magic.cast.HoldService.setHeld(caster, 0, true));
        }
        helper.runAtTickTime(65, () -> {
            helper.assertTrue(ManaWell.left(caster, husk) == 0, "it has " + ManaWell.left(caster, husk) + " left");
            helper.assertTrue(KinesisHand.of(caster) != null && KinesisHand.of(caster).phase() == KinesisHand.Phase.HOLD, "it drinks from a dry body");
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "drinking mana hurt it");
            KinesisGameTests.release(caster);
            KinesisGameTests.done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_knock")
    public static void aKnockHurtsBothAndKeepsBoth(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-knock-test", MagicContent.TELEKINESIS_3);
        Husk first = KinesisGameTests.husk(helper, new BlockPos(1, 1, 7));
        Husk second = KinesisGameTests.husk(helper, new BlockPos(4, 1, 7));
        grab(helper, caster, MagicContent.TELEKINESIS_3, KinesisHold.RAM, first, 60);
        helper.runAtTickTime(4, () -> {
            int mana = state(caster).mana();
            KinesisHand.gesture(caster, KinesisGesture.LEFT);
            helper.assertTrue(KinesisHand.of(caster).phase() == KinesisHand.Phase.HOLD && state(caster).mana() == mana, "one thing was knocked together");
        });
        both(helper, caster, second);
        helper.runAtTickTime(20, () -> KinesisHand.gesture(caster, KinesisGesture.LEFT));
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(first.getHealth() < first.getMaxHealth() && second.getHealth() < second.getMaxHealth(),
                    "the knock left " + first.getHealth() + " and " + second.getHealth());
            helper.assertTrue(first.isAlive() && second.isAlive(), "a knock killed outright");
            holds(helper, caster, 2);
            KinesisGameTests.release(caster);
            KinesisGameTests.done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_batter")
    public static void aBatterStrikesWhatIsAimedAtAndComesBack(GameTestHelper helper) {
        ServerPlayer caster = KinesisGameTests.caster(helper, "kinesis-batter-test", MagicContent.TELEKINESIS_3);
        Husk held = KinesisGameTests.husk(helper, new BlockPos(2, 1, 5));
        Husk target = KinesisGameTests.husk(helper, new BlockPos(8, 1, 14));
        grab(helper, caster, MagicContent.TELEKINESIS_3, KinesisHold.RAM, held, 60);
        helper.runAtTickTime(6, () -> caster.setXRot(-25.0F));
        helper.runAtTickTime(20, () -> {
            KinesisGameTests.look(caster, target.getBoundingBox().getCenter());
            KinesisHand.gesture(caster, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(50, () -> {
            float dealt = target.getMaxHealth() - target.getHealth();
            float paid = held.getMaxHealth() - held.getHealth();
            helper.assertTrue(dealt > 4.0F, "the target lost " + dealt + KinesisGameTests.ticking(helper, target));
            helper.assertTrue(paid > 0.0F && paid < dealt, "what was swung lost " + paid + " to the target's " + dealt);
            holds(helper, caster, 1);
            double off = held.position().distanceTo(caster.position());
            helper.assertTrue(off < 10.0D, "it did not come back: " + off);
            KinesisGameTests.release(caster);
            KinesisGameTests.done(helper);
        });
    }
}

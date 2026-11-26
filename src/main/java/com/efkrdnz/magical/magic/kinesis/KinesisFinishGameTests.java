package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.kinesis.finish.Grip;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Finishers against a real level: whose death is put off, what is true of it while it is, and when it dies for real. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class KinesisFinishGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    /** A punch thrown on this tick has landed by {@code THROWN + LANDS}. */
    private static final int THROWN = 5;
    private static final int LANDS = 8;

    private KinesisFinishGameTests() {}

    private static ServerPlayer brawler(GameTestHelper helper, String name) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, MagicContent.TELEKINESIS_3);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setSprinting(false);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setOnGround(true);
        ReadyHands.forget(player.getUUID());
        ReadyHands.choose(player, HandStance.BRAWL);
        return player;
    }

    private static Husk dying(GameTestHelper helper, BlockPos at) {
        Husk husk = KinesisGameTests.husk(helper, at);
        husk.setHealth(0.5F);
        return husk;
    }

    private static void punch(ServerPlayer player, LivingEntity at) {
        KinesisGameTests.look(player, at.getBoundingBox().getCenter());
        KinesisHand.gesture(player, KinesisGesture.LEFT);
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        ReadyHands.forget(player.getUUID());
        KinesisGameTests.done(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_finish_1")
    public static void aKillingBlowPutsTheDeathOffAndThenDealsIt(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "finish-kill-test");
        Husk husk = dying(helper, new BlockPos(2, 1, 2));
        helper.runAtTickTime(THROWN, () -> punch(player, husk));
        helper.runAtTickTime(THROWN + LANDS, () -> {
            helper.assertTrue(husk.isAlive() && FinishService.has(husk), "the blow killed it on the spot, or missed" + KinesisGameTests.ticking(helper, husk));
            helper.assertTrue(husk.isNoAi() && HeldEntityService.get(husk) != null, "it is not held still");
            helper.assertTrue(ReadyHands.free(player) == 0, "the hands are not at work");
        });
        helper.runAtTickTime(THROWN + LANDS + 12, () -> {
            husk.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 50.0F);
            helper.assertTrue(husk.isAlive(), "somebody else killed a body that was in the hands");
            helper.assertTrue(husk.position().distanceTo(player.position()) < 5.0D && husk.getY() > player.getY() + 0.05D, "it was not brought to the hands");
            boolean hurt = player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(husk), 4.0F);
            helper.assertTrue(!hurt, "a body in the hands hurt somebody");
        });
        helper.runAtTickTime(THROWN + LANDS + Grip.BOTH.climax() + 3, () -> {
            helper.assertTrue(husk.isDeadOrDying() && husk.isRemoved() && !FinishService.has(husk), "it did not die at the climax");
            helper.assertTrue(husk.getLastHurtByMob() == player, "nobody is to blame for it");
        });
        helper.runAtTickTime(THROWN + LANDS + Grip.BOTH.total() + 6, () -> {
            helper.assertTrue(ReadyHands.free(player) == HandPair.BOTH, "the hands did not come back");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_finish_2")
    public static void aBlowThatDoesNotKillIsJustABlow(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "finish-none-test");
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 2));
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200.0D);
        husk.setHealth(200.0F);
        helper.runAtTickTime(THROWN, () -> punch(player, husk));
        helper.runAtTickTime(THROWN + LANDS, () -> {
            helper.assertTrue(husk.getHealth() < 200.0F && !FinishService.has(husk), "a blow it survived began a finisher");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_finish_3")
    public static void aSecondPressHurriesItAndASmallBodyTakesOneHand(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "finish-hurry-test");
        Chicken chicken = EntityType.CHICKEN.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
        chicken.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 2.0D, 2.5D)));
        chicken.setNoAi(true);
        chicken.setHealth(0.5F);
        helper.getLevel().addFreshEntity(chicken);
        helper.runAtTickTime(THROWN, () -> punch(player, chicken));
        helper.runAtTickTime(THROWN + LANDS, () -> {
            helper.assertTrue(FinishService.has(chicken), "the blow did not begin one" + KinesisGameTests.ticking(helper, chicken));
            helper.assertTrue(ReadyHands.free(player) == HandPair.RIGHT, "a chicken took both hands");
        });
        helper.runAtTickTime(THROWN + LANDS + 6, () -> {
            KinesisHand.gesture(player, KinesisGesture.LEFT);
            helper.assertTrue(chicken.isDeadOrDying(), "pressing again did not hurry it");
        });
        helper.runAtTickTime(THROWN + LANDS + 24, () -> {
            helper.assertTrue(ReadyHands.free(player) == HandPair.BOTH, "the hand stayed at it");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_finish_4")
    public static void aDeathBoughtBackAtTheClimaxIsASparing(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "finish-spare-test");
        Husk husk = dying(helper, new BlockPos(2, 1, 2));
        java.util.function.Consumer<LivingDeathEvent> saving = event -> {
            if (event.getEntity() == husk) {
                event.setCanceled(true);
                husk.setHealth(6.0F);
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingDeathEvent.class, saving);
        helper.runAtTickTime(THROWN, () -> punch(player, husk));
        helper.runAtTickTime(THROWN + LANDS + Grip.BOTH.climax() + 3, () -> {
            NeoForge.EVENT_BUS.unregister(saving);
            helper.assertTrue(husk.isAlive() && !husk.isRemoved() && husk.getHealth() == 6.0F, "what saved it did not save it");
            helper.assertTrue(!FinishService.has(husk) && HeldEntityService.get(husk) == null, "it is still held");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_finish_5")
    public static void aWielderWhoDiesTakesItWithThem(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "finish-orphan-test");
        Husk husk = dying(helper, new BlockPos(2, 1, 2));
        helper.runAtTickTime(THROWN, () -> punch(player, husk));
        helper.runAtTickTime(THROWN + LANDS, () -> {
            helper.assertTrue(FinishService.has(husk), "the blow did not begin one" + KinesisGameTests.ticking(helper, husk));
            player.setHealth(0.0F);
        });
        helper.runAtTickTime(THROWN + LANDS + 4, () -> {
            helper.assertTrue(husk.isDeadOrDying() && !FinishService.has(husk), "it is waiting for hands that are gone");
            player.setHealth(20.0F);
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_finish_6")
    public static void aSlamKillsThereAndThen(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "finish-slam-test");
        Husk a = dying(helper, new BlockPos(2, 1, 2));
        Husk b = dying(helper, new BlockPos(3, 1, 3));
        helper.runAtTickTime(THROWN, () -> {
            player.setXRot(40.0F);
            KinesisHand.gesture(player, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(THROWN + 1, () -> KinesisHand.gesture(player, KinesisGesture.RIGHT));
        helper.runAtTickTime(THROWN + 20, () -> {
            helper.assertTrue(a.isDeadOrDying() && b.isDeadOrDying(), "a slam left one standing: " + a.getHealth() + " and " + b.getHealth());
            helper.assertTrue(!FinishService.has(a) && !FinishService.has(b), "a slam put a death off");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_finish_9")
    public static void whatOneBlowKillsDiesTogether(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "finish-group-test");
        Husk a = dying(helper, new BlockPos(2, 1, 2));
        Husk b = dying(helper, new BlockPos(2, 1, 2));
        Husk c = dying(helper, new BlockPos(2, 1, 2));
        helper.runAtTickTime(THROWN, () -> punch(player, a));
        helper.runAtTickTime(THROWN + LANDS, () -> {
            helper.assertTrue(FinishService.has(a) && FinishService.has(b) && FinishService.has(c), "one blow did not take all three");
            helper.assertTrue(ReadyHands.free(player) == 0, "the hands are not at work");
        });
        helper.runAtTickTime(THROWN + LANDS + 14, () -> {
            helper.assertTrue(a.isAlive() && b.isAlive() && c.isAlive(), "they did not wait");
            helper.assertTrue(a.distanceTo(b) > 0.9F && b.distanceTo(c) > 0.9F && a.distanceTo(c) > 0.9F, "they are in one another");
        });
        helper.runAtTickTime(THROWN + LANDS + Grip.BOTH.climax() + 3, () -> {
            helper.assertTrue(a.isRemoved() && b.isRemoved() && c.isRemoved() && !FinishService.has(a), "they did not die at the climax");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_finish_8")
    public static void aHeldBodyGoesWithTheWielder(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "finish-follow-test");
        Husk husk = dying(helper, new BlockPos(2, 1, 2));
        helper.runAtTickTime(THROWN, () -> {
            player.setYRot(0.0F);
            FinishService.stage(player, java.util.List.of(husk), FinishService.Way.HANDS);
        });
        helper.runAtTickTime(THROWN + 10, () -> {
            net.minecraft.world.phys.Vec3 at = husk.position().subtract(player.position());
            helper.assertTrue(at.z > 0.6D && at.x < -0.3D, "a right hand's body is not ahead and to the right: " + at);
            player.setYRot(180.0F);
        });
        helper.runAtTickTime(THROWN + 13, () -> {
            net.minecraft.world.phys.Vec3 at = husk.position().subtract(player.position());
            helper.assertTrue(husk.isAlive() && at.z < -0.6D && at.x > 0.3D, "it did not come round with them: " + at);
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_finish_7")
    public static void whatTheHandsHaveNoTimeForDiesAtOnce(GameTestHelper helper) {
        ServerPlayer player = brawler(helper, "finish-two-test");
        Husk a = dying(helper, new BlockPos(2, 1, 2));
        Husk b = dying(helper, new BlockPos(3, 1, 2));
        helper.runAtTickTime(THROWN, () -> {
            FinishService.stage(player, java.util.List.of(a), FinishService.Way.HANDS);
            helper.assertTrue(FinishService.has(a), "staging one did not begin it");
            helper.assertTrue(FinishService.stage(player, java.util.List.of(b), FinishService.Way.HANDS) == 0, "two at once");
        });
        helper.runAtTickTime(THROWN + 2, () -> {
            // Both hands are at it: the next button hurries, and does not punch.
            KinesisHand.gesture(player, KinesisGesture.RIGHT);
            helper.assertTrue(a.isAlive() && b.isAlive(), "too soon to hurry");
        });
        helper.runAtTickTime(THROWN + 50, () -> {
            helper.assertTrue(a.isDeadOrDying() && b.isAlive(), "the press during it was a punch as well");
            done(helper, player);
        });
    }
}

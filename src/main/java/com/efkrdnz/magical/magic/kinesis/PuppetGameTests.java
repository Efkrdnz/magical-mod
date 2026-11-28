package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.StringService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Puppeteer against a real level: a string goes into a body and draws it in, one in a wall stops a fall, a tight one cuts what
 * crosses it and spares what it is in, and none is left in anything once its wielder is gone.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class PuppetGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final ResourceLocation SLOWED = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "puppet_strings");

    private PuppetGameTests() {}

    private static ServerPlayer puppeteer(GameTestHelper helper, String name) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, MagicContent.TELEKINESIS_5);
        state(player).setAuthority(AuthorityContent.MIND);
        state(player).setMana(state(player).maxMana());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setOnGround(true);
        ReadyHands.forget(player.getUUID());
        ReadyHands.choose(player, HandStance.PUPPETEER);
        helper.assertTrue(ReadyHands.out(player), "choosing the stance did not call the hands");
        return player;
    }

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    private static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = KinesisGameTests.husk(helper, at);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0D);
        husk.setHealth(40.0F);
        return husk;
    }

    /** A click, let go of at once. */
    private static void tap(ServerPlayer player) {
        KinesisHand.gesture(player, KinesisGesture.RIGHT);
        KinesisHand.gesture(player, KinesisGesture.RIGHT_UP);
    }

    private static boolean isSlowed(Husk husk) {
        return husk.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(SLOWED) != null;
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        ReadyHands.forget(player.getUUID());
        StringService.letGo(player.getUUID());
        helper.getLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(60.0D), husk -> KinesisGameTests.isOurs(helper, husk)).forEach(Entity::discard);
        KinesisGameTests.done(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_puppet_1")
    public static void aStringGoesIntoABodyAndDrawsItIn(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-hook-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 10));
        double[] was = new double[1];
        // Nothing is moved outside ticking chunks, and the test server does not wait for its own to tick.
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(husk.tickCount > 2, "the husk has not ticked" + KinesisGameTests.ticking(helper, husk)))
                .thenExecute(() -> {
                    KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
                    tap(player);
                })
                .thenIdle(7)
                .thenExecute(() -> {
                    helper.assertTrue(StringService.hooked(player) == 1, StringService.hooked(player) + " strings are in something");
                    helper.assertTrue(isSlowed(husk), "what is strung is no slower");
                    was[0] = husk.distanceTo(player);
                    for (int i = 0; i < 3; i++) {
                        KinesisHand.gesture(player, KinesisGesture.NEARER);
                    }
                })
                .thenIdle(31)
                .thenExecute(() -> {
                    helper.assertTrue(husk.distanceTo(player) < was[0] - 3.0D, "it came from " + was[0] + " to " + husk.distanceTo(player) + KinesisGameTests.ticking(helper, husk));
                    ReadyHands.dismiss(player);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(StringService.hooked(player) == 0, "the hands are away and a string is still in it");
                    helper.assertFalse(isSlowed(husk), "it is let go of and still slow");
                    done(helper, player);
                });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_puppet_2")
    public static void aStringInAWallIsAFallThatNeverEnds(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-wall-test");
        for (int x = -3; x <= 7; x++) {
            for (int y = 2; y <= 9; y++) {
                helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, y, 9)), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        helper.runAtTickTime(2, () -> {
            KinesisGameTests.look(player, Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 7, 9))));
            tap(player);
        });
        helper.runAtTickTime(9, () -> {
            helper.assertTrue(StringService.hooked(player) == 1, "the string is not in the wall");
            player.fallDistance = 9.0F;
        });
        helper.runAtTickTime(11, () -> {
            helper.assertTrue(player.fallDistance == 0.0F, "hanging from it is still a fall of " + player.fallDistance);
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_puppet_3")
    public static void aTightStringCutsWhatCrossesItAndSparesWhatItIsIn(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-wire-test");
        Husk end = husk(helper, new BlockPos(2, 1, 10));
        Husk crossed = husk(helper, new BlockPos(5, 1, 5));
        crossed.setNoAi(true);
        Vec3[] at = new Vec3[1];
        String[] seen = new String[1];
        helper.runAtTickTime(2, () -> {
            KinesisGameTests.look(player, end.getBoundingBox().getCenter());
            tap(player);
        });
        helper.runAtTickTime(9, () -> {
            helper.assertTrue(StringService.hooked(player) == 1, "the string is not in it");
            end.setNoAi(true);
            at[0] = end.position();
        });
        helper.onEachTick(() -> {
            long now = helper.getTick();
            if (now >= 12 && now < 30 && at[0] != null) {
                // Out to the side and away, faster than a wire lets pass.
                at[0] = at[0].add(1.1D, 0.0D, 0.05D);
                end.setPos(at[0]);
                end.setDeltaMovement(Vec3.ZERO);
            }
            if (now == 25) {
                seen[0] = StringService.describe(player);
            }
        });
        helper.runAtTickTime(44, () -> {
            float lost = 40.0F - crossed.getHealth();
            helper.assertTrue(lost > 0.0F || !crossed.isAlive(), "the wire went through it and it lost nothing: " + crossed.getBoundingBox() + " " + seen[0]);
            helper.assertTrue(lost <= 24.5F, "it was cut more than once: " + lost);
            helper.assertTrue(end.getHealth() == 40.0F, "what the string is in was cut by it: " + end.getHealth());
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "kinesis_puppet_4")
    public static void noneIsLeftInAnythingOnceItsWielderIsDead(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-death-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 8));
        helper.runAtTickTime(2, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            tap(player);
        });
        helper.runAtTickTime(9, () -> {
            helper.assertTrue(StringService.hooked(player) == 1, "the string is not in it");
            player.kill(helper.getLevel());
        });
        helper.runAtTickTime(11, () -> {
            helper.assertTrue(StringService.hooked(player) == 0, "a dead wielder still has it on a string");
            helper.assertFalse(isSlowed(husk), "it is still slowed by a dead wielder's string");
            done(helper, player);
        });
    }
}

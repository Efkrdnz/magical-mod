package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.puppet.CradleEntity;
import com.efkrdnz.magical.entity.puppet.GreatPuppetEntity;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicPrice;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.puppet.CradleWeb;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.GreatPuppetService;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.StringService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The third part of the Puppeteer against a real level: Cat's Cradle cuts what is in front of it and dices what it
 * kills, and the Great Puppet stands up out of the ground, comes down when its strings are cut, and gives the ground
 * back when it is let go of before it stood. Every test is its own batch: a giant reaches twelve blocks round.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class PuppetSpectacleGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private PuppetSpectacleGameTests() {}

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

    private static Husk husk(GameTestHelper helper, BlockPos at, float health) {
        Husk husk = KinesisGameTests.husk(helper, at);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0D);
        husk.setHealth(health);
        return husk;
    }

    /** Both buttons tapped together. */
    private static void cradle(ServerPlayer player) {
        KinesisHand.gesture(player, KinesisGesture.LEFT);
        KinesisHand.gesture(player, KinesisGesture.RIGHT);
        KinesisHand.gesture(player, KinesisGesture.LEFT_UP);
        KinesisHand.gesture(player, KinesisGesture.RIGHT_UP);
    }

    private static GreatPuppetEntity raise(GameTestHelper helper, ServerPlayer player) {
        GreatPuppetService.ready(player);
        boolean[] raised = new boolean[1];
        MagicPrice.waiving(player, () -> raised[0] = GreatPuppetService.raise(player));
        helper.assertTrue(raised[0], "nothing stood up out of the floor");
        GreatPuppetEntity giant = GreatPuppetService.giant(player);
        helper.assertTrue(giant != null, "it stood up and is nowhere");
        return giant;
    }

    /** Of the floor's top layer over the disc it is taken from, how much is gone. */
    private static int taken(GameTestHelper helper) {
        int gone = 0;
        for (int x = -6; x <= 10; x++) {
            for (int z = 4; z <= 24; z++) {
                if (helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(x, 1, z))).isAir()) {
                    gone++;
                }
            }
        }
        return gone;
    }

    /** Takes away only what this test made: tests run side by side, and a neighbour's husk is not this test's. */
    private static void done(GameTestHelper helper, ServerPlayer player, Entity... mine) {
        ReadyHands.forget(player.getUUID());
        StringService.letGo(player.getUUID());
        GreatPuppetEntity giant = GreatPuppetService.giant(player);
        if (giant != null) {
            giant.discard();
        }
        helper.getLevel().getEntitiesOfClass(CradleEntity.class, helper.getBounds().inflate(GreatPuppetEntity.RADIUS + 8.0D)).forEach(Entity::discard);
        for (Entity entity : mine) {
            entity.discard();
        }
        KinesisGameTests.done(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_puppet_9")
    public static void theCradleCutsWhatIsInFrontOfIt(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-cradle-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 7), 40.0F);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(husk.tickCount > 2, "the husk has not ticked" + KinesisGameTests.ticking(helper, husk)))
                .thenExecute(() -> {
                    cradle(player);
                    helper.assertTrue(!helper.getLevel().getEntitiesOfClass(CradleEntity.class, player.getBoundingBox().inflate(4.0D)).isEmpty(),
                            "both buttons tapped together threw no web");
                })
                .thenIdle(CradleWeb.TICKS + 2)
                .thenExecute(() -> {
                    helper.assertTrue(husk.isAlive(), "a husk of 40 died of a cut of 25");
                    helper.assertTrue(husk.getHealth() < 40.0F, "the web went through the husk and left it whole");
                    helper.assertTrue(state(player).mana() < state(player).maxMana(), "the cradle cost nothing");
                    done(helper, player, husk);
                });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_puppet_10")
    public static void theCradleDicesWhatItKills(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-dice-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 7), 6.0F);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(husk.tickCount > 2, "the husk has not ticked" + KinesisGameTests.ticking(helper, husk)))
                .thenExecute(() -> cradle(player))
                .thenWaitUntil(() -> helper.assertFalse(husk.isAlive(), "the web never killed it"))
                .thenExecute(() -> done(helper, player, husk));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "kinesis_puppet_11")
    public static void theGiantStandsAndComesDownWhenItsStringsAreCut(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-giant-test");
        GreatPuppetEntity[] giant = new GreatPuppetEntity[1];
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> giant[0] = raise(helper, player))
                .thenIdle(GreatPuppetEntity.GATHER + 4)
                .thenExecute(() -> {
                    helper.assertTrue(giant[0].isAlive() && giant[0].isStanding(), "it never stood");
                    helper.assertTrue(taken(helper) > 40, "it stood on ground it never took: " + taken(helper));
                    helper.assertTrue(giant[0].cutStrings(8) == 8, "eight strings were not cut");
                })
                .thenIdle(GreatPuppetEntity.DOWN + 6)
                .thenExecute(() -> {
                    helper.assertFalse(giant[0].isAlive(), "with eight strings gone it still stands");
                    helper.assertFalse(GreatPuppetService.has(player), "its wielder still has it");
                    done(helper, player);
                });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_puppet_12")
    public static void letGoOfAsItGathersItGivesTheGroundBack(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-gather-test");
        GreatPuppetEntity[] giant = new GreatPuppetEntity[1];
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> giant[0] = raise(helper, player))
                .thenIdle(GreatPuppetEntity.GATHER / 2)
                .thenExecute(() -> {
                    helper.assertTrue(taken(helper) > 0, "half way through gathering it has taken nothing");
                    GreatPuppetService.released(player, HandPair.LEFT);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertFalse(giant[0].isAlive(), "let go of, it gathers on");
                    helper.assertTrue(taken(helper) == 0, "let go of, it kept " + taken(helper) + " of the floor");
                    helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(2, 1, 14))).is(Blocks.STONE),
                            "the middle of the floor did not come back as stone");
                    done(helper, player);
                });
    }
}

package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.puppet.BoulderEntity;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.puppet.Puppetry;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.PuppetWork;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.StringService;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.Ties;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.BitSet;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The second half of the Puppeteer against a real level: a worked husk strikes another for its wielder, a jerk kills, a
 * hung body is drawn up off its feet, a knot keeps what it ties within its length, and a hung boulder drops on what
 * walks under it and gives its blocks back.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class PuppetWorkGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private PuppetWorkGameTests() {}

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

    /** A string into what is looked at, a click let go of at once. */
    private static void string(ServerPlayer player, Entity body) {
        KinesisGameTests.look(player, body.getBoundingBox().getCenter());
        KinesisHand.gesture(player, KinesisGesture.RIGHT);
        KinesisHand.gesture(player, KinesisGesture.RIGHT_UP);
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        ReadyHands.forget(player.getUUID());
        StringService.letGo(player.getUUID());
        Ties.letGo(player.getUUID());
        helper.getLevel().getEntitiesOfClass(Entity.class, player.getBoundingBox().inflate(60.0D),
                entity -> entity instanceof Husk husk ? KinesisGameTests.isOurs(helper, husk)
                        : entity instanceof BoulderEntity
                        // Only the stone a boulder here is made of: a neighbour's falling blocks are its own to count.
                        || entity instanceof FallingBlockEntity block && block.getBlockState().is(Blocks.STONE)).forEach(Entity::discard);
        KinesisGameTests.done(helper);
    }

    private static boolean somethingUnder(GameTestHelper helper, BoulderEntity boulder) {
        AABB under = boulder.getBoundingBox().inflate(Puppetry.UNDER + boulder.radius(), 0.0D, Puppetry.UNDER + boulder.radius())
                .expandTowards(0.0D, -Puppetry.HANG_REACH, 0.0D);
        return !helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, under, Entity::isAlive).isEmpty();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "kinesis_puppet_5")
    public static void aWorkedHuskStrikesAnotherForItsWielder(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-work-test");
        Husk puppet = husk(helper, new BlockPos(2, 1, 6), 40.0F);
        Husk other = husk(helper, new BlockPos(2, 1, 9), 40.0F);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(puppet.tickCount > 2 && other.tickCount > 2, "the husks have not ticked" + KinesisGameTests.ticking(helper, puppet)))
                .thenExecute(() -> string(player, puppet))
                .thenIdle(7)
                .thenExecute(() -> {
                    helper.assertTrue(StringService.hooked(player) == 1, "the string is not in it: " + StringService.describe(player));
                    KinesisGameTests.look(player, other.getBoundingBox().getCenter());
                    KinesisHand.gesture(player, KinesisGesture.RIGHT);
                })
                .thenIdle(Puppetry.WORK_AFTER + 2)
                .thenExecute(() -> helper.assertTrue(PuppetWork.isWorked(puppet), "kept down, the button did not take it up: " + PuppetWork.describe(player)))
                .thenWaitUntil(() -> helper.assertTrue(other.getHealth() < 40.0F, "the puppet never struck: it is " + puppet.distanceTo(other) + " from it"))
                .thenExecute(() -> {
                    helper.assertTrue(other.getLastHurtByMob() == player, "the blow was not its wielder's but " + other.getLastHurtByMob());
                    KinesisHand.gesture(player, KinesisGesture.RIGHT_UP);
                })
                .thenIdle(Puppetry.HANGS + 2)
                .thenExecute(() -> {
                    helper.assertFalse(PuppetWork.isWorked(puppet), "let go of, it is still worked");
                    helper.assertFalse(puppet.isNoAi(), "let go of, it does not think for itself again");
                    done(helper, player);
                });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_puppet_6")
    public static void aJerkTakesItUpAndThrowsItDownDead(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-jerk-test");
        Husk puppet = husk(helper, new BlockPos(2, 1, 6), 6.0F);
        double[] was = new double[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(puppet.tickCount > 2, "the husk has not ticked" + KinesisGameTests.ticking(helper, puppet)))
                .thenExecute(() -> string(player, puppet))
                .thenIdle(7)
                .thenExecute(() -> KinesisHand.gesture(player, KinesisGesture.RIGHT))
                .thenIdle(Puppetry.WORK_AFTER + 2)
                .thenExecute(() -> {
                    helper.assertTrue(PuppetWork.isWorked(puppet), "it was never taken up: " + PuppetWork.describe(player));
                    was[0] = puppet.getY();
                    player.setShiftKeyDown(true);
                    KinesisHand.gesture(player, KinesisGesture.RIGHT_UP);
                    player.setShiftKeyDown(false);
                })
                .thenIdle(Puppetry.JERK_DOWN - 1)
                .thenExecute(() -> helper.assertTrue(puppet.getY() > was[0] + 1.5D, "it was not jerked up: " + (puppet.getY() - was[0])))
                // The finisher holds a death for its show; it dies at the climax.
                .thenWaitUntil(() -> helper.assertFalse(puppet.isAlive(), "thrown down, it lived on " + puppet.getHealth()))
                .thenExecute(() -> {
                    helper.assertTrue(StringService.hooked(player) == 0, "a string is still in what was jerked off them");
                    done(helper, player);
                });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_puppet_7")
    public static void aHungBodyIsDrawnUpAndAKnotKeepsItsLength(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-hang-test");
        Husk hung = husk(helper, new BlockPos(0, 1, 6), 40.0F);
        Husk knotted = husk(helper, new BlockPos(4, 1, 6), 40.0F);
        double[] was = new double[1];
        Vec3 post = Vec3.atCenterOf(helper.absolutePos(new BlockPos(4, 1, 8)));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hung.tickCount > 2 && knotted.tickCount > 2, "the husks have not ticked" + KinesisGameTests.ticking(helper, hung)))
                .thenExecute(() -> {
                    was[0] = hung.getY();
                    helper.assertTrue(Ties.hang(player, List.of(hung), false) == 1, "it was not hung");
                    helper.assertTrue(Ties.knot(player, List.of(knotted), null, post) == 1, "it was not tied");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(hung.getY() > was[0] + 2.0D, "a hung body is only " + (hung.getY() - was[0]) + " off its feet");
                    helper.assertTrue(Ties.isTied(hung) && Ties.isTied(knotted), "a tie let go: " + Ties.describe(player));
                    knotted.push(0.0D, 0.0D, -7.0D);
                    knotted.hurtMarked = true;
                })
                .thenIdle(8)
                .thenExecute(() -> {
                    double far = knotted.getBoundingBox().getCenter().distanceTo(post);
                    helper.assertTrue(far < 4.5D, "the knot let it go " + far + " from where it is tied");
                    Ties.letGo(player.getUUID());
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertFalse(Ties.isTied(hung), "let go of, it still hangs");
                    helper.assertFalse(hung.isNoGravity(), "let go of, it does not fall");
                    done(helper, player);
                });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_puppet_8")
    public static void aHungBoulderDropsOnWhatComesUnderItAndGivesItsBlocksBack(GameTestHelper helper) {
        ServerPlayer player = puppeteer(helper, "puppet-boulder-test");
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 9, 8)));
        List<BlockState> stone = Collections.nCopies(8, Blocks.STONE.defaultBlockState());
        BitSet kept = new BitSet();
        kept.set(0, 8);
        BoulderEntity[] boulder = new BoulderEntity[1];
        Husk[] under = new Husk[1];
        helper.startSequence()
                .thenExecute(() -> {
                    helper.assertTrue(Ties.hangBoulder(player, at, stone, kept), "the boulder was not hung");
                    List<BoulderEntity> found = helper.getLevel().getEntitiesOfClass(BoulderEntity.class, new AABB(at, at).inflate(4.0D));
                    helper.assertFalse(found.isEmpty(), "no boulder stands where it was hung");
                    boulder[0] = found.getFirst();
                })
                .thenIdle(10)
                // Batches run side by side and spill past their templates, so a neighbour's husk may well be under it.
                .thenExecute(() -> helper.assertTrue(boulder[0].isAlive() && (boulder[0].isHung() || somethingUnder(helper, boulder[0])),
                        "with nothing under it, it fell"))
                .thenExecute(() -> under[0] = husk(helper, new BlockPos(2, 1, 8), 40.0F))
                .thenWaitUntil(() -> helper.assertTrue(under[0].getHealth() < 40.0F, "it never came down on the husk: hung " + boulder[0].isHung()
                        + ", " + boulder[0].position().subtract(under[0].position())))
                .thenExecute(() -> {
                    boulder[0].crumble();
                    int blocks = helper.getLevel().getEntitiesOfClass(FallingBlockEntity.class, boulder[0].getBoundingBox().inflate(4.0D)).size();
                    helper.assertTrue(blocks == 8, blocks + " of its 8 blocks came back");
                    done(helper, player);
                });
    }
}

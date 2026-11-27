package com.efkrdnz.magical.magic.kinesis;

import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.both;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.done;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.husk;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.left;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.present;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.press;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.right;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.state;
import static com.efkrdnz.magical.magic.kinesis.SwordhandGameTests.wielder;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.steel.LongCutEntity;
import com.efkrdnz.magical.entity.steel.PincushionEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.kinesis.steel.BlockSword;
import com.efkrdnz.magical.magic.kinesis.steel.LongCut;
import com.efkrdnz.magical.magic.kinesis.steel.PinPose;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.steel.DrawnSword;
import com.efkrdnz.magical.magic.skill.kinesis.steel.Guests;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService;
import com.efkrdnz.magical.magic.sword.SwordService;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Long Cut, Draw and Pincushion against a real level: swords that are never two, ground that is never copied, and what comes of being stopped halfway. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class SwordhandFeatsGameTests {
    private static final String TEMPLATE = SwordhandGameTests.TEMPLATE;

    private SwordhandFeatsGameTests() {}

    private static LongCutEntity longCut(GameTestHelper helper, ServerPlayer player) {
        return helper.getLevel().getEntitiesOfClass(LongCutEntity.class, player.getBoundingBox().inflate(40.0D)).stream()
                .filter(cut -> cut.ownerId() == player.getId() && cut.isAlive()).findFirst().orElse(null);
    }

    private static void down(ServerPlayer player) {
        press(player, KinesisGesture.RIGHT);
        press(player, KinesisGesture.LEFT);
    }

    private static void letGo(ServerPlayer player) {
        press(player, KinesisGesture.LEFT_UP);
        press(player, KinesisGesture.RIGHT_UP);
    }

    private static int stones(GameTestHelper helper) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 0, -4)), helper.absolutePos(new BlockPos(4, 1, 24)))) {
            count += helper.getLevel().getBlockState(pos).is(Blocks.STONE) ? 1 : 0;
        }
        return count;
    }

    // ---- the Long Cut ----

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "kinesis_swordhand_l")
    public static void heldDownEverySwordGrowsIntoOneAndItsFallPartsTheLand(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-long-test", SwordhandGameTests.SIX);
        Husk husk = husk(helper, new BlockPos(2, 1, 8));
        Husk aside = husk(helper, new BlockPos(6, 1, 8));
        int[] whole = new int[1];
        helper.runAtTickTime(14, () -> {
            player.setYRot(0.0F);
            player.setXRot(0.0F);
            whole[0] = stones(helper);
            down(player);
        });
        for (int t = 20; t < 80; t += 10) {
            helper.runAtTickTime(t, () -> state(player).setMana(state(player).maxMana()));
        }
        helper.runAtTickTime(60, () -> {
            LongCutEntity cut = longCut(helper, player);
            helper.assertTrue(cut != null && cut.arms().size() == 6, "what grows is " + (cut == null ? "nothing" : "of " + cut.arms().size()));
            helper.assertTrue(present(player) == 0, present(player) + " swords stand beside it");
            double charge = cut.charge(0.0F);
            helper.assertTrue(charge > 0.3D && charge < 0.5D, "after some forty ticks it is " + charge + " grown");
            helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) < 0.05D, "it weighs nothing");
            letGo(player);
        });
        helper.runAtTickTime(62, () -> helper.assertTrue(longCut(helper, player) != null && longCut(helper, player).cut() != null, "it did not fall"));
        helper.runAtTickTime(64 + LongCut.HANGS + LongCut.FALL, () -> {
            helper.assertTrue(husk.getHealth() < 380.0F, "it fell on somebody and took " + (400.0F - husk.getHealth()));
            helper.assertTrue(aside.getHealth() == 400.0F, "and on somebody beside it");
            helper.assertTrue(present(player) == 0, "its swords came home with it");
        });
        helper.runAtTickTime(110, () -> {
            int gone = whole[0] - stones(helper);
            helper.assertTrue(gone > 12 && gone < LongCut.CAP, "it cut " + gone + " blocks of the stage");
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(2, 1, 2));
            helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.09D, "it still weighs on its wielder");
            helper.assertTrue(state(player).isSkillOnCooldown(MagicContent.SWORDHAND_LONG_CUT.id()), "its clock does not run");
        });
        helper.runAtTickTime(140, () -> {
            helper.assertTrue(longCut(helper, player) == null, "it is still there");
            aside.discard();
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 90, batch = "kinesis_swordhand_m")
    public static void stoppedHalfwayItGivesEverySwordBack(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-long-stop-test", SwordhandGameTests.SIX);
        helper.runAtTickTime(14, () -> down(player));
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(longCut(helper, player) != null, "it never grew");
            ReadyHands.dismiss(player);
        });
        helper.runAtTickTime(46, () -> {
            helper.assertTrue(longCut(helper, player) == null, "it grows in hands that are not there");
            helper.assertTrue(present(player) == 6, present(player) + " of six came back");
            helper.assertFalse(state(player).isSkillOnCooldown(MagicContent.SWORDHAND_LONG_CUT.id()), "and its clock runs");
            helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.09D, "and it weighs on its wielder");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 90, batch = "kinesis_swordhand_n")
    public static void letGoAtOnceItIsTheHostStill(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-long-tap-test", SwordhandGameTests.SIX);
        helper.runAtTickTime(14, () -> {
            both(player);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(longCut(helper, player) == null, "a tap grew a blade");
            helper.assertTrue(present(player) == 0, present(player) + " stand with four in the Host");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_swordhand_u")
    public static void whoeverIsUnderItMayAnswerAndThenNothingIsCut(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-counter-test", SwordhandGameTests.SIX);
        Husk husk = husk(helper, new BlockPos(2, 1, 8));
        int[] whole = new int[1];
        helper.runAtTickTime(14, () -> {
            whole[0] = stones(helper);
            down(player);
        });
        for (int t = 20; t < 80; t += 10) {
            helper.runAtTickTime(t, () -> state(player).setMana(state(player).maxMana()));
        }
        helper.runAtTickTime(70, () -> letGo(player));
        helper.runAtTickTime(74, () -> {
            LongCutEntity cut = longCut(helper, player);
            helper.assertTrue(cut != null && cut.counterPower() >= MagicContent.SWORDHAND_LONG_CUT.tier(), "there is nothing to answer");
            cut.onCountered(helper.getLevel(), player, MagicContent.SOVEREIGN_AEGIS, cut.position());
        });
        helper.runAtTickTime(110, () -> {
            helper.assertTrue(husk.getHealth() == 400.0F && stones(helper) == whole[0], "it cut for all that");
            helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.09D, "and weighs on its wielder");
            done(helper, player);
        });
    }

    // ---- Draw ----

    private static void hold(GameTestHelper helper, ServerPlayer player, Entity at) {
        state(player).setKinesisHold(KinesisHold.SWORDHAND.name());
        KinesisGameTests.look(player, at.getBoundingBox().getCenter());
        KinesisGameTests.press(helper, player, MagicContent.TELEKINESIS_5);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_swordhand_o")
    public static void aCreatureHasOneSwordInItAndItIsAGuest(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-draw-test", SwordhandGameTests.SIX);
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        helper.runAtTickTime(14, () -> hold(helper, player, husk));
        KinesisGameTests.keepHolding(helper, player, 20, 100);
        helper.runAtTickTime(22, () -> press(player, KinesisGesture.LEFT));
        helper.runAtTickTime(30, () -> helper.assertTrue(Guests.count(player) == 0 && husk.getHealth() == 400.0F, "it was out before it was pulled"));
        helper.runAtTickTime(54, () -> {
            helper.assertTrue(Guests.count(player) == 1, Guests.count(player) + " guests came of one creature");
            helper.assertTrue(husk.getHealth() < 400.0F, "it cost it nothing");
            helper.assertTrue(KinesisHand.of(player) != null && KinesisHand.of(player).heldThings() == 1, "the hand let go of it");
            state(player).setSkillCooldown(MagicContent.SWORDHAND_DRAW.id(), 0);
            press(player, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(95, () -> {
            helper.assertTrue(Guests.count(player) == 1, "a second sword came out of it");
            KinesisGameTests.release(player);
        });
        helper.runAtTickTime(100, () -> {
            for (int i = 0; i < 8; i++) {
                if (DrawnSword.of(right(player)) == null) {
                    press(player, KinesisGesture.FARTHER);
                }
            }
            ItemStack sword = DrawnSword.of(right(player)) != null ? right(player) : left(player);
            helper.assertTrue(DrawnSword.of(sword) != null && DrawnSword.of(sword).entity() == husk.getId(), "no hand takes it: " + right(player) + ", " + left(player));
            SwordService.sheathe(player, state(player));
        });
        helper.runAtTickTime(104, () -> {
            helper.assertTrue(Guests.count(player) == 0, "it outlives the formation");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_swordhand_p")
    public static void groundBecomesASwordAndIsNeverTwoOfItself(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-ground-test", SwordhandGameTests.SIX);
        Husk husk = husk(helper, new BlockPos(2, 1, 5));
        List<BlockState> states = new ArrayList<>();
        BitSet theirs = new BitSet();
        for (int i = 0; i < 20; i++) {
            states.add((i < 5 ? Blocks.GOLD_BLOCK : Blocks.DIRT).defaultBlockState());
        }
        theirs.set(0, 5);
        double[] speed = new double[1];
        // What is about before it: the box reaches past this test's own floor, and the tests beside it leave things there.
        int[] before = new int[2];
        helper.runAtTickTime(14, () -> {
            before[0] = loose(helper, player, Blocks.GOLD_BLOCK);
            before[1] = loose(helper, player, Blocks.DIRT);
            speed[0] = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            helper.assertTrue(SwordhandService.wield(player, states, theirs), "it would not be taken");
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(DrawnSword.isGround(right(player)) && left(player).isEmpty(), "the hands hold " + right(player) + " and " + left(player));
            helper.assertTrue(present(player) == 6, "a sword was lent beside it");
            helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed[0], "it weighs nothing");
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.LEFT_UP);
        });
        helper.runAtTickTime(62, () -> {
            double took = 400.0F - husk.getHealth();
            helper.assertTrue(took > BlockSword.of(20).hit(), "a blow of it took " + took);
            ReadyHands.dismiss(player);
        });
        helper.runAtTickTime(120, () -> {
            helper.assertTrue(right(player).isEmpty() && player.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed[0], "it was not let go of");
            int gold = loose(helper, player, Blocks.GOLD_BLOCK) - before[0];
            int dirt = loose(helper, player, Blocks.DIRT) - before[1];
            helper.assertTrue(gold == 5, "five blocks of gold were theirs and " + gold + " came of them");
            helper.assertTrue(dirt == 0, "ground that was only lent came back as " + dirt);
            done(helper, player);
        });
    }

    /** Of a block, every one standing round the stage and every one lying or falling near the wielder. */
    private static int loose(GameTestHelper helper, ServerPlayer player, net.minecraft.world.level.block.Block block) {
        AABB near = player.getBoundingBox().inflate(20.0D);
        int count = helper.getLevel().getEntitiesOfClass(ItemEntity.class, near, item -> item.getItem().is(block.asItem())).stream()
                .mapToInt(item -> item.getItem().getCount()).sum();
        count += helper.getLevel().getEntitiesOfClass(FallingBlockEntity.class, near, falling -> falling.getBlockState().is(block)).size();
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-12, 0, -8)), helper.absolutePos(new BlockPos(16, 12, 24)))) {
            count += helper.getLevel().getBlockState(pos).is(block) ? 1 : 0;
        }
        return count;
    }

    private static int gold(GameTestHelper helper, ServerPlayer player) {
        AABB near = player.getBoundingBox().inflate(24.0D);
        int gold = helper.getLevel().getEntitiesOfClass(ItemEntity.class, near, item -> item.getItem().is(Blocks.GOLD_BLOCK.asItem())).stream()
                .mapToInt(item -> item.getItem().getCount()).sum();
        gold += helper.getLevel().getEntitiesOfClass(FallingBlockEntity.class, near, block -> block.getBlockState().is(Blocks.GOLD_BLOCK)).size();
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-14, 0, -10)), helper.absolutePos(new BlockPos(18, 14, 26)))) {
            gold += helper.getLevel().getBlockState(pos).is(Blocks.GOLD_BLOCK) ? 1 : 0;
        }
        return gold;
    }

    private static void groundOutOfTheHold(GameTestHelper helper, String name, ApexTerrainMode mode) {
        ServerPlayer player = wielder(helper, name, SwordhandGameTests.SIX);
        ApexService.terrainOverride(player, mode);
        for (int x = 0; x < 5; x++) {
            for (int y = 2; y < 6; y++) {
                for (int z = 6; z < 9; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.GOLD_BLOCK);
                }
            }
        }
        helper.runAtTickTime(14, () -> {
            state(player).setKinesisHold(KinesisHold.SWORDHAND.name());
            KinesisGameTests.look(player, Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 3, 6))));
            KinesisGameTests.press(helper, player, MagicContent.TELEKINESIS_5);
        });
        KinesisGameTests.keepHolding(helper, player, 20, 70);
        helper.runAtTickTime(34, () -> press(player, KinesisGesture.LEFT));
        helper.runAtTickTime(75, () -> {
            helper.assertTrue(DrawnSword.isGround(right(player)), "the hands hold " + right(player));
            ReadyHands.dismiss(player);
            KinesisGameTests.release(player);
        });
        helper.runAtTickTime(150, () -> {
            int gold = gold(helper, player);
            helper.assertTrue(mode == ApexTerrainMode.LASTING ? gold == 60 : gold <= 60, "sixty blocks of gold are " + gold);
            helper.assertTrue(mode == ApexTerrainMode.LASTING || helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(24.0D),
                    item -> item.getItem().is(Blocks.GOLD_BLOCK.asItem())).isEmpty(), "ground that was only lent is an item");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_swordhand_s")
    public static void groundTakenForGoodComesBackBlockForBlock(GameTestHelper helper) {
        groundOutOfTheHold(helper, "swordhand-lasting-test", ApexTerrainMode.LASTING);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_swordhand_t")
    public static void groundThatIsLentIsNobodysToKeep(GameTestHelper helper) {
        groundOutOfTheHold(helper, "swordhand-borrowed-test", ApexTerrainMode.BORROWED);
    }

    // ---- Pincushion ----

    private static PincushionEntity pins(GameTestHelper helper, ServerPlayer player) {
        return helper.getLevel().getEntitiesOfClass(PincushionEntity.class, player.getBoundingBox().inflate(40.0D)).stream()
                .filter(pins -> pins.ownerId() == player.getId() && pins.isAlive()).findFirst().orElse(null);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 220, batch = "kinesis_swordhand_q")
    public static void everySwordThatStandsGoesIntoWhatIsHeldAndOutAgain(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-pin-test", SwordhandGameTests.SIX);
        Husk husk = husk(helper, new BlockPos(2, 1, 7));
        double[] at = new double[3];
        helper.runAtTickTime(14, () -> hold(helper, player, husk));
        KinesisGameTests.keepHolding(helper, player, 20, 60);
        helper.runAtTickTime(22, () -> press(player, KinesisGesture.RIGHT));
        helper.runAtTickTime(26, () -> {
            helper.assertTrue(pins(helper, player) != null && pins(helper, player).arms().size() == 6, "they are not on their way");
            helper.assertTrue(present(player) == 0, present(player) + " stand beside those on their way");
            helper.assertTrue(husk.getHealth() == 400.0F, "they are in before they are in");
        });
        helper.runAtTickTime(26 + PinPose.IN, () -> {
            at[0] = husk.getHealth();
            at[1] = husk.getY();
            helper.assertTrue(at[0] < 380.0D, "six swords took " + (400.0D - at[0]));
            helper.assertTrue(KinesisHand.of(player) == null, "the hand is still on it");
            helper.assertTrue(present(player) == 0, "they are in it and round the wielder");
        });
        helper.runAtTickTime(60 + PinPose.IN, () -> {
            helper.assertTrue(Math.abs(husk.getY() - at[1]) < 0.3D, "it did not stay: " + (husk.getY() - at[1]));
            helper.assertTrue(husk.getHealth() >= at[0] - 1.0D, "they go on cutting");
        });
        helper.runAtTickTime(40 + PinPose.IN + PinPose.STAYS, () -> {
            helper.assertTrue(husk.getHealth() < at[0] - 4.0D, "they came out of it for nothing");
            helper.assertTrue(husk.getY() < at[1] + 0.2D, "it is held after they are out");
        });
        helper.runAtTickTime(60 + PinPose.IN + PinPose.STAYS, () -> {
            helper.assertTrue(pins(helper, player) == null, "they are still seen");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 90, batch = "kinesis_swordhand_r")
    public static void letGoOfBeforeTheyAreInTheyAreHomeAgain(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-pin-stop-test", SwordhandGameTests.SIX);
        Husk husk = husk(helper, new BlockPos(2, 1, 7));
        helper.runAtTickTime(14, () -> hold(helper, player, husk));
        helper.runAtTickTime(22, () -> press(player, KinesisGesture.RIGHT));
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(pins(helper, player) != null, "they never set out");
            SwordService.sheathe(player, state(player));
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(husk.getHealth() == 400.0F, "they went in for all that");
            KinesisGameTests.release(player);
            SwordService.draw(player, state(player));
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(present(player) >= 4, present(player) + " of six stand");
            done(helper, player);
        });
    }
}

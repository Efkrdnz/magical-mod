package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.SpaceArsenalStorage;
import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.apex.ApexMatter;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.kinesis.rend.RendPush;
import com.efkrdnz.magical.magic.kinesis.rend.Squeeze;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.rend.PocketExits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Rend Hold and the squeeze against a real level: what goes away and what does not, what is somewhere else, and a wall that never leaves its wielder outside. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class RendHoldGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    /** After a press: it has been through, and the hands are done. */
    private static final int PUSHED = RendPush.OVER + 4;

    private RendHoldGameTests() {}

    private static ServerPlayer holder(GameTestHelper helper, String name) {
        ServerPlayer player = RendGameTests.render(helper, name);
        KinesisHand.choose(player, KinesisHold.REND);
        return player;
    }

    private static void grab(GameTestHelper helper, ServerPlayer player, Vec3 at) {
        KinesisGameTests.look(player, at);
        KinesisGameTests.press(helper, player, MagicContent.TELEKINESIS_5);
    }

    private static void grab(GameTestHelper helper, ServerPlayer player, Entity entity) {
        grab(helper, player, entity.getBoundingBox().getCenter());
    }

    private static void stow(ServerPlayer player) {
        KinesisHand.gesture(player, KinesisGesture.LEFT);
    }

    private static void fold(ServerPlayer player) {
        KinesisHand.gesture(player, KinesisGesture.RIGHT);
    }

    private static ItemEntity lay(GameTestHelper helper, ItemStack stack) {
        Vec3 at = helper.absoluteVec(new Vec3(2.5D, 3.2D, 5.5D));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack);
        item.setDeltaMovement(Vec3.ZERO);
        item.setNoGravity(true);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static void finish(GameTestHelper helper, ServerPlayer player) {
        KinesisGameTests.release(player);
        player.setShiftKeyDown(false);
        RendGameTests.done(helper, player);
    }

    // ---- stow ----

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_rend_13")
    public static void whatIsStowedIsInTheStorageAndWhatDoesNotFitIsStillHeld(GameTestHelper helper) {
        ServerPlayer player = holder(helper, "rend-stow-test");
        ItemEntity first = lay(helper, new ItemStack(Items.DIAMOND, 5));
        ItemEntity[] second = new ItemEntity[1];
        KinesisGameTests.keepHolding(helper, player, 10, 100);
        helper.runAtTickTime(2, () -> grab(helper, player, first));
        helper.runAtTickTime(6, () -> stow(player));
        helper.runAtTickTime(6 + PUSHED, () -> {
            helper.assertTrue(SpaceArsenalStorage.of(player).countItem(Items.DIAMOND) == 5, "stored " + SpaceArsenalStorage.of(player).countItem(Items.DIAMOND));
            helper.assertTrue(!first.isAlive(), "it is out here as well");
            helper.assertTrue(KinesisHand.of(player) == null, "an empty hand is still up");
            SpaceArsenalStorage storage = SpaceArsenalStorage.of(player);
            for (int slot = 1; slot < storage.getContainerSize(); slot++) {
                storage.setItem(slot, new ItemStack(Items.STONE_SWORD));
            }
            storage.getItem(0).setCount(SpaceArsenalStorage.SLOT_CAPACITY - 2);
            second[0] = lay(helper, new ItemStack(Items.DIAMOND, 5));
            grab(helper, player, second[0]);
        });
        helper.runAtTickTime(40, () -> {
            RendGameTests.state(player).setSkillCooldown(MagicContent.REND_STOW.id(), 0);
            stow(player);
        });
        helper.runAtTickTime(40 + PUSHED, () -> {
            helper.assertTrue(SpaceArsenalStorage.of(player).countItem(Items.DIAMOND) == SpaceArsenalStorage.SLOT_CAPACITY, "not filled up");
            helper.assertTrue(second[0].isAlive() && second[0].getItem().getCount() == 3, "what did not fit is " + second[0].getItem());
            helper.assertTrue(KinesisHand.of(player) != null && KinesisHand.of(player).heldThings() == 1, "what did not fit was let go of");
            second[0].discard();
            finish(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_rend_14")
    public static void groundThatIsLentComesToNothing(GameTestHelper helper) {
        ServerPlayer player = holder(helper, "rend-lent-test");
        helper.setBlock(new BlockPos(2, 2, 6), Blocks.GOLD_BLOCK);
        KinesisGameTests.keepHolding(helper, player, 10, 60);
        helper.runAtTickTime(2, () -> grab(helper, player, Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 6)))));
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(KinesisHand.of(player) != null && KinesisHand.of(player).heldBlocks() > 0, "no ground came up");
            stow(player);
            helper.assertTrue(KinesisHand.of(player).phase() == KinesisHand.Phase.HOLD, "it stows ground that is only lent");
        });
        helper.runAtTickTime(12 + PUSHED, () -> {
            helper.assertTrue(SpaceArsenalStorage.of(player).isEmpty(), "lent ground was kept");
            finish(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_rend_15")
    public static void groundThatLastsIsKeptBlockForBlockAndMatterIsNot(GameTestHelper helper) {
        ServerPlayer player = holder(helper, "rend-ground-test");
        ApexService.terrainOverride(player, ApexTerrainMode.LASTING);
        BlockPos gold = new BlockPos(2, 4, 6);
        BlockPos emerald = new BlockPos(3, 4, 6);
        helper.setBlock(gold, Blocks.GOLD_BLOCK);
        helper.setBlock(emerald, Blocks.EMERALD_BLOCK);
        helper.setBlock(new BlockPos(1, 4, 6), Blocks.BUDDING_AMETHYST);
        helper.setBlock(new BlockPos(2, 5, 6), Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE));
        ApexMatter.get(helper.getLevel()).add(helper.absolutePos(emerald), Blocks.EMERALD_BLOCK.defaultBlockState());
        KinesisGameTests.keepHolding(helper, player, 10, 60);
        helper.runAtTickTime(2, () -> grab(helper, player, Vec3.atCenterOf(helper.absolutePos(gold))));
        helper.runAtTickTime(14, () -> {
            helper.assertBlockNotPresent(Blocks.GOLD_BLOCK, gold);
            helper.assertBlockNotPresent(Blocks.EMERALD_BLOCK, emerald);
            stow(player);
        });
        helper.runAtTickTime(14 + PUSHED, () -> {
            SpaceArsenalStorage storage = SpaceArsenalStorage.of(player);
            helper.assertTrue(storage.countItem(Items.GOLD_BLOCK) == 1, "one gold block came to " + storage.countItem(Items.GOLD_BLOCK));
            helper.assertTrue(storage.countItem(Items.EMERALD_BLOCK) == 0, "matter was kept");
            helper.assertTrue(storage.countItem(Items.BUDDING_AMETHYST) == 0, "what nobody can have was kept");
            helper.assertTrue(storage.countItem(Items.OAK_SLAB) == 2, "two slabs came to " + storage.countItem(Items.OAK_SLAB));
            ApexMatter.get(helper.getLevel()).remove(helper.absolutePos(emerald));
            finish(helper, player);
        });
    }

    // ---- into the room ----

    /** The room of this wielder, standing in the level the test is in. */
    private static Vec3 room(GameTestHelper helper, ServerPlayer player) {
        SpacePocketService.testLevel = helper.getLevel();
        return SpacePocketService.prepare(player, helper.getLevel(), player.position(), 0.0F, 0.0F);
    }

    /** Its chunks come when they come, and the test server does not wait a tick out. */
    private static void awaitRoom(GameTestHelper helper, ServerPlayer player, Vec3 room) {
        helper.assertTrue(SpacePocketService.isRoomThere(player) && helper.getLevel().isPositionEntityTicking(BlockPos.containing(room.add(0.0D, 0.0D, -16.0D))),
                "the room is not there yet");
    }

    private static void keepRoom(GameTestHelper helper, ServerPlayer player) {
        helper.onEachTick(() -> {
            if (SpacePocketService.testLevel != null) {
                SpacePocketService.isRoomThere(player);
            }
        });
    }

    private static List<Mob> pigs(GameTestHelper helper, Vec3 room, int many) {
        List<Mob> pigs = new ArrayList<>();
        for (int i = 0; i < many; i++) {
            Pig pig = new Pig(EntityType.PIG, helper.getLevel());
            pig.setPos(room.x + i % 8 - 4, room.y, room.z + i / 8 - 4);
            pig.setNoAi(true);
            helper.getLevel().addFreshEntity(pig);
            pigs.add(pig);
        }
        return pigs;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3000, batch = "kinesis_rend_16")
    public static void aCreatureGoesToTheRoomAndThereIsRoomForSixteen(GameTestHelper helper) {
        ServerPlayer player = holder(helper, "rend-room-test");
        Vec3 room = room(helper, player);
        keepRoom(helper, player);
        KinesisGameTests.keepHolding(helper, player, 10, 3000);
        List<Mob> pigs = new ArrayList<>();
        Husk[] husks = new Husk[2];
        helper.startSequence().thenWaitUntil(() -> awaitRoom(helper, player, room)).thenExecute(() -> {
            pigs.addAll(pigs(helper, room, 15));
            husks[0] = KinesisGameTests.husk(helper, new BlockPos(2, 1, 6));
        }).thenIdle(4).thenExecute(() -> grab(helper, player, husks[0])).thenIdle(6).thenExecute(() -> stow(player)).thenIdle(PUSHED + 2).thenExecute(() -> {
            helper.assertTrue(husks[0].isAlive() && husks[0].position().distanceTo(room) < 30.0D, "it is " + husks[0].position() + ", the room " + room);
            helper.assertTrue(husks[0].isPersistenceRequired(), "it would despawn there");
            helper.assertTrue(SpacePocketService.creatures(player) == 16, "there are " + SpacePocketService.creatures(player));
            husks[1] = KinesisGameTests.husk(helper, new BlockPos(2, 1, 6));
        }).thenIdle(4).thenExecute(() -> grab(helper, player, husks[1])).thenIdle(6).thenExecute(() -> {
            RendGameTests.state(player).setSkillCooldown(MagicContent.REND_STOW.id(), 0);
            stow(player);
            helper.assertTrue(KinesisHand.of(player).phase() == KinesisHand.Phase.STOW, "the second was not pushed");
        }).thenIdle(PUSHED + 2).thenExecute(() -> {
            helper.assertTrue(KinesisHand.of(player) != null && KinesisHand.of(player).heldThings() == 1, "the seventeenth is not in the hand");
            helper.assertTrue(SpacePocketService.creatures(player) == 16, "a seventeenth went in");
            pigs.forEach(Entity::discard);
            husks[0].discard();
            husks[1].discard();
            SpacePocketService.testLevel = null;
            finish(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3000, batch = "kinesis_rend_17")
    public static void onlyWhatAHandLetsGoOfLeavesByTheDoor(GameTestHelper helper) {
        ServerPlayer player = holder(helper, "rend-exit-test");
        Vec3 home = player.position();
        Vec3 room = room(helper, player);
        Vec3 door = room.add(0.0D, 1.0D, -16.0D);
        List<Mob> pigs = new ArrayList<>();
        player.teleportTo(room.x, room.y + 0.1D, room.z);
        keepRoom(helper, player);
        helper.startSequence().thenWaitUntil(() -> awaitRoom(helper, player, room)).thenExecute(() -> pigs.addAll(pigs(helper, room, 2))).thenIdle(4).thenExecute(() -> {
            helper.assertTrue(SpacePocketService.inOwnRoom(player), "the wielder is not in their room");
            pigs.get(0).teleportTo(door.x, door.y - 1.0D, door.z);
            pigs.get(1).teleportTo(door.x + 0.5D, door.y - 1.0D, door.z);
            PocketExits.letGo(player, pigs.get(1));
        }).thenIdle(6).thenExecute(() -> {
            helper.assertTrue(pigs.get(0).position().distanceTo(door) < 4.0D, "a pig walked out");
            helper.assertTrue(pigs.get(1).position().distanceTo(home) < 6.0D, "what was let go of is at " + pigs.get(1).position());
            helper.assertTrue(!PocketExits.mayLeave(pigs.get(1)), "it may go out twice");
            player.teleportTo(home.x, home.y, home.z);
            pigs.forEach(Entity::discard);
            SpacePocketService.testLevel = null;
            finish(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3000, batch = "kinesis_rend_18")
    public static void aPlayerIsNotFoldedAndIsLedBackFromTheRoom(GameTestHelper helper) {
        ServerPlayer player = holder(helper, "rend-taker-test");
        Vec3 room = room(helper, player);
        ServerPlayer taken = GameTestPlayers.another(helper, new BlockPos(2, 2, 6), "rend-taken-test");
        Vec3[] from = new Vec3[1];
        keepRoom(helper, player);
        KinesisGameTests.keepHolding(helper, player, 10, 3000);
        helper.startSequence().thenWaitUntil(() -> awaitRoom(helper, player, room)).thenExecute(() -> grab(helper, player, taken)).thenIdle(4).thenExecute(() -> {
            fold(player);
            helper.assertTrue(KinesisHand.of(player) != null && KinesisHand.of(player).phase() == KinesisHand.Phase.HOLD, "a player was folded");
            stow(player);
            helper.assertTrue(KinesisHand.of(player).phase() == KinesisHand.Phase.STOW, "an enemy was not taken");
        }).thenIdle(4).thenExecute(() -> from[0] = taken.position()).thenIdle(PUSHED).thenExecute(() -> {
            helper.assertTrue(taken.position().distanceTo(room) < 30.0D, "they are at " + taken.position());
            Vec3 door = room.add(0.0D, 1.0D, -16.0D);
            taken.teleportTo(door.x, door.y, door.z);
        }).thenIdle(10).thenExecute(() -> {
            helper.assertTrue(taken.position().distanceTo(from[0]) < 4.0D, "they were led to " + taken.position() + " and not " + from[0]);
            SpacePocketService.testLevel = null;
            finish(helper, player);
        });
    }

    // ---- fold ----

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_rend_19")
    public static void whatIsFoldedIsWhereItsWielderLooks(GameTestHelper helper) {
        ServerPlayer player = holder(helper, "rend-fold-test");
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 2, 22), new BlockPos(5, 8, 22))) {
            helper.setBlock(pos, Blocks.OBSIDIAN);
        }
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 6));
        KinesisGameTests.keepHolding(helper, player, 60, 110);
        helper.runAtTickTime(52, () -> grab(helper, player, husk));
        helper.runAtTickTime(54, () -> KinesisGameTests.look(player, Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 4, 22)))));
        helper.runAtTickTime(62, () -> fold(player));
        helper.runAtTickTime(66, () -> helper.assertTrue(husk.getZ() < helper.absoluteVec(new Vec3(0.0D, 0.0D, 16.0D)).z, "it did not wait to be pushed"));
        helper.runAtTickTime(64 + RendPush.SENT, () -> {
            double off = helper.absoluteVec(new Vec3(0.0D, 0.0D, 22.0D)).z - husk.getZ();
            helper.assertTrue(husk.isAlive() && off > 0.0D && off < 3.0D, "it is " + off + " in front of the wall");
        });
        helper.runAtTickTime(62 + PUSHED, () -> {
            helper.assertTrue(KinesisHand.of(player) == null, "an empty hand is still up");
            husk.discard();
            finish(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_rend_20")
    public static void aMouthNobodyKeepsClosesAndABossIsNeitherStowedNorFolded(GameTestHelper helper) {
        ServerPlayer player = holder(helper, "rend-mouth-test");
        room(helper, player);
        TearEntity mouth = TearEntity.mouth(player, helper.getLevel(), player.getEyePosition().add(0.0D, 0.0D, 3.0D), new Vec3(0.0D, 0.6D, 0.8D), 2.0F, 3.0F);
        helper.assertTrue(mouth.way().distanceTo(new Vec3(0.0D, 0.6D, 0.8D)) < 0.01D, "it faces " + mouth.way());
        WitherBoss boss = helper.spawn(EntityType.WITHER, new BlockPos(2, 3, 7));
        boss.setNoAi(true);
        KinesisGameTests.keepHolding(helper, player, 10, 40);
        helper.runAtTickTime(2, () -> grab(helper, player, boss));
        helper.runAtTickTime(6, () -> {
            KinesisHand hand = KinesisHand.of(player);
            helper.assertTrue(hand != null && hand.heldThings() == 1, "the boss is not held");
            stow(player);
            fold(player);
            helper.assertTrue(hand.phase() == KinesisHand.Phase.HOLD, "a boss was pushed through");
        });
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(mouth.isRemoved(), "the mouth is still there");
            boss.discard();
            SpacePocketService.testLevel = null;
            finish(helper, player);
        });
    }

    // ---- the squeeze ----

    private static SpaceSubspaceEntity raise(GameTestHelper helper, ServerPlayer player, float radius) {
        SpaceSubspaceEntity domain = SpaceSubspaceEntity.create(helper.getLevel(), player, radius, false);
        helper.getLevel().addFreshEntity(domain);
        RendGameTests.state(player).setActiveSubspaceEntityId(domain.getId());
        return domain;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_rend_21")
    public static void aSqueezeIsPaidForAndNeverLeavesItsWielderOutside(GameTestHelper helper) {
        ServerPlayer player = holder(helper, "rend-squeeze-test");
        SpaceSubspaceEntity domain = raise(helper, player, 10.0F);
        helper.runAtTickTime(3, () -> {
            RendGameTests.mode(player, StanceMode.CRACK);
            KinesisHand.gesture(player, KinesisGesture.NEARER);
            helper.assertTrue(domain.radius() == 10.0F, "it moves outside the Squeeze mode");
            RendGameTests.mode(player, StanceMode.SQUEEZE);
            int mana = RendGameTests.state(player).mana();
            for (int i = 0; i < 3; i++) {
                KinesisHand.gesture(player, KinesisGesture.NEARER);
            }
            helper.assertTrue(domain.radius() == 7.0F, "three notches left it at " + domain.radius());
            helper.assertTrue(mana - RendGameTests.state(player).mana() == 3 * Squeeze.MANA, "they cost " + (mana - RendGameTests.state(player).mana()));
            helper.assertTrue(Math.abs(domain.density() - 10.0F / 7.0F) < 1.0E-4F, "its laws are at " + domain.density());
            KinesisHand.gesture(player, KinesisGesture.FARTHER);
            helper.assertTrue(domain.radius() == 8.0F, "it does not go back");
            player.teleportTo(player.getX() + 5.2D, player.getY(), player.getZ());
        });
        helper.runAtTickTime(6, () -> {
            for (int i = 0; i < 12; i++) {
                KinesisHand.gesture(player, KinesisGesture.NEARER);
            }
            helper.assertTrue(domain.radius() == 7.0F, "it was drawn in to " + domain.radius());
        });
        helper.runAtTickTime(16, () -> {
            helper.assertTrue(domain.isAlive() && domain.containsEntity(player), "its wielder was left outside");
            domain.discard();
            finish(helper, player);
        });
    }
}

package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.AscensionEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.magic.cast.HoldService;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Telekinesis against a real level: that a held body follows the gaze and drops, that a flick throws
 * it and the wall is the blow, that a block is moved and never copied, that Clench and Clap kill (and
 * never a player), that the ground keeps coming and stops an arrow, that Disarm takes the weapon, that
 * Stillness stops an arrow in the air, and that Ascension lifts a body and lands it. The caster stands
 * at the -z end of a flat floor looking down +z; every test is its own batch, because Stillness and
 * Ascension reach far enough to catch a neighbour's husk.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class KinesisGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final BlockPos CASTER = new BlockPos(2, 2, 0);

    private KinesisGameTests() {}

    /** A floor of stone at y 1 and air above it over the whole stage. */
    private static void floor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-6, 2, -4)), helper.absolutePos(new BlockPos(10, 14, 24)))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int x = -6; x <= 10; x++) {
            for (int z = -4; z <= 24; z++) {
                level.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(helper.absolutePos(new BlockPos(x, 1, z)), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * Forces (or frees) the chunks under the stage. Some test positions land in chunks that never
     * tick entities, and there a husk ignores every shove and an Ascension never starts.
     */
    /**
     * How many running tests hold each chunk forced. Tests stand close enough to share chunks, so one that finished
     * used to unforce a chunk its neighbour was still in, and the neighbour's mobs stopped ticking ("ticked 0").
     */
    private static final java.util.Map<Long, Integer> FORCED = new java.util.HashMap<>();
    /** The tests that hold theirs, so a test that lets go twice takes nothing of its neighbour's. */
    private static final java.util.Set<GameTestHelper> HOLDING = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    static void force(GameTestHelper helper, boolean forced) {
        if (forced ? !HOLDING.add(helper) : !HOLDING.remove(helper)) {
            return;
        }
        BlockPos low = helper.absolutePos(new BlockPos(-6, 0, -4));
        BlockPos high = helper.absolutePos(new BlockPos(10, 0, 24));
        for (int cx = Math.min(low.getX(), high.getX()) >> 4; cx <= Math.max(low.getX(), high.getX()) >> 4; cx++) {
            for (int cz = Math.min(low.getZ(), high.getZ()) >> 4; cz <= Math.max(low.getZ(), high.getZ()) >> 4; cz++) {
                long key = net.minecraft.world.level.ChunkPos.asLong(cx, cz);
                int holders = FORCED.getOrDefault(key, 0) + (forced ? 1 : -1);
                if (holders > 0) {
                    FORCED.put(key, holders);
                    helper.getLevel().setChunkForced(cx, cz, true);
                } else {
                    FORCED.remove(key);
                    helper.getLevel().setChunkForced(cx, cz, false);
                }
            }
        }
    }

    static void done(GameTestHelper helper) {
        force(helper, false);
        helper.succeed();
    }

    /** A caster holding {@code rung} (and its gestures), with every extra, a full pool and nothing cooling. */
    static ServerPlayer caster(GameTestHelper helper, String name, MagicSkillDefinition rung) {
        force(helper, true);
        floor(helper);
        ServerPlayer player = GameTestPlayers.survival(helper, CASTER, name);
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(rung.id());
        for (MagicSkillDefinition extra : MagicContent.telekinesisExtras()) {
            state.unlock(extra.id());
        }
        state.setMana(state.maxMana());
        ApexService.terrainOverride(player, ApexTerrainMode.BORROWED);
        return player;
    }

    static Husk husk(GameTestHelper helper, BlockPos at) {
        // Not NoAi: vanilla never moves an immobile mob, so a NoAi husk ignores every shove and
        // never falls. Rooted instead - it keeps its physics and cannot walk.
        Husk husk = helper.spawn(EntityType.HUSK, at.above());
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        husk.setPersistenceRequired();
        husk.addTag(mark(helper));
        return husk;
    }

    /**
     * The tag every husk {@link #husk} stands up carries, naming the test it belongs to. Tests run side by side, so a
     * test that sweeps away its husks when it ends must take only these: a sweep by distance alone also took the husks
     * of whatever test stood beside it, which then failed for want of the body it was striking.
     */
    static String mark(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return "magical_test_" + origin.getX() + "_" + origin.getY() + "_" + origin.getZ();
    }

    /** Whether {@code body} was stood up by this test. */
    static boolean isOurs(GameTestHelper helper, net.minecraft.world.entity.Entity body) {
        return body.getTags().contains(mark(helper));
    }

    /** Why a body did not move: whether it has ticked at all, and whether its chunk ticks entities. */
    static String ticking(GameTestHelper helper, net.minecraft.world.entity.Entity body) {
        return " (ticked " + body.tickCount + ", chunk ticking " + helper.getLevel().isPositionEntityTicking(body.blockPosition()) + ")";
    }

    static void look(ServerPlayer player, Vec3 at) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }

    private static void cast(ServerPlayer player, MagicSkillDefinition skill) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.setSkillCooldown(skill.id(), 0);
        state.setMana(state.maxMana());
        MagicCastingService.castById(player, skill.id(), false);
    }

    /** Presses the rung and keeps the key down from now on, until {@link #release}. */
    static void press(GameTestHelper helper, ServerPlayer player, MagicSkillDefinition rung) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.equip(0, rung.id());
        HoldService.setHeld(player, 0, true);
        cast(player, rung);
        helper.assertTrue(KinesisHand.of(player) != null, "the press opened no hand");
    }

    /** A held key is told again every half second, as the client does. */
    static void keepHolding(GameTestHelper helper, ServerPlayer player, int from, int to) {
        for (int t = from; t < to; t += 10) {
            helper.runAtTickTime(t, () -> {
                HoldService.setHeld(player, 0, true);
                PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
                state.setMana(state.maxMana());
            });
        }
    }

    static void release(ServerPlayer player) {
        HoldService.setHeld(player, 0, false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_carry")
    public static void aHeldBodyFollowsTheGazeAndAStillReleaseDropsIt(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-carry-test", MagicContent.TELEKINESIS);
        Husk husk = husk(helper, new BlockPos(2, 1, 8));
        double startY = husk.getY();
        helper.runAtTickTime(2, () -> {
            look(caster, husk.getBoundingBox().getCenter());
            press(helper, caster, MagicContent.TELEKINESIS);
            caster.setXRot(caster.getXRot() - 30.0F);
        });
        keepHolding(helper, caster, 10, 50);
        helper.runAtTickTime(45, () -> {
            Vec3 wanted = caster.getEyePosition().add(caster.getLookAngle().scale(caster.getEyePosition().distanceTo(husk.getBoundingBox().getCenter())));
            double off = husk.getBoundingBox().getCenter().distanceTo(wanted);
            helper.assertTrue(husk.getY() > startY + 2.5D, "the husk is only " + (husk.getY() - startY) + " up" + ticking(helper, husk));
            helper.assertTrue(off < 1.0D, "the husk hangs " + off + " off the gaze");
            release(caster);
        });
        helper.runAtTickTime(80, () -> helper.succeedWhen(() -> {
            helper.assertTrue(husk.getY() < startY + 0.5D, "the husk never came down" + ticking(helper, husk));
            helper.assertTrue(!HeldEntityService.isHeld(husk), "the hold was left behind");
            helper.assertTrue(KinesisHand.of(caster) == null, "the hand is still up");
            force(helper, false);
        }));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_throw")
    public static void aFlickThrowsABodyAndTheWallIsTheBlow(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-flick-test", MagicContent.TELEKINESIS_3);
        for (int x = -4; x <= 8; x++) {
            for (int y = 2; y <= 10; y++) {
                helper.setBlock(new BlockPos(x, y, 16), Blocks.STONE);
            }
        }
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        helper.runAtTickTime(2, () -> {
            look(caster, husk.getBoundingBox().getCenter());
            press(helper, caster, MagicContent.TELEKINESIS_3);
        });
        helper.runAtTickTime(4, () -> caster.setXRot(-8.0F));
        keepHolding(helper, caster, 10, 30);
        helper.runAtTickTime(29, () -> {
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "being held hurt it");
            caster.setXRot(-8.0F + 3.0F);
            release(caster);
        });
        helper.runAtTickTime(34, () -> helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth() - 4.0F, "the wall cost it " + (husk.getMaxHealth() - husk.getHealth())
                    + " at z " + (husk.getZ() - helper.absolutePos(CASTER).getZ()) + ticking(helper, husk));
            force(helper, false);
        }));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_block")
    public static void aBlockInTheHandIsMovedAndNeverCopied(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-block-test", MagicContent.TELEKINESIS_2);
        BlockPos gold = new BlockPos(2, 2, 5);
        helper.setBlock(gold, Blocks.GOLD_BLOCK);
        helper.runAtTickTime(2, () -> {
            look(caster, Vec3.atCenterOf(helper.absolutePos(gold)));
            press(helper, caster, MagicContent.TELEKINESIS_2);
        });
        keepHolding(helper, caster, 10, 30);
        helper.runAtTickTime(8, () -> helper.assertBlockNotPresent(Blocks.GOLD_BLOCK, gold));
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(KinesisHand.of(caster) != null && KinesisHand.of(caster).heldBlocks() == 1, "the hand does not hold one block");
            caster.setYRot(caster.getYRot() + 5.0F);
            release(caster);
        });
        helper.runAtTickTime(140, () -> {
            AABB stage = new AABB(helper.absolutePos(new BlockPos(-40, 0, -4))).minmax(new AABB(helper.absolutePos(new BlockPos(44, 30, 90))));
            int placed = 0;
            for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-30, 0, -4)), helper.absolutePos(new BlockPos(34, 14, 80)))) {
                if (helper.getLevel().getBlockState(pos).is(Blocks.GOLD_BLOCK)) {
                    placed++;
                }
            }
            int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, stage, item -> item.getItem().is(Items.GOLD_BLOCK)).size();
            int flying = helper.getLevel().getEntitiesOfClass(FallingBlockEntity.class, stage, block -> block.getBlockState().is(Blocks.GOLD_BLOCK)).size();
            helper.assertTrue(placed + dropped + flying == 1, "one gold block went up and " + placed + " placed, " + dropped
                    + " dropped, " + flying + " in the air came of it");
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_clench")
    public static void aClenchKillsWhatIsHeldAndTakesASecond(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-clench-test", MagicContent.TELEKINESIS_2);
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        helper.runAtTickTime(2, () -> {
            look(caster, husk.getBoundingBox().getCenter());
            press(helper, caster, MagicContent.TELEKINESIS_2);
        });
        keepHolding(helper, caster, 10, 60);
        helper.runAtTickTime(12, () -> KinesisHand.gesture(caster, KinesisGesture.LEFT));
        helper.runAtTickTime(25, () -> helper.assertTrue(husk.isAlive(), "it died inside the wind-up"));
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(!husk.isAlive(), "the clench left it with " + husk.getHealth());
            release(caster);
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_clench_player")
    public static void aClenchHurtsAPlayerAndDoesNotKillThem(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-grip-test", MagicContent.TELEKINESIS_2);
        ServerPlayer victim = GameTestPlayers.another(helper, new BlockPos(2, 2, 6), "kinesis-victim-test");
        helper.runAtTickTime(2, () -> {
            look(caster, victim.getBoundingBox().getCenter());
            press(helper, caster, MagicContent.TELEKINESIS_2);
        });
        keepHolding(helper, caster, 10, 60);
        helper.runAtTickTime(12, () -> KinesisHand.gesture(caster, KinesisGesture.LEFT));
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(victim.isAlive(), "a clench killed a player outright");
            release(caster);
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_clench_locked")
    public static void theFirstRungCannotReachCrushAndHasNoRoomForAGolem(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-first-test", MagicContent.TELEKINESIS);
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        helper.runAtTickTime(2, () -> {
            look(caster, husk.getBoundingBox().getCenter());
            press(helper, caster, MagicContent.TELEKINESIS);
        });
        keepHolding(helper, caster, 10, 60);
        helper.runAtTickTime(12, () -> {
            PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
            KinesisHand.choose(caster, KinesisHold.CRUSH);
            helper.assertTrue(state.kinesisHold().isEmpty(), "Tier 1 chose " + state.kinesisHold());
            KinesisHand.choose(caster, null);
            // Wring is theirs, but not its right button.
            KinesisHand.choose(caster, KinesisHold.WRING);
            helper.assertTrue(state.kinesisHold().equals("WRING"), "Tier 1 has Wring and did not get it");
            KinesisHand.gesture(caster, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(husk.isAlive() && husk.getHealth() == husk.getMaxHealth(), "a power of a higher rung landed");
            helper.assertTrue(KinesisHand.of(caster) != null && KinesisHand.of(caster).phase() == KinesisHand.Phase.HOLD, "something is at work");
            release(caster);
        });
        helper.runAtTickTime(70, () -> {
            husk.discard();
            var golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(2, 2, 6));
            look(caster, golem.getBoundingBox().getCenter());
            cast(caster, MagicContent.TELEKINESIS);
            helper.assertTrue(KinesisHand.of(caster) == null, "Tier 1 took hold of an iron golem");
            golem.discard();
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "kinesis_clap")
    public static void aClapDrivesTwoBodiesTogether(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-clap-test", MagicContent.TELEKINESIS_3);
        Husk first = husk(helper, new BlockPos(1, 1, 7));
        Husk second = husk(helper, new BlockPos(4, 1, 7));
        helper.runAtTickTime(2, () -> {
            look(caster, first.getBoundingBox().getCenter());
            press(helper, caster, MagicContent.TELEKINESIS_3);
        });
        keepHolding(helper, caster, 10, 60);
        helper.runAtTickTime(6, () -> {
            look(caster, second.getBoundingBox().getCenter());
            caster.setShiftKeyDown(true);
        });
        helper.runAtTickTime(9, () -> {
            caster.setShiftKeyDown(false);
            helper.assertTrue(KinesisHand.of(caster) != null && KinesisHand.of(caster).heldThings() == 2, "the hand does not hold both");
        });
        helper.runAtTickTime(20, () -> KinesisHand.gesture(caster, KinesisGesture.RIGHT));
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(!first.isAlive() && !second.isAlive(), "the clap left " + first.getHealth() + " and " + second.getHealth());
            helper.assertTrue(KinesisHand.of(caster) == null, "a clap opens the hand");
            release(caster);
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "kinesis_clap_alone")
    public static void aClapOnOneBodyDrivesItIntoTheWorld(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-drive-test", MagicContent.TELEKINESIS_3);
        Husk husk = husk(helper, new BlockPos(2, 1, 7));
        helper.runAtTickTime(2, () -> {
            look(caster, husk.getBoundingBox().getCenter());
            press(helper, caster, MagicContent.TELEKINESIS_3);
            caster.setXRot(caster.getXRot() - 25.0F);
        });
        keepHolding(helper, caster, 10, 60);
        helper.runAtTickTime(25, () -> KinesisHand.gesture(caster, KinesisGesture.RIGHT));
        helper.runAtTickTime(45, () -> helper.succeedWhen(() -> {
            helper.assertTrue(!husk.isAlive(), "it was driven down and has " + husk.getHealth() + ticking(helper, husk));
            release(caster);
            force(helper, false);
        }));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_uproot")
    public static void theGroundKeepsComingWhileTheAimIsStillAndStopsAnArrow(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-uproot-test", MagicContent.TELEKINESIS_4);
        BlockPos aim = new BlockPos(2, 1, 12);
        Arrow[] arrow = new Arrow[1];
        helper.runAtTickTime(2, () -> {
            look(caster, Vec3.atCenterOf(helper.absolutePos(aim)).add(0.0D, 0.5D, 0.0D));
            press(helper, caster, MagicContent.TELEKINESIS_4);
        });
        keepHolding(helper, caster, 10, 90);
        helper.runAtTickTime(60, () -> {
            helper.assertBlockNotPresent(Blocks.STONE, aim);
            int held = KinesisHand.of(caster) == null ? -1 : KinesisHand.of(caster).heldBlocks();
            helper.assertTrue(held > 60, "only " + held + " blocks are in the hand");
            arrow[0] = new Arrow(EntityType.ARROW, helper.getLevel());
            Vec3 at = helper.absoluteVec(new Vec3(2.5D, 5.0D, 22.5D));
            arrow[0].setPos(at.x, at.y, at.z);
            arrow[0].setDeltaMovement(helper.absoluteVec(new Vec3(2.5D, 4.0D, 12.5D)).subtract(at).normalize().scale(1.2D));
            helper.getLevel().addFreshEntity(arrow[0]);
        });
        helper.runAtTickTime(85, () -> {
            helper.assertTrue(!arrow[0].isAlive(), "the arrow went through the mass");
            // Dropped, not thrown: along the gaze it would land in the floors of the next tests.
            release(caster);
        });
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(KinesisHand.of(caster) == null, "the hand is still up");
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_disarm")
    public static void disarmTakesTheWeaponOutOfTheHand(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-disarm-test", MagicContent.TELEKINESIS_2);
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        helper.runAtTickTime(2, () -> {
            look(caster, husk.getBoundingBox().getCenter());
            cast(caster, MagicContent.TELEKINESIS_DISARM);
        });
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(husk.getMainHandItem().isEmpty(), "the husk still holds " + husk.getMainHandItem());
            AABB near = husk.getBoundingBox().inflate(12.0D);
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(ItemEntity.class, near, item -> item.getItem().is(Items.IRON_SWORD)).isEmpty(),
                    "the sword went nowhere");
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_stillness")
    public static void stillnessStopsAnArrowInTheAir(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-stillness-test", MagicContent.TELEKINESIS_4);
        Arrow[] arrow = new Arrow[1];
        Vec3[] frozenAt = new Vec3[1];
        // Kept small: tests run side by side, and a full sphere of 24 froze the neighbours' husks.
        com.efkrdnz.magical.magic.skill.kinesis.TelekinesisApex.testStillnessRadius = 18.0D;
        helper.runAtTickTime(2, () -> cast(caster, MagicContent.TELEKINESIS_STILLNESS));
        helper.runAtTickTime(4, () -> {
            Vec3 at = helper.absoluteVec(new Vec3(2.5D, 5.0D, 16.5D));
            arrow[0] = new Arrow(EntityType.ARROW, helper.getLevel());
            arrow[0].setPos(at.x, at.y, at.z);
            arrow[0].setDeltaMovement(0.0D, 0.0D, -1.5D);
            helper.getLevel().addFreshEntity(arrow[0]);
        });
        helper.runAtTickTime(10, () -> frozenAt[0] = arrow[0].position());
        helper.runAtTickTime(40, () -> {
            double moved = arrow[0].position().distanceTo(frozenAt[0]);
            helper.assertTrue(moved < 0.5D, "the arrow went " + moved + " in a stillness");
            com.efkrdnz.magical.magic.skill.kinesis.TelekinesisApex.testStillnessRadius = 0.0D;
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_conjured")
    public static void aConjuredBlockDoesNotComeLoose(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-conjured-test", MagicContent.TELEKINESIS_2);
        ServerLevel level = helper.getLevel();
        BlockPos wall = helper.absolutePos(new BlockPos(2, 3, 6));
        ConjuredTerrainService.Edit edit = ConjuredTerrainService.begin(level);
        helper.assertTrue(ConjuredTerrainService.replace(level, edit, wall, Blocks.GLASS.defaultBlockState()), "the glass was not conjured");
        FallingBlockEntity taken = KinesisService.takeLoose(caster, wall, KinesisLadder.rungOf(MagicContent.TELEKINESIS_2.id().getPath()));
        boolean stands = level.getBlockState(wall).is(Blocks.GLASS);
        ConjuredTerrainService.restore(level, edit);
        helper.assertTrue(taken == null && stands, "a conjured block was carried off, and the ledger will give its cell back as well");
        done(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kinesis_stillness_held")
    public static void stillnessOverAHeldBodyGivesItsGravityBack(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-still-held-test", MagicContent.TELEKINESIS_4);
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(2, 4, 8));
        husk.setPersistenceRequired();
        HeldEntityService.hold(husk, husk.position(), 20, true, caster, "kinesis-test");
        com.efkrdnz.magical.magic.skill.kinesis.TelekinesisApex.testStillnessRadius = 18.0D;
        helper.runAtTickTime(2, () -> cast(caster, MagicContent.TELEKINESIS_STILLNESS));
        helper.runAtTickTime(8, () -> helper.assertTrue(husk.isNoGravity(), "the husk was not stopped"));
        helper.runAtTickTime(12, () -> {
            com.efkrdnz.magical.magic.skill.kinesis.TelekinesisApex.testStillnessRadius = 0.0D;
            KinesisService.clear();
            helper.assertTrue(!husk.isNoGravity(), "the husk is left hanging for good");
            helper.assertTrue(KinesisService.liveJobs() == 0, "a job outlived the clear");
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_clear")
    public static void aServerStopLeavesNoHandBehind(GameTestHelper helper) {
        ServerPlayer caster = caster(helper, "kinesis-clear-test", MagicContent.TELEKINESIS_3);
        BlockPos stone = helper.absolutePos(new BlockPos(2, 1, 5));
        helper.runAtTickTime(2, () -> {
            look(caster, Vec3.atCenterOf(stone));
            press(helper, caster, MagicContent.TELEKINESIS_3);
        });
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(KinesisHand.of(caster) != null && KinesisHand.of(caster).heldBlocks() > 0, "nothing came loose");
            KinesisService.clear();
            helper.assertTrue(KinesisHand.of(caster) == null, "the hand outlived the server");
            helper.assertTrue(KinesisService.liveJobs() == 0, "a job outlived the server");
            boolean hanging = !helper.getLevel().getEntitiesOfClass(FallingBlockEntity.class, new AABB(stone).inflate(12.0D),
                    net.minecraft.world.entity.Entity::isNoGravity).isEmpty();
            helper.assertTrue(!hanging, "stones were left hanging in the air");
            done(helper);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "kinesis_ascension")
    public static void ascensionLiftsABodyAndTheDropLandsIt(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        ServerPlayer caster = caster(helper, "kinesis-ascension-test", MagicContent.TELEKINESIS_5);
        ApexService.terrainOverride(caster, ApexTerrainMode.COSMETIC);
        AscensionEntity.testRadius = 12.0D;
        Husk husk = husk(helper, new BlockPos(2, 1, 10));
        double startY = husk.getY();
        AscensionEntity[] sky = new AscensionEntity[1];
        helper.runAtTickTime(2, () -> {
            sky[0] = AscensionEntity.create(caster, MagicContent.TELEKINESIS_ASCENSION.resolve(com.efkrdnz.magical.magic.MagicSkillTuning.DEFAULT),
                    helper.absoluteVec(new Vec3(2.5D, 2.0D, 10.5D)));
            helper.assertTrue(sky[0] != null, "the cast was refused");
            helper.getLevel().addFreshEntity(sky[0]);
        });
        helper.runAtTickTime(2 + AscensionEntity.GATHER + AscensionEntity.RISE + 10, () -> {
            helper.assertTrue(husk.getY() > startY + 10.0D, "the husk is only " + (husk.getY() - startY) + " up" + ticking(helper, husk) + ", sky ticked " + sky[0].tickCount);
            sky[0].press(false);
        });
        helper.runAtTickTime(2 + AscensionEntity.GATHER + AscensionEntity.RISE + 70, () -> {
            helper.assertTrue(husk.getY() < startY + 1.0D, "the husk never landed");
            helper.assertTrue(husk.isDeadOrDying() || husk.getHealth() < husk.getMaxHealth(), "the landing did nothing");
            AscensionEntity.testRadius = 0.0D;
            ApexService.clear(helper.getLevel().getServer());
            done(helper);
        });
    }
}

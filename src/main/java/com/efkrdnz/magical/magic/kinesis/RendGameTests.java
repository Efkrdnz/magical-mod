package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.rend.AirCrackEntity;
import com.efkrdnz.magical.entity.rend.AirShatterEntity;
import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.entity.rend.TearEntity.State;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpaceArsenalStorage;
import com.efkrdnz.magical.magic.kinesis.rend.Cracks;
import com.efkrdnz.magical.magic.kinesis.rend.ShatterCone;
import com.efkrdnz.magical.magic.kinesis.rend.TearSize.Kind;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.rend.CrackService;
import com.efkrdnz.magical.magic.skill.kinesis.rend.TearService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Rend against a real level: the cracks and what comes of three, the openings and what goes through them, and the storage behind them. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class RendGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private RendGameTests() {}

    static ServerPlayer render(GameTestHelper helper, String name) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, MagicContent.TELEKINESIS_5);
        state(player).setAuthority(AuthorityContent.SPACE);
        state(player).setMana(state(player).maxMana());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setOnGround(true);
        ReadyHands.forget(player.getUUID());
        CrackService.forget(player.getUUID());
        ReadyHands.choose(player, HandStance.REND);
        helper.assertTrue(ReadyHands.out(player), "choosing a stance did not call the hands");
        mode(player, StanceMode.CRACK);
        return player;
    }

    /** Sets the mode the hands are in, as sneak and scroll would. */
    static void mode(ServerPlayer player, StanceMode mode) {
        state(player).setKinesisMode(mode.stance().name(), mode.name());
    }

    static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    private static int price(MagicSkillDefinition skill) {
        return skill.resolve(MagicSkillTuning.DEFAULT).manaCost();
    }

    private static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = KinesisGameTests.husk(helper, at);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0D);
        husk.setHealth(400.0F);
        return husk;
    }

    private static float lost(Husk husk) {
        return husk.getMaxHealth() - husk.getHealth();
    }

    private static void press(ServerPlayer player, KinesisGesture gesture) {
        KinesisHand.gesture(player, gesture);
    }

    private static Vec3 ahead(ServerPlayer player, double blocks) {
        return player.getEyePosition().add(player.getLookAngle().scale(blocks));
    }

    private static <T extends Entity> List<T> near(GameTestHelper helper, ServerPlayer player, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, player.getBoundingBox().inflate(40.0D), Entity::isAlive);
    }

    static void done(GameTestHelper helper, ServerPlayer player) {
        CrackService.forget(player.getUUID());
        ReadyHands.forget(player.getUUID());
        near(helper, player, TearEntity.class).forEach(Entity::discard);
        near(helper, player, AirCrackEntity.class).forEach(Entity::discard);
        near(helper, player, AirShatterEntity.class).forEach(Entity::discard);
        KinesisGameTests.done(helper);
    }

    // ---- the stance ----

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_rend_1")
    public static void theStanceComesWithTheAuthorityAndGoesWithIt(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-stance-test");
        helper.assertTrue(ReadyHands.stance(player) == HandStance.REND, "the stance is " + ReadyHands.stance(player));
        helper.assertTrue(state(player).hasUnlocked(MagicContent.REND_TEAR.id()), "the Authority brought no Tear");
        helper.assertTrue(CrackService.leaveAt(player, ahead(player, 4.0D), player.getLookAngle()) != null, "no crack stands");
        state(player).clearAuthority();
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(CrackService.cracks(player).standing().isEmpty(), "a crack outlived its Authority");
            helper.assertTrue(ReadyHands.stance(player) != HandStance.REND, "the stance outlived its Authority");
            helper.assertTrue(!state(player).hasUnlocked(MagicContent.REND_TEAR.id()), "Tear outlived its Authority");
        });
        helper.runAtTickTime(12, () -> {
            state(player).setAuthority(AuthorityContent.SPACE);
            ServerPlayer lower = GameTestPlayers.another(helper, new BlockPos(0, 2, 0), "rend-lower-test");
            state(lower).unlock(MagicContent.TELEKINESIS_4.id());
            state(lower).setAuthority(AuthorityContent.SPACE);
            helper.assertTrue(!state(lower).hasUnlocked(MagicContent.REND_CRACK.id()), "Tier 4 cracks the air");
            done(helper, player);
        });
    }

    // ---- cracks ----

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_rend_2")
    public static void theThirdBlowShattersAndOnlyThen(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-third-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 14));
        helper.runAtTickTime(4, () -> press(player, KinesisGesture.LEFT));
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(CrackService.cracks(player).standing().size() == 1, "one punch left " + CrackService.cracks(player).standing().size());
            helper.assertTrue(!CrackService.cracks(player).standing().getFirst().isBrittle(), "brittle at one blow");
            press(player, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(26, () -> {
            helper.assertTrue(CrackService.cracks(player).standing().getFirst().isBrittle(), "two blows do not make it brittle");
            helper.assertTrue(near(helper, player, AirShatterEntity.class).isEmpty(), "two blows shattered it");
            helper.assertTrue(lost(husk) == 0.0F, "a crack hurt something twelve blocks off");
            press(player, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(36, () -> {
            helper.assertTrue(near(helper, player, AirShatterEntity.class).size() == 1, "the third did not shatter it");
            helper.assertTrue(CrackService.cracks(player).standing().isEmpty(), "the crack outlived its shattering");
        });
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(lost(husk) > 0.0F, "the front passed a body by" + KinesisGameTests.ticking(helper, husk));
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_rend_3")
    public static void aFistThatComesOutOfTwoCracksWoundsABodyOnce(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-link-test");
        Husk husk = husk(helper, new BlockPos(8, 1, 16));
        Vec3 middle = husk.getBoundingBox().getCenter();
        helper.runAtTickTime(3, () -> {
            CrackService.leaveAt(player, middle.add(-2.0D, 0.0D, 0.0D), new Vec3(1.0D, 0.0D, 0.0D));
            CrackService.leaveAt(player, middle.add(0.0D, 0.0D, -2.0D), new Vec3(0.0D, 0.0D, 1.0D));
            CrackService.leaveAt(player, ahead(player, 4.0D), player.getLookAngle());
            press(player, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(14, () -> {
            float share = MagicContent.REND_CRACK.resolve(MagicSkillTuning.DEFAULT).damage() * Cracks.LINKED_SHARE;
            helper.assertTrue(lost(husk) > 0.0F, "no fist came out" + KinesisGameTests.ticking(helper, husk));
            helper.assertTrue(lost(husk) <= share * 1.6F, "two fists wounded it twice: " + lost(husk) + " of " + share);
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_rend_4")
    public static void anArrowIntoOneCrackComesOutOfTheNextOnce(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-arrow-test");
        Vec3 in = ahead(player, 5.0D);
        Vec3 out = in.add(5.0D, 3.0D, 0.0D);
        Arrow[] arrow = new Arrow[1];
        helper.runAtTickTime(3, () -> {
            CrackService.leaveAt(player, in, new Vec3(0.0D, 0.0D, 1.0D));
            CrackService.leaveAt(player, out, new Vec3(1.0D, 0.0D, 0.0D));
            arrow[0] = new Arrow(EntityType.ARROW, helper.getLevel());
            arrow[0].setPos(in.subtract(0.0D, 0.0D, 3.0D));
            arrow[0].setNoGravity(true);
            arrow[0].setDeltaMovement(0.0D, 0.0D, 1.0D);
            helper.getLevel().addFreshEntity(arrow[0]);
        });
        helper.runAtTickTime(12, () -> {
            Vec3 way = arrow[0].getDeltaMovement();
            helper.assertTrue(way.x > 0.5D && Math.abs(way.z) < 0.2D, "the arrow was not turned: " + way);
            helper.assertTrue(arrow[0].position().distanceTo(out) < 12.0D && arrow[0].getX() > out.x - 0.5D, "the arrow is at " + arrow[0].position());
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1500, batch = "kinesis_rend_5")
    public static void theGroundAShatterBreaksStaysUnderItsCapAndComesBack(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-ground-test");
        ServerLevel level = helper.getLevel();
        AABB stage = new AABB(helper.absolutePos(new BlockPos(-6, 0, -4))).minmax(new AABB(helper.absolutePos(new BlockPos(10, 1, 24))));
        long[] before = new long[1];
        helper.runAtTickTime(3, () -> {
            before[0] = stone(level, stage);
            player.setXRot(25.0F);
            AirCrackEntity crack = CrackService.leaveAt(player, ahead(player, 2.5D), player.getLookAngle());
            CrackService.shatter(player, CrackService.cracks(player).get(crack.getId()), player.getLookAngle());
        });
        helper.runAtTickTime(60, () -> {
            long gone = before[0] - stone(level, stage);
            helper.assertTrue(gone > 10, "the front broke " + gone);
            helper.assertTrue(gone <= ShatterCone.CAP, "the front broke " + gone);
        });
        helper.runAtTickTime(1400, () -> {
            helper.assertTrue(stone(level, stage) == before[0], "borrowed ground is " + (before[0] - stone(level, stage)) + " short");
            done(helper, player);
        });
    }

    private static long stone(ServerLevel level, AABB stage) {
        return BlockPos.betweenClosedStream(stage).filter(pos -> level.getBlockState(pos).is(Blocks.STONE)).count();
    }

    // ---- openings ----

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_rend_6")
    public static void aTearIsPaidForWhenItIsLetGoOfAndAsFarAsItGot(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-pay-test");
        mode(player, StanceMode.POCKET);
        helper.runAtTickTime(4, () -> {
            press(player, KinesisGesture.LEFT);
            helper.assertTrue(TearService.ripping(player) != null, "a button in Pocket is no tear");
            helper.assertTrue(state(player).mana() == state(player).maxMana(), "it was paid for before it opened");
            // A button let go of does not stop a door: it is torn as far as it needs and opens itself.
            press(player, KinesisGesture.LEFT_UP);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(TearService.ripping(player) == null, "it never opened itself");
            int paid = state(player).maxMana() - state(player).mana();
            int door = Kind.DOOR.mana(MagicContent.REND_TEAR.resolve(MagicSkillTuning.DEFAULT).costScale());
            boolean hasRoom = player.server.getLevel(com.efkrdnz.magical.magic.SpacePocketService.POCKET_DIMENSION) != null;
            // With no pocket dimension (the test server drops datapack dimensions) the door is refused, and
            // nothing smaller opens in its place.
            helper.assertTrue(paid == (hasRoom ? door : 0), "a door cost " + paid);
            helper.assertTrue(TearService.standing(player).size() == (hasRoom ? 1 : 0), "what stands open is wrong");
        });
        helper.runAtTickTime(60, () -> done(helper, player));
    }

    /** Its hands are in the air of a world it has left: nothing is paid for, and nothing opens in either. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_rend_12")
    public static void aTearIsNotCarriedOutOfItsWorld(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-left-test");
        mode(player, StanceMode.GATE);
        ServerLevel elsewhere = helper.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        if (elsewhere == null) {
            done(helper, player);
            return;
        }
        TearEntity[] tear = new TearEntity[1];
        helper.runAtTickTime(4, () -> {
            press(player, KinesisGesture.LEFT);
            tear[0] = TearService.ripping(player);
        });
        helper.runAtTickTime(32, () -> {
            player.setServerLevel(elsewhere);
            press(player, KinesisGesture.LEFT_UP);
            boolean isOver = TearService.ripping(player) == null && tear[0].state() == TearEntity.State.CLOSING;
            boolean isFree = state(player).mana() == state(player).maxMana() && TearService.standing(player).isEmpty();
            player.setServerLevel(helper.getLevel());
            helper.assertTrue(isOver, "it went on without its wielder");
            helper.assertTrue(isFree, "it was paid for, or it opened");
        });
        helper.runAtTickTime(60, () -> done(helper, player));
    }

    /** Left in Storage: a slit onto the wielder's other storage that anybody may reach into, until both buttons shut it. */
    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "kinesis_rend_13")
    public static void aSharedSlitStandsForAnybodyUntilBothButtonsShutIt(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-share-test");
        mode(player, StanceMode.STORAGE);
        ServerPlayer[] other = new ServerPlayer[1];
        helper.runAtTickTime(4, () -> press(player, KinesisGesture.LEFT));
        helper.runAtTickTime(40, () -> {
            TearEntity slit = TearService.shared(player);
            helper.assertTrue(slit != null && slit.shared() && slit.isPickable(), "the left button left no shared slit");
            helper.assertTrue(player.containerMenu instanceof com.efkrdnz.magical.magic.menu.SpaceArsenalStorageMenu menu
                    && menu.storage() == SpaceArsenalStorage.shared(player), "it did not open on the shared storage");
            helper.assertTrue(SpaceArsenalStorage.shared(player) != SpaceArsenalStorage.of(player), "the two storages are one");
            player.closeContainer();
            other[0] = GameTestPlayers.another(helper, new BlockPos(2, 2, 2), "rend-reacher-test");
            other[0].teleportTo(player.getX(), player.getY(), player.getZ());
            TearService.reachInto(slit, other[0]);
            helper.assertTrue(other[0].containerMenu instanceof com.efkrdnz.magical.magic.menu.SpaceArsenalStorageMenu menu
                    && menu.storage() == SpaceArsenalStorage.shared(player), "somebody else could not reach into it");
            other[0].closeContainer();
            helper.assertTrue(TearService.shared(player) == slit, "the slit shut with its menu");
            press(player, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(42, () -> press(player, KinesisGesture.RIGHT));
        helper.runAtTickTime(52, () -> {
            helper.assertTrue(TearService.shared(player) == null, "both buttons did not shut it");
            helper.assertTrue(!(player.containerMenu instanceof com.efkrdnz.magical.magic.menu.SpaceArsenalStorageMenu), "the first button opened it anyway");
            press(player, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(90, () -> {
            helper.assertTrue(player.containerMenu instanceof com.efkrdnz.magical.magic.menu.SpaceArsenalStorageMenu menu
                    && menu.storage() == SpaceArsenalStorage.of(player), "the right button did not open the wielder's own");
            helper.assertTrue(TearService.shared(player) == null, "the right button left a shared slit");
            player.closeContainer();
        });
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(TearService.standing(player).isEmpty(), "the private slit outlived its menu");
            done(helper, player);
        });
    }

    /** The middle button in Crack mode: a slash held open in the air, and a lesser shatter out of it. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_rend_14")
    public static void aChopSlashesTheAirAndRupturesWhatIsBeforeIt(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-chop-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 8));
        int price = CrackService.chopMana(MagicContent.REND_CRACK.resolve(MagicSkillTuning.DEFAULT));
        helper.runAtTickTime(4, () -> press(player, KinesisGesture.CHOP));
        helper.runAtTickTime(6, () -> press(player, KinesisGesture.CHOP));
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(near(helper, player, TearEntity.class).stream().anyMatch(tear -> tear.state() == TearEntity.State.MOUTH),
                    "no slash stands in the air");
            helper.assertTrue(near(helper, player, AirShatterEntity.class).size() == 1, "no rupture, or one for the chop refused");
            helper.assertTrue(state(player).maxMana() - state(player).mana() == price, "a chop cost " + (state(player).maxMana() - state(player).mana()));
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(lost(husk) > 0.0F, "the rupture passed a body by" + KinesisGameTests.ticking(helper, husk));
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_rend_7")
    public static void aGateLetGoOfBeforeItIsOneCostsNothing(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-tap-test");
        mode(player, StanceMode.GATE);
        helper.runAtTickTime(4, () -> press(player, KinesisGesture.LEFT));
        helper.runAtTickTime(8, () -> {
            press(player, KinesisGesture.LEFT_UP);
            helper.assertTrue(state(player).mana() == state(player).maxMana(), "a tap cost something");
            helper.assertTrue(TearService.standing(player).isEmpty(), "a tap left an opening");
            helper.assertTrue(CrackService.cracks(player).standing().isEmpty(), "the punch it began as still landed");
        });
        helper.runAtTickTime(30, () -> done(helper, player));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_rend_8")
    public static void aGateTurnsWhatGoesThroughItAndTakesItOnce(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-gate-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 1));
        TearEntity[] gates = new TearEntity[2];
        helper.runAtTickTime(3, () -> {
            gates[0] = TearService.conjure(player, Kind.GATE);
            helper.assertTrue(gates[0].state() == State.SEAM, "the first gate is " + gates[0].state());
            player.teleportTo(helper.absoluteVec(new Vec3(-3.5D, 2.0D, 12.5D)).x, player.getY(), helper.absoluteVec(new Vec3(-3.5D, 2.0D, 12.5D)).z);
            player.setYRot(-90.0F);
            gates[1] = TearService.conjure(player, Kind.GATE);
            helper.assertTrue(gates[1].state() == State.GATE, "the second gate is " + gates[1].state());
            helper.assertTrue(TearService.standing(player).size() == 2, "a pair is " + TearService.standing(player).size());
        });
        double[] left = new double[1];
        helper.runAtTickTime(6, () -> {
            Vec3 from = helper.absoluteVec(new Vec3(2.5D, 2.0D, 2.2D));
            husk.teleportTo(from.x, from.y, from.z);
            husk.setDeltaMovement(0.0D, 0.25D, 1.2D);
            left[0] = from.x;
        });
        helper.runAtTickTime(14, () -> {
            Vec3 at = helper.relativeVec(husk.position());
            helper.assertTrue(at.z > 9.0D, "it did not go through: it is at " + at + KinesisGameTests.ticking(helper, husk));
            helper.assertTrue(husk.getDeltaMovement().x > -0.2D, "it came out backward: " + husk.getDeltaMovement());
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(helper.relativeVec(husk.position()).z > 9.0D, "it was taken back");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_rend_9")
    public static void aBossIsNotTakenThroughAGate(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-boss-test");
        WitherBoss boss = helper.spawn(EntityType.WITHER, new BlockPos(2, 8, 20));
        boss.setNoAi(true);
        helper.runAtTickTime(3, () -> {
            TearService.conjure(player, Kind.GATE);
            player.teleportTo(player.getX() + 4.0D, player.getY(), player.getZ() + 8.0D);
            TearEntity gate = TearService.conjure(player, Kind.GATE);
            helper.assertTrue(!TearService.through(gate, boss, gate.face().at(), gate.way()), "a gate took a boss");
            boss.discard();
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_rend_10")
    public static void aClapKillsWhatIsHalfwayAndNoAlly(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-clap-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 8));
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(0, 2, 8));
        wolf.tame(player);
        wolf.setOrderedToSit(true);
        helper.runAtTickTime(3, () -> {
            TearService.conjure(player, Kind.GATE);
            player.teleportTo(player.getX(), player.getY(), player.getZ() + 12.0D);
            player.setYRot(180.0F);
            TearEntity gate = TearService.conjure(player, Kind.GATE);
            Vec3 in = gate.face().at();
            husk.teleportTo(in.x + 0.5D, husk.getY(), in.z);
            husk.setDeltaMovement(Vec3.ZERO);
            wolf.teleportTo(in.x - 0.8D, wolf.getY(), in.z);
            gate.passed(husk);
            gate.passed(wolf);
            TearService.shut(player, gate);
        });
        helper.runAtTickTime(18, () -> {
            helper.assertTrue(!husk.isAlive(), "it lived, with " + husk.getHealth() + KinesisGameTests.ticking(helper, husk));
            helper.assertTrue(wolf.isAlive() && wolf.getHealth() == wolf.getMaxHealth(), "the clap hurt a pet");
            helper.assertTrue(TearService.standing(player).isEmpty(), "an end of it still stands");
            helper.assertTrue(state(player).maxMana() - state(player).mana() == price(MagicContent.REND_SHUT),
                    "a clap cost " + (state(player).maxMana() - state(player).mana()));
            wolf.discard();
            done(helper, player);
        });
    }

    // ---- the storage ----

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "kinesis_rend_11")
    public static void theStorageSurvivesADeathAndTakesInAnOldSaveOnce(GameTestHelper helper) {
        ServerPlayer player = render(helper, "rend-store-test");
        SpaceArsenalStorage old = new SpaceArsenalStorage();
        old.setItem(3, new ItemStack(Items.DIAMOND, 5));
        CompoundTag kept = old.save(player.registryAccess());
        player.getPersistentData().put("MagicalSpaceRift", kept);
        helper.assertTrue(count(SpaceArsenalStorage.of(player)) == 5, "an old save brought " + count(SpaceArsenalStorage.of(player)));
        helper.assertTrue(count(SpaceArsenalStorage.of(player)) == 5, "an old save was taken in twice");
        ServerPlayer again = GameTestPlayers.another(helper, new BlockPos(0, 2, 0), "rend-again-test");
        again.restoreFrom(player, false);
        helper.assertTrue(count(SpaceArsenalStorage.of(again)) == 5, "a death left " + count(SpaceArsenalStorage.of(again)));
        done(helper, player);
    }

    private static int count(SpaceArsenalStorage storage) {
        return storage.countItem(Items.DIAMOND);
    }
}

package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.SoulBondEntity;
import com.efkrdnz.magical.entity.mind.SleeperEntity;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity.State;
import com.efkrdnz.magical.entity.soul.SoulGolemEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SoulAuthorityService;
import com.efkrdnz.magical.magic.kinesis.soul.Cord;
import com.efkrdnz.magical.magic.kinesis.soul.PullPose;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.soul.ExchangeService;
import com.efkrdnz.magical.magic.skill.kinesis.soul.ReapService;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SpiritService;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.Collections;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Reap against a real level: a soul out of its body and back, the cord, the hands to spare, a wielder out of theirs, and the Reap Hold. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class SoulGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    /** After a press: it is out. */
    private static final int OUT = (int) PullPose.CLOSED + 3;

    private SoulGameTests() {}

    static ServerPlayer reaper(GameTestHelper helper, String name) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, MagicContent.TELEKINESIS_5);
        state(player).setAuthority(AuthorityContent.SOUL);
        state(player).setMana(state(player).maxMana());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setOnGround(true);
        ReadyHands.forget(player.getUUID());
        ReapService.forget(player.getUUID());
        ReadyHands.choose(player, HandStance.REAP);
        helper.assertTrue(ReadyHands.out(player), "choosing a stance did not call the hands");
        state(player).setKinesisMode(HandStance.REAP.name(), StanceMode.PULL.name());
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

    private static void pull(ServerPlayer player, Entity body) {
        KinesisGameTests.look(player, body.getBoundingBox().getCenter());
        press(player, KinesisGesture.RIGHT);
    }

    private static PulledSoulEntity soul(GameTestHelper helper, ServerPlayer player) {
        List<PulledSoulEntity> souls = ReapService.souls(player);
        helper.assertTrue(!souls.isEmpty(), "there is no soul out");
        return souls.get(0);
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        SpiritService.home(player, false);
        ReapService.forget(player.getUUID());
        ReadyHands.forget(player.getUUID());
        helper.getLevel().getEntitiesOfClass(SoulGolemEntity.class, player.getBoundingBox().inflate(60.0D)).forEach(Entity::discard);
        // A husk that outlives its test finds whoever is in the next one.
        helper.getLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(40.0D)).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(SleeperEntity.class, player.getBoundingBox().inflate(60.0D)).forEach(Entity::discard);
        KinesisGameTests.done(helper);
    }

    // ---- the stance ----

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_soul_1")
    public static void theStanceComesWithTheAuthorityAndGoesWithIt(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-stance-test");
        helper.assertTrue(ReadyHands.stance(player) == HandStance.REAP, "the stance is " + ReadyHands.stance(player));
        helper.assertTrue(state(player).hasUnlocked(MagicContent.REAP_PULL.id()), "the Authority brought no Pull");
        ReapService.give(player);
        state(player).clearAuthority();
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(ReapService.spares(player) == 0, "a hand to spare outlived its Authority");
            helper.assertTrue(ReadyHands.stance(player) != HandStance.REAP, "the stance outlived its Authority");
            helper.assertTrue(!state(player).hasUnlocked(MagicContent.REAP_PULL.id()), "Pull outlived its Authority");
            done(helper, player);
        });
    }

    // ---- a soul ----

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_soul_2")
    public static void aSoulComesOutAndItsBodyIsEmptyUntilItIsLetGo(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-pull-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        int mana = state(player).mana();
        helper.runAtTickTime(4, () -> pull(player, husk));
        helper.runAtTickTime(4 + OUT, () -> {
            helper.assertTrue(soul(helper, player).state() == State.OUT, "it is " + soul(helper, player).state());
            helper.assertTrue(husk.isNoAi() && MagicStatusService.has(husk, MagicStatus.SOULLESS), "the body still has a mind");
            helper.assertTrue(husk.getHealth() < 400.0F, "pulling it cost the body nothing");
            helper.assertTrue(state(player).mana() < mana, "it was free");
        });
        helper.runAtTickTime(40, () -> {
            PulledSoulEntity soul = soul(helper, player);
            helper.assertTrue(soul.distanceTo(husk) > 1.0F, "the soul came only " + soul.distanceTo(husk) + " out");
            float before = husk.getHealth();
            Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(4, 2, 6));
            soul.hurtServer(helper.getLevel(), wolf.damageSources().mobAttack(wolf), 7.0F);
            wolf.discard();
            helper.assertTrue(husk.getHealth() < before, "a blow on the soul did not reach the body");
            press(player, KinesisGesture.RIGHT_UP);
        });
        helper.runAtTickTime(75, () -> {
            helper.assertTrue(ReapService.souls(player).isEmpty(), "the soul never went home");
            helper.assertTrue(!husk.isNoAi() && !MagicStatusService.has(husk, MagicStatus.SOULLESS), "the body never had its mind back");
            helper.assertTrue(ReapService.hands(player) == 0, "a hand is still at it");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_soul_3")
    public static void aCordThatSnapsKillsAndTheSoulIsAHand(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-snap-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 5));
        helper.runAtTickTime(4, () -> pull(player, husk));
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(husk.isAlive(), "it died of being held");
            // Straight up from it, with the soul in hand: a soul does not leave the chunks that tick.
            player.setNoGravity(true);
            player.setPos(player.position().add(0.0D, Cord.LENGTH + 8.0D, 0.0D));
            player.setXRot(-60.0F);
        });
        helper.runAtTickTime(32, () -> helper.succeedWhen(() -> {
            helper.assertTrue(!husk.isAlive(), "the cord never snapped");
            helper.assertTrue(ReapService.spares(player) == 1, "there are " + ReapService.spares(player) + " hands to spare");
            KinesisGameTests.force(helper, false);
            ReapService.forget(player.getUUID());
            ReadyHands.forget(player.getUUID());
        }));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_soul_4")
    public static void whatHasNoSoulToTakeCostsNothing(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-none-test");
        WitherBoss wither = helper.spawn(EntityType.WITHER, new BlockPos(2, 2, 8));
        wither.setNoAi(true);
        int mana = state(player).mana();
        helper.runAtTickTime(4, () -> pull(player, wither));
        helper.runAtTickTime(4 + OUT, () -> {
            helper.assertTrue(!MagicStatusService.has(wither, MagicStatus.SOULLESS), "a boss gave up its soul");
            helper.assertTrue(state(player).mana() >= mana, "nothing cost " + (mana - state(player).mana()));
            helper.assertTrue(ReapService.souls(player).isEmpty(), "there is a soul out");
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(ReapService.hands(player) == 0, "a hand that found nothing never came back");
            wither.discard();
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_soul_5")
    public static void theOtherHandStrikesTheSoulAndTheBodyFeelsIt(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-strike-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        float[] before = new float[1];
        helper.runAtTickTime(4, () -> pull(player, husk));
        helper.runAtTickTime(34, () -> {
            PulledSoulEntity soul = soul(helper, player);
            KinesisGameTests.look(player, soul.getBoundingBox().getCenter());
            before[0] = husk.getHealth();
            press(player, KinesisGesture.LEFT);
        });
        helper.runAtTickTime(44, () -> {
            helper.assertTrue(husk.getHealth() < before[0], "the blow was not felt");
            helper.assertTrue(soul(helper, player).state() == State.OUT, "a blow let it go");
            press(player, KinesisGesture.RIGHT_UP);
            press(player, KinesisGesture.LEFT_UP);
        });
        helper.runAtTickTime(80, () -> done(helper, player));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_soul_6")
    public static void aDeadBodyLeavesItsSoulAndAnAllyKeepsTheirs(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-death-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 6));
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(4, 2, 4));
        wolf.tame(player);
        wolf.setOrderedToSit(true);
        helper.runAtTickTime(4, () -> pull(player, wolf));
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(!MagicStatusService.has(wolf, MagicStatus.SOULLESS), "a companion gave up its soul");
            pull(player, husk);
        });
        helper.runAtTickTime(20 + OUT, () -> {
            husk.setHealth(1.0F);
            husk.invulnerableTime = 0;
            husk.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 20.0F);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(!husk.isAlive(), "it did not die");
            helper.assertTrue(ReapService.spares(player) == 1, "there are " + ReapService.spares(player) + " hands to spare");
            done(helper, player);
        });
    }

    // ---- a spirit ----

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_soul_7")
    public static void aSpiritIsNotHurtAndItsBodyBringsItHome(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-spirit-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 8));
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(SpiritService.leave(player), "it would not leave");
            husk.setTarget(player);
            helper.assertTrue(husk.getTarget() instanceof SleeperEntity, "a hunter saw the spirit: " + husk.getTarget());
            float before = player.getHealth();
            state(player).setBarrier(0);
            player.invulnerableTime = 0;
            player.hurtServer(helper.getLevel(), husk.damageSources().mobAttack(husk), 5.0F);
            helper.assertTrue(player.getHealth() == before, "a spirit was hurt");
            helper.assertTrue(player.getAbilities().flying, "a spirit does not fly");
            player.setPos(player.position().add(0.0D, 5.0D, 5.0D));
        });
        helper.runAtTickTime(12, () -> {
            SleeperEntity body = SpiritService.body(player);
            helper.assertTrue(body != null && body.isAlive(), "there is no body");
            Vec3 lay = body.position();
            float before = player.getHealth();
            state(player).setBarrier(0);
            body.hurtServer(helper.getLevel(), husk.damageSources().mobAttack(husk), 5.0F);
            helper.assertTrue(!SpiritService.isOut(player), "the blow did not bring it home");
            helper.assertTrue(player.position().distanceTo(lay) < 0.5D, "home is " + player.position().distanceTo(lay) + " from where it lay");
            helper.assertTrue(player.getHealth() < before, "the blow was lost");
            helper.assertTrue(body.isRemoved(), "the body is still lying there");
            helper.assertTrue(!player.getAbilities().mayfly && !player.getAbilities().flying, "it still flies");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_soul_8")
    public static void bothButtonsTakeTheWielderOutAndTheWorldCannotBeTouched(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-leave-test");
        state(player).setKinesisMode(HandStance.REAP.name(), StanceMode.PULL.name());
        int mana = state(player).mana();
        helper.runAtTickTime(4, () -> {
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.RIGHT);
            helper.assertTrue(ReapService.souls(player).isEmpty(), "both buttons pulled at a soul");
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(SpiritService.isOut(player), "it never left");
            helper.assertTrue(player.isIgnoringBlockTriggers(), "a plate feels it");
            helper.assertTrue(state(player).mana() < mana, "it was free");
            helper.assertTrue(!SpiritService.allowsMagic(player), "a spirit casts");
            press(player, KinesisGesture.LEFT_UP);
            press(player, KinesisGesture.RIGHT_UP);
            press(player, KinesisGesture.LEFT);
            helper.assertTrue(!SpiritService.isOut(player), "a click did not bring it home");
            helper.assertTrue(state(player).isSkillOnCooldown(MagicContent.REAP_LEAVE.id()), "coming home set no clock");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_soul_9")
    public static void aSpiritPastTheEndOfItsCordIsBackInItsBody(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-torn-test");
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(SpiritService.leave(player), "it would not leave");
            player.setPos(player.position().add(0.0D, 70.0D, 0.0D));
        });
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(!SpiritService.isOut(player), "it went on without its body");
            done(helper, player);
        });
    }

    // ---- the Reap Hold ----

    private static List<BlockState> stone(int blocks) {
        return Collections.nCopies(blocks, Blocks.STONE.defaultBlockState());
    }

    private static SoulGolemEntity golem(ServerPlayer player, int blocks, boolean isKept) {
        Vec3 at = player.position().add(0.0D, 2.0D, 8.0D);
        BitSet kept = new BitSet();
        kept.set(0, isKept ? blocks : 0);
        return SoulGolemEntity.raise(player, at, stone(blocks), kept, MagicContent.REAP_ANIMATE.resolve(MagicSkillTuning.DEFAULT), null);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_soul_10")
    public static void lentGroundFallsToNothingAndWhatWasTheirsFallsAsItself(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-crumble-test");
        helper.runAtTickTime(4, () -> {
            SoulGolemEntity lent = golem(player, 30, false);
            helper.assertTrue(lent.plan().cells().size() == 30, "it is made of " + lent.plan().cells().size());
            helper.assertTrue(!lent.shouldBeSaved(), "lent ground is saved");
            lent.crumble();
            helper.assertTrue(falling(helper, player) == 0, "lent ground fell as " + falling(helper, player) + " blocks");
            SoulGolemEntity kept = golem(player, 30, true);
            helper.assertTrue(kept.shouldBeSaved(), "what is theirs is not saved");
            net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
            kept.addAdditionalSaveData(saved);
            SoulGolemEntity loaded = new SoulGolemEntity(com.efkrdnz.magical.registry.MagicalEntities.SOUL_GOLEM.get(), helper.getLevel());
            loaded.readAdditionalSaveData(saved);
            helper.assertTrue(loaded.states().equals(kept.states()) && loaded.shouldBeSaved(), "it came back as " + loaded.states());
            kept.crumble();
            helper.assertTrue(falling(helper, player) == 30, "thirty blocks fell as " + falling(helper, player));
            helper.getLevel().getEntitiesOfClass(FallingBlockEntity.class, player.getBoundingBox().inflate(30.0D)).forEach(Entity::discard);
            done(helper, player);
        });
    }

    private static int falling(GameTestHelper helper, ServerPlayer player) {
        return helper.getLevel().getEntitiesOfClass(FallingBlockEntity.class, player.getBoundingBox().inflate(30.0D)).size();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "kinesis_soul_11")
    public static void aGolemStrikesWhatItsWielderStruck(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-golem-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 14));
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(3, 2, 11));
        wolf.tame(player);
        wolf.setOrderedToSit(true);
        SoulGolemEntity[] golem = new SoulGolemEntity[1];
        float[] before = new float[1];
        helper.runAtTickTime(4, () -> {
            golem[0] = golem(player, 60, false);
            husk.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 2.0F);
            player.setLastHurtMob(husk);
            before[0] = husk.getHealth();
        });
        helper.runAtTickTime(20, () -> helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < before[0] - 3.0F, "it has not struck; its target is " + golem[0].getTarget() + " at " + golem[0].position());
            helper.assertTrue(wolf.getHealth() == wolf.getMaxHealth(), "it struck a companion");
            KinesisGameTests.force(helper, false);
            golem[0].discard();
            husk.discard();
            ReadyHands.forget(player.getUUID());
        }));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "kinesis_soul_12")
    public static void heldGroundAndASpareHandAreAGolem(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-animate-test");
        BlockPos aim = new BlockPos(2, 1, 12);
        int[] held = new int[1];
        helper.runAtTickTime(2, () -> {
            KinesisHand.choose(player, KinesisHold.REAP);
            KinesisGameTests.look(player, Vec3.atCenterOf(helper.absolutePos(aim)).add(0.0D, 0.5D, 0.0D));
            KinesisGameTests.press(helper, player, MagicContent.TELEKINESIS_5);
        });
        KinesisGameTests.keepHolding(helper, player, 10, 120);
        helper.runAtTickTime(50, () -> {
            press(player, KinesisGesture.LEFT);
            helper.assertTrue(KinesisHand.of(player).phase() != KinesisHand.Phase.ANIMATE, "ground was raised with no soul");
            ReapService.give(player);
            held[0] = KinesisHand.of(player).heldBlocks();
            helper.assertTrue(held[0] > 27, "only " + held[0] + " blocks are in the hand");
            press(player, KinesisGesture.LEFT);
            helper.assertTrue(KinesisHand.of(player).phase() == KinesisHand.Phase.ANIMATE, "the phase is " + KinesisHand.of(player).phase());
        });
        helper.runAtTickTime(90, () -> {
            List<SoulGolemEntity> golems = helper.getLevel().getEntitiesOfClass(SoulGolemEntity.class, player.getBoundingBox().inflate(40.0D));
            helper.assertTrue(golems.size() == 1, "there are " + golems.size() + " golems");
            helper.assertTrue(golems.get(0).states().size() >= held[0], "of " + held[0] + " blocks it is " + golems.get(0).states().size());
            helper.assertTrue(ReapService.spares(player) == 0, "the soul was not spent");
            helper.assertTrue(KinesisHand.of(player) == null || KinesisHand.of(player).heldBlocks() <= 0, "the ground is still held");
            KinesisGameTests.release(player);
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_soul_13")
    public static void twoSoulsCrossAndEachHuntsItsOwnBody(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-exchange-test");
        Husk husk = husk(helper, new BlockPos(1, 1, 8));
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(4, 2, 8));
        helper.runAtTickTime(4, () -> {
            pig.setHealth(pig.getMaxHealth() * 0.5F);
            ExchangeService.exchange(player, husk, pig, 60);
            helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the pig has " + pig.getHealth());
            helper.assertTrue(Math.abs(husk.getHealth() - husk.getMaxHealth() * 0.5F) < 1.0F, "the husk has " + husk.getHealth());
        });
        helper.runAtTickTime(16, () -> {
            helper.assertTrue(husk.getTarget() == pig, "the husk hunts " + husk.getTarget());
            helper.assertTrue(pig.getTarget() == husk, "the pig hunts " + pig.getTarget());
            husk.setTarget(player);
            helper.assertTrue(husk.getTarget() == pig, "it turned on the wielder");
        });
        helper.runAtTickTime(80, () -> {
            helper.assertTrue(!ExchangeService.isExchanged(husk) && !ExchangeService.isExchanged(pig), "they never went back");
            helper.assertTrue(pig.getTarget() == null, "the pig still hunts");
            pig.discard();
            done(helper, player);
        });
    }

    // ---- the vow ----

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_soul_14")
    public static void theHandsOfAVowAnswerWhereItsOtherHalfIs(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-vow-test");
        Husk husk = husk(helper, new BlockPos(2, 1, 14));
        Pig bound = helper.spawn(EntityType.PIG, new BlockPos(5, 2, 8));
        ReadyHands.choose(player, HandStance.GUARD);
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(blow(bound, husk), "nothing is bound, and nothing landed");
            state(player).setSoulBond(helper.getLevel().dimension().location().toString(), bound.getUUID());
            helper.getLevel().addFreshEntity(SoulBondEntity.create(helper.getLevel(), player, bound));
            helper.assertTrue(SoulAuthorityService.findOwnerBoundTo(helper.getLevel(), bound) == player, "it is not bound");
            int mana = state(player).mana();
            helper.assertTrue(!blow(bound, husk), "the hands of the vow let it through");
            helper.assertTrue(state(player).mana() < mana, "the answer was free");
            ReadyHands.choose(player, HandStance.BRAWL);
            helper.assertTrue(blow(bound, husk), "hands that are not guarding answered");
            SoulAuthorityService.breakBond(player);
            bound.discard();
            done(helper, player);
        });
    }

    private static boolean blow(Pig bound, Husk attacker) {
        bound.setHealth(bound.getMaxHealth());
        bound.invulnerableTime = 0;
        MagicDamageService.hurt(bound, attacker.damageSources().indirectMagic(attacker, attacker), 3.0F,
                MagicContent.skillsForTier(0).stream().filter(skill -> !MagicContent.isKinesis(skill.id())).findFirst().orElseThrow().id());
        return bound.getHealth() < bound.getMaxHealth();
    }

    // ---- a player ----

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "kinesis_soul_15")
    public static void aPlayerIsOutForAMomentAndThenCannotBeTakenAgain(GameTestHelper helper) {
        ServerPlayer player = reaper(helper, "reap-player-test");
        ServerPlayer victim = GameTestPlayers.another(helper, new BlockPos(2, 2, 6), "reap-victim-test");
        state(victim).setBarrier(0);
        helper.runAtTickTime(4, () -> pull(player, victim));
        helper.runAtTickTime(4 + OUT, () -> helper.assertTrue(MagicStatusService.has(victim, MagicStatus.SOULLESS), "a player kept theirs"));
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(!MagicStatusService.has(victim, MagicStatus.SOULLESS), "a player is still out");
            press(player, KinesisGesture.RIGHT_UP);
            pull(player, victim);
        });
        helper.runAtTickTime(100 + OUT, () -> {
            helper.assertTrue(!MagicStatusService.has(victim, MagicStatus.SOULLESS), "and was taken again at once");
            done(helper, player);
        });
    }
}

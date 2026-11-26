package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.apex.LastHourEntity;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.kinesis.HandPair.State;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The ready hands and the Guard stance against a real level: what is caught, flicked, stopped and not
 * stopped, what it costs the hands, and that a guarding hand and a grabbing hand are the same hand.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class KinesisGuardGameTests {
    private static final String TEMPLATE = "unwaking_empty";
    private static final float BLOW = 6.0F;

    private KinesisGuardGameTests() {}

    /** A wielder of {@code rung} with the hands out in Guard and no barrier to hide a blow in. */
    private static ServerPlayer guard(GameTestHelper helper, String name, MagicSkillDefinition rung) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, rung);
        state(player).setBarrier(0);
        player.setXRot(0.0F);
        player.setYRot(0.0F);
        ReadyHands.forget(player.getUUID());
        ReadyHands.choose(player, HandStance.GUARD);
        helper.assertTrue(ReadyHands.out(player), "choosing a stance did not call the hands");
        return player;
    }

    private static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        ReadyHands.forget(player.getUUID());
        KinesisGameTests.done(helper);
    }

    private static MagicSkillDefinition ofTier(int tier) {
        return tier == 4 ? MagicContent.LAST_HOUR : MagicContent.skillsForTier(tier).stream()
                .filter(skill -> !MagicContent.isKinesis(skill.id())).findFirst().orElseThrow();
    }

    /** A blow of a skill; answers whether it landed. */
    private static boolean blow(ServerPlayer victim, Entity attacker, MagicSkillDefinition skill) {
        victim.setHealth(victim.getMaxHealth());
        victim.invulnerableTime = 0;
        state(victim).setBarrier(0);
        MagicDamageService.hurt(victim, attacker.damageSources().indirectMagic(attacker, attacker), BLOW, skill.id());
        return victim.getHealth() < victim.getMaxHealth();
    }

    private static State left(ServerPlayer player) {
        return ReadyHands.pair(player).state(HandPair.LEFT, 0, player.serverLevel().getGameTime());
    }

    private static State right(ServerPlayer player) {
        return ReadyHands.pair(player).state(HandPair.RIGHT, 0, player.serverLevel().getGameTime());
    }

    private static void stand(GameTestHelper helper, ServerPlayer player, State one, State other) {
        boolean as = left(player) == one && right(player) == other || left(player) == other && right(player) == one;
        helper.assertTrue(as, "the hands are " + left(player) + " and " + right(player) + ", not " + one + " and " + other);
    }

    private static Arrow arrow(GameTestHelper helper, Entity owner, Vec3 from, ServerPlayer at, double speed) {
        Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.setOwner(owner);
        arrow.setDeltaMovement(at.getBoundingBox().getCenter().subtract(from).normalize().scale(speed));
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_guard_1")
    public static void anArrowIsCaughtAndThrownBack(GameTestHelper helper) {
        ServerPlayer wielder = guard(helper, "kinesis-catch-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 14));
        Arrow[] shot = new Arrow[1];
        int[] mana = new int[1];
        helper.runAtTickTime(5, () -> {
            mana[0] = state(wielder).mana();
            shot[0] = arrow(helper, husk, wielder.getBoundingBox().getCenter().add(0.0D, 0.0D, 9.0D), wielder, 2.5D);
        });
        helper.runAtTickTime(18, () -> {
            helper.assertTrue(shot[0].isAlive(), "the arrow is gone");
            helper.assertTrue(shot[0].getOwner() == wielder, "the arrow is not the wielder's");
            helper.assertTrue(shot[0].pickup == AbstractArrow.Pickup.DISALLOWED, "catching a mob's arrow made it an item");
            helper.assertTrue(shot[0].getDeltaMovement().lengthSqr() < 1.0E-6D, "the arrow still flies");
            helper.assertTrue(shot[0].distanceTo(wielder) < 2.5F, "the arrow is " + shot[0].distanceTo(wielder) + " away");
            helper.assertTrue(wielder.getHealth() == wielder.getMaxHealth(), "the arrow hurt");
            helper.assertTrue(state(wielder).mana() < mana[0], "the catch was free");
            stand(helper, wielder, State.RESTING, State.READY);
            KinesisGameTests.look(wielder, husk.getBoundingBox().getCenter());
            KinesisHand.gesture(wielder, KinesisGesture.LEFT);
            KinesisHand.gesture(wielder, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(20, () -> helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the arrow never came back to the husk");
            KinesisGameTests.force(helper, false);
            ReadyHands.forget(wielder.getUUID());
        }));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_guard_2")
    public static void aCaughtArrowNotThrownBackIsLetFallAndThreeArrowsAreTooMany(GameTestHelper helper) {
        ServerPlayer wielder = guard(helper, "kinesis-drop-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 14));
        Vec3 centre = wielder.getBoundingBox().getCenter();
        Arrow[] shot = new Arrow[3];
        helper.runAtTickTime(5, () -> {
            for (int i = 0; i < 3; i++) {
                shot[i] = arrow(helper, husk, centre.add(0.0D, 0.3D, 7.0D + i * 2.0D), wielder, 2.5D);
            }
        });
        helper.runAtTickTime(20, () -> {
            stand(helper, wielder, State.RESTING, State.RESTING);
            helper.assertTrue(wielder.getHealth() < wielder.getMaxHealth(), "two hands stopped three arrows");
        });
        helper.runAtTickTime(60, () -> {
            stand(helper, wielder, State.READY, State.READY);
            int fell = 0;
            for (Arrow arrow : shot) {
                fell += arrow.isAlive() && arrow.getY() < centre.y - 0.5D ? 1 : 0;
            }
            helper.assertTrue(fell == 2, fell + " arrows were let fall");
            done(helper, wielder);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_guard_3")
    public static void theWielderOwnArrowIsNotCaught(GameTestHelper helper) {
        ServerPlayer wielder = guard(helper, "kinesis-own-test", MagicContent.TELEKINESIS_3);
        helper.runAtTickTime(5, () -> arrow(helper, wielder, wielder.getBoundingBox().getCenter().add(0.0D, 0.0D, 6.0D), wielder, 1.0D));
        helper.runAtTickTime(18, () -> {
            stand(helper, wielder, State.READY, State.READY);
            helper.assertTrue(blow(wielder, wielder, ofTier(0)), "the wielder's own blow was refused");
            done(helper, wielder);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_guard_4")
    public static void aFlyingSpellIsMetBeforeItArrives(GameTestHelper helper) {
        ServerPlayer wielder = guard(helper, "kinesis-flick-spell-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 14));
        MagicSkillDefinition skill = MagicContent.WILDFIRE;
        SpellEffectEntity[] spell = new SpellEffectEntity[1];
        helper.runAtTickTime(5, () -> {
            Vec3 from = wielder.getBoundingBox().getCenter().add(0.0D, 0.0D, 8.0D);
            spell[0] = SpellEffectEntity.create(helper.getLevel(), skill, skill.resolve(MagicSkillTuning.DEFAULT), husk, from, 200, 0.4F,
                    new Vec3(0.0D, 0.0D, -1.0D), 1);
            helper.getLevel().addFreshEntity(spell[0]);
        });
        for (int t = 6; t < 20; t++) {
            helper.runAtTickTime(t, () -> {
                if (!spell[0].isRemoved()) {
                    spell[0].setPos(spell[0].position().add(0.0D, 0.0D, -0.7D));
                }
            });
        }
        helper.runAtTickTime(22, () -> {
            helper.assertTrue(spell[0].isRemoved(), "the spell is still at " + spell[0].position());
            stand(helper, wielder, State.RESTING, State.READY);
            helper.assertTrue(wielder.getHealth() == wielder.getMaxHealth(), "the spell hurt");
            done(helper, wielder);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_guard_5")
    public static void weakMagicIsFlickedAndTheWieldersOwnTierBreaksAHandEach(GameTestHelper helper) {
        ServerPlayer wielder = guard(helper, "kinesis-tiers-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 8));
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(!blow(wielder, husk, ofTier(0)), "weak magic landed");
            stand(helper, wielder, State.RESTING, State.READY);
            ReadyHands.forget(wielder.getUUID());
            ReadyHands.call(wielder);
            helper.assertTrue(!blow(wielder, husk, ofTier(2)), "magic of the wielder's own tier landed");
            stand(helper, wielder, State.BROKEN, State.READY);
            helper.assertTrue(!blow(wielder, husk, ofTier(2)), "the second hand stopped nothing");
            stand(helper, wielder, State.BROKEN, State.BROKEN);
            helper.assertTrue(blow(wielder, husk, ofTier(0)), "broken hands stopped a blow");
            done(helper, wielder);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_guard_6")
    public static void aTierAboveTakesBothHandsAndTheApexAnswersOnlyToTheApex(GameTestHelper helper) {
        ServerPlayer wielder = guard(helper, "kinesis-apex-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 8));
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(blow(wielder, husk, ofTier(3)), "Tier 3 hands stopped an apex spell");
            stand(helper, wielder, State.READY, State.READY);
            state(wielder).unlock(MagicContent.TELEKINESIS_4.id());
            state(wielder).setMana(state(wielder).maxMana());
            helper.assertTrue(!blow(wielder, husk, ofTier(4)), "Tier 4 hands did not brace for Tier 5");
            stand(helper, wielder, State.BROKEN, State.BROKEN);
            done(helper, wielder);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_guard_7")
    public static void nothingIsAnsweredWithoutTheManaOrInTheSkyStance(GameTestHelper helper) {
        ServerPlayer wielder = guard(helper, "kinesis-dry-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 8));
        helper.runAtTickTime(5, () -> {
            state(wielder).setMana(0);
            helper.assertTrue(blow(wielder, husk, ofTier(0)), "a blow was answered for nothing");
            stand(helper, wielder, State.READY, State.READY);
            state(wielder).setMana(state(wielder).maxMana());
            ReadyHands.choose(wielder, HandStance.SKY);
            helper.assertTrue(blow(wielder, husk, ofTier(0)), "hands raised to the sky guarded");
            ReadyHands.choose(wielder, HandStance.GUARD);
            ReadyHands.dismiss(wielder);
            helper.assertTrue(blow(wielder, husk, ofTier(0)), "hands that are away guarded");
            done(helper, wielder);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_guard_8")
    public static void aBrokenHandGrabsNothingAndOneHandClapsNothing(GameTestHelper helper) {
        ServerPlayer wielder = guard(helper, "kinesis-shared-test", MagicContent.TELEKINESIS_3);
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 6));
        helper.runAtTickTime(5, () -> {
            blow(wielder, husk, ofTier(2));
            stand(helper, wielder, State.BROKEN, State.READY);
            state(wielder).setKinesisHold(KinesisHold.CRUSH.name());
            KinesisGameTests.look(wielder, husk.getBoundingBox().getCenter());
            KinesisGameTests.press(helper, wielder, MagicContent.TELEKINESIS_3);
            int mana = state(wielder).mana();
            KinesisHand.gesture(wielder, KinesisGesture.RIGHT);
            helper.assertTrue(state(wielder).mana() == mana, "a Clap with one hand was billed");
            helper.assertTrue(blow(wielder, husk, ofTier(0)), "a hand that holds and a broken one guarded");
        });
        KinesisGameTests.keepHolding(helper, wielder, 10, 20);
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(husk.isAlive() && husk.getHealth() == husk.getMaxHealth(), "one hand clapped");
            KinesisGameTests.release(wielder);
        });
        helper.runAtTickTime(35, () -> {
            helper.assertTrue(KinesisHand.of(wielder) == null, "the hand is still up");
            blow(wielder, husk, ofTier(2));
            stand(helper, wielder, State.BROKEN, State.BROKEN);
            state(wielder).setSkillCooldown(MagicContent.TELEKINESIS_3.id(), 0);
            KinesisGameTests.look(wielder, husk.getBoundingBox().getCenter());
            com.efkrdnz.magical.magic.MagicCastingService.castById(wielder, MagicContent.TELEKINESIS_3.id(), false);
            helper.assertTrue(KinesisHand.of(wielder) == null, "a wielder with no hands took hold of something");
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(wielder, wielder.damageSources().generic()));
            stand(helper, wielder, State.READY, State.READY);
            helper.assertTrue(!ReadyHands.out(wielder), "the hands outlived their wielder");
            done(helper, wielder);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_guard_9")
    public static void aSneakingTapCallsTheHandsAndAHoldDoesNot(GameTestHelper helper) {
        ServerPlayer wielder = KinesisGameTests.caster(helper, "kinesis-tap-test", MagicContent.TELEKINESIS_3);
        ReadyHands.forget(wielder.getUUID());
        helper.runAtTickTime(5, () -> sneakPress(helper, wielder));
        helper.runAtTickTime(8, () -> KinesisGameTests.release(wielder));
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(ReadyHands.out(wielder), "a tap called nothing");
            sneakPress(helper, wielder);
        });
        KinesisGameTests.keepHolding(helper, wielder, 25, 45);
        helper.runAtTickTime(45, () -> KinesisGameTests.release(wielder));
        helper.runAtTickTime(58, () -> {
            helper.assertTrue(ReadyHands.out(wielder), "a hold was taken for a tap");
            sneakPress(helper, wielder);
        });
        helper.runAtTickTime(61, () -> KinesisGameTests.release(wielder));
        helper.runAtTickTime(75, () -> {
            helper.assertTrue(!ReadyHands.out(wielder), "a second tap did not put the hands away");
            done(helper, wielder);
        });
    }

    private static void sneakPress(GameTestHelper helper, ServerPlayer wielder) {
        PlayerMagicState state = state(wielder);
        state.equip(0, MagicContent.TELEKINESIS_3.id());
        state.setSkillCooldown(MagicContent.TELEKINESIS_3.id(), 0);
        com.efkrdnz.magical.magic.cast.HoldService.setHeld(wielder, 0, true);
        com.efkrdnz.magical.magic.MagicCastingService.castById(wielder, MagicContent.TELEKINESIS_3.id(), true);
        helper.assertTrue(KinesisHand.of(wielder) != null, "the press opened no hand");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_guard_a")
    public static void aCatastropheIsNotEndedButAcquits(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        ServerPlayer wielder = guard(helper, "kinesis-acquit-test", MagicContent.TELEKINESIS_5);
        ServerPlayer foe = GameTestPlayers.another(helper, new BlockPos(2, 2, 10), "kinesis-foe-test");
        foe.setGameMode(GameType.SURVIVAL);
        ApexService.terrainOverride(foe, ApexTerrainMode.COSMETIC);
        helper.runAtTickTime(5, () -> {
            LastHourEntity hour = LastHourEntity.create(foe, MagicContent.LAST_HOUR.resolve(MagicSkillTuning.DEFAULT), wielder.position(), 0.0D, 0);
            helper.assertTrue(hour != null, "the cast was refused");
            helper.getLevel().addFreshEntity(hour);
            helper.assertTrue(!blow(wielder, foe, MagicContent.LAST_HOUR), "the hands did not stop it");
            stand(helper, wielder, State.BROKEN, State.READY);
            helper.assertTrue(!hour.isRemoved(), "the hands ended a catastrophe");
            helper.assertTrue(ApexService.cast(hour).acquittal().spares(helper.getLevel(), (LivingEntity) wielder), "the wielder was not acquitted");
            ApexService.clear(helper.getLevel().getServer());
            done(helper, wielder);
        });
    }
}

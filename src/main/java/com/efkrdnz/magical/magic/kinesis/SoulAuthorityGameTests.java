package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.AuthorityContent;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.soul.SoulWeight;
import com.efkrdnz.magical.magic.soul.WeighService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Authority of Soul in a live level: Weigh. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class SoulAuthorityGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private SoulAuthorityGameTests() {}

    static ServerPlayer wielder(GameTestHelper helper, String name) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, MagicContent.TELEKINESIS);
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.setAuthority(AuthorityContent.SOUL);
        state.setMana(state.maxMana());
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        return player;
    }

    /** A killer weighs more than a cow, and the scale comes down on it harder, armour or not. */
    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "soul_authority_1")
    public static void aKillerWeighsMoreAndTheScaleComesDownHarder(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "soul-weigh-test");
        helper.assertTrue(player.getData(MagicalAttachments.MAGIC_STATE).hasUnlocked(MagicContent.WEIGH.id()), "the Authority brought no Weigh");
        Husk husk = KinesisGameTests.husk(helper, new BlockPos(2, 1, 5));
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0D);
        husk.setHealth(200.0F);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(20.0D);
        husk.getPersistentData().putInt("magical_soul_kills", 5);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(6, 2, 5));
        float killer = WeighService.weigh(husk);
        helper.assertTrue(killer > WeighService.weigh(cow), "a killer weighs no more than a cow");
        helper.assertTrue(SoulWeight.Verdict.of(killer) == SoulWeight.Verdict.HEAVY, "five kills weigh " + killer);
        helper.runAtTickTime(4, () -> {
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, husk.getBoundingBox().getCenter());
            WeighService.cast(player, player.getData(MagicalAttachments.MAGIC_STATE));
            helper.assertTrue(WeighService.weighing(player), "nothing went on the scale");
            int paid = player.getData(MagicalAttachments.MAGIC_STATE).maxMana() - player.getData(MagicalAttachments.MAGIC_STATE).mana();
            helper.assertTrue(paid == MagicContent.WEIGH.resolve(MagicSkillTuning.DEFAULT).manaCost(), "Weigh cost " + paid);
        });
        helper.runAtTickTime(4 + WeighService.WEIGHING + 4, () -> {
            helper.assertTrue(!WeighService.weighing(player), "the scale never came down");
            float expected = SoulWeight.damage(MagicContent.WEIGH.resolve(MagicSkillTuning.DEFAULT).damage(), killer);
            float lost = husk.getMaxHealth() - husk.getHealth();
            helper.assertTrue(Math.abs(lost - expected) < 0.6F, "the husk lost " + lost + ", not " + expected + " through its armour");
            KinesisGameTests.done(helper);
        });
    }

    /** Soul Sight opens for its price, keeps itself on mana, and closes when pressed again or when the Authority goes. */
    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "soul_authority_2")
    public static void soulSightOpensDrainsAndClosesWithItsAuthority(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "soul-sight-test");
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        helper.runAtTickTime(2, () -> {
            com.efkrdnz.magical.magic.soul.SoulSightService.toggle(player, state);
            helper.assertTrue(com.efkrdnz.magical.magic.soul.SoulSightService.seeing(player), "it did not open");
            int paid = state.maxMana() - state.mana();
            helper.assertTrue(paid == MagicContent.SOUL_SIGHT.resolve(MagicSkillTuning.DEFAULT).manaCost(), "opening cost " + paid);
        });
        int[] before = new int[1];
        helper.runAtTickTime(4, () -> before[0] = state.mana());
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(state.mana() < before[0], "keeping it open cost nothing");
            state.clearAuthority();
        });
        helper.runAtTickTime(54, () -> {
            helper.assertTrue(!com.efkrdnz.magical.magic.soul.SoulSightService.seeing(player), "it outlived its Authority");
            KinesisGameTests.done(helper);
        });
    }

    /** Soulfire burns through armour by weight, and leaps from what it kills to the enemy beside it. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "soul_authority_3")
    public static void soulfireBurnsAndLeapsFromTheDead(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "soulfire-test");
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.SOULFIRE.id());
        Husk first = KinesisGameTests.husk(helper, new BlockPos(2, 1, 5));
        first.getAttribute(Attributes.ARMOR).setBaseValue(20.0D);
        first.setHealth(1.0F);
        Husk second = KinesisGameTests.husk(helper, new BlockPos(4, 1, 6));
        second.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0D);
        second.setHealth(200.0F);
        helper.runAtTickTime(4, () -> {
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, first.getBoundingBox().getCenter());
            com.efkrdnz.magical.magic.soul.SoulfireService.cast(player, state);
            helper.assertTrue(com.efkrdnz.magical.magic.soul.SoulfireService.burning(first), "the husk does not burn");
        });
        helper.runAtTickTime(4 + 2 * com.efkrdnz.magical.magic.soul.SoulfireService.EVERY + 2, () -> {
            helper.assertTrue(!first.isAlive(), "the fire never bit");
            helper.assertTrue(com.efkrdnz.magical.magic.soul.SoulfireService.burning(second), "the fire did not leap");
        });
        helper.runAtTickTime(4 + 4 * com.efkrdnz.magical.magic.soul.SoulfireService.EVERY + 4, () -> {
            helper.assertTrue(second.getHealth() < 200.0F, "the leapt fire never bit");
            com.efkrdnz.magical.magic.soul.SoulfireService.clear();
            KinesisGameTests.done(helper);
        });
    }

    /** Requiem marks every enemy soul in reach, walls or not, and strikes each by its weight at the last toll. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "soul_authority_4")
    public static void requiemStrikesEveryEnemySoulInReach(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "requiem-test");
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.REQUIEM.id());
        Husk near = KinesisGameTests.husk(helper, new BlockPos(2, 1, 6));
        Husk behind = KinesisGameTests.husk(helper, new BlockPos(6, 1, 10));
        for (Husk husk : new Husk[] {near, behind}) {
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0D);
            husk.setHealth(200.0F);
        }
        // A wall between the wielder and one of them: a soul is mourned through it.
        for (int x = 4; x <= 8; x++) {
            for (int y = 2; y <= 5; y++) {
                helper.setBlock(new BlockPos(x, y, 8), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        helper.runAtTickTime(4, () -> {
            com.efkrdnz.magical.magic.soul.RequiemService.cast(player, state);
            helper.assertTrue(com.efkrdnz.magical.magic.soul.RequiemService.tolling(player), "the bell did not toll");
        });
        helper.runAtTickTime(4 + com.efkrdnz.magical.magic.soul.RequiemService.TOLLING - 2, () ->
                helper.assertTrue(near.getHealth() == 200.0F, "it struck before the last toll"));
        helper.runAtTickTime(4 + com.efkrdnz.magical.magic.soul.RequiemService.TOLLING + 4, () -> {
            helper.assertTrue(near.getHealth() < 200.0F, "the near soul was not struck");
            helper.assertTrue(behind.getHealth() < 200.0F, "the soul behind the wall was not struck");
            KinesisGameTests.done(helper);
        });
    }

    /** A Soul Lantern reveals the enemies in its light, slows the heavy among them, and leaves those beyond it alone. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "soul_authority_5")
    public static void aSoulLanternRevealsAndSlowsTheHeavyInItsLight(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "soul-lantern-test");
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.SOUL_LANTERN.id());
        for (int x = -6; x <= 10; x++) {
            for (int y = 2; y <= 6; y++) {
                helper.setBlock(new BlockPos(x, y, 6), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        Husk inside = KinesisGameTests.husk(helper, new BlockPos(4, 1, 3));
        inside.getPersistentData().putInt("magical_soul_kills", 5);
        Husk outside = KinesisGameTests.husk(helper, new BlockPos(2, 1, 20));
        helper.runAtTickTime(4, () -> {
            player.setYRot(0.0F);
            player.setXRot(0.0F);
            com.efkrdnz.magical.magic.soul.LanternService.cast(player, state);
            helper.assertTrue(com.efkrdnz.magical.magic.soul.LanternService.hung(player), "no lantern was hung");
        });
        helper.runAtTickTime(4 + 2 * com.efkrdnz.magical.magic.soul.LanternService.EVERY + 2, () -> {
            helper.assertTrue(inside.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), "the husk in its light does not glow");
            helper.assertTrue(inside.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "the heavy soul is not slowed");
            helper.assertTrue(!outside.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), "a husk beyond its light glows");
            com.efkrdnz.magical.magic.soul.LanternService.clear();
            KinesisGameTests.done(helper);
        });
    }

    /** Tidebound binds the aimed enemy to its nearest neighbour, and a blow on one is felt by the other. */
    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "soul_authority_6")
    public static void tideboundEchoesABlowOntoTheOther(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "tidebound-test");
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.TIDEBOUND.id());
        Husk aimed = KinesisGameTests.husk(helper, new BlockPos(2, 1, 6));
        Husk partner = KinesisGameTests.husk(helper, new BlockPos(5, 1, 8));
        for (Husk husk : new Husk[] {aimed, partner}) {
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0D);
            husk.setHealth(200.0F);
        }
        helper.runAtTickTime(4, () -> {
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, aimed.getBoundingBox().getCenter());
            com.efkrdnz.magical.magic.soul.TideboundService.cast(player, state);
            com.efkrdnz.magical.magic.soul.TideboundService.Bond bond = com.efkrdnz.magical.magic.soul.TideboundService.bondOf(aimed);
            helper.assertTrue(bond != null && (bond.first() == partner || bond.second() == partner), "the husks were not bound");
        });
        helper.runAtTickTime(8, () -> {
            aimed.invulnerableTime = 0;
            aimed.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 20.0F);
            helper.assertTrue(aimed.getHealth() <= 180.0F, "the blow did not land");
            float felt = 200.0F - partner.getHealth();
            helper.assertTrue(Math.abs(felt - 20.0F * com.efkrdnz.magical.magic.soul.TideboundService.ECHO) < 0.6F, "the partner felt " + felt);
        });
        helper.runAtTickTime(12, () -> {
            com.efkrdnz.magical.magic.soul.TideboundService.clear();
            KinesisGameTests.done(helper);
        });
    }
}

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
}

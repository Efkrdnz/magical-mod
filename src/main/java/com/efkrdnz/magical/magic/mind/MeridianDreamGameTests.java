package com.efkrdnz.magical.magic.mind;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Celestial Meridian is refused in the Dream before it is billed. It lives here rather than beside the
 * other Meridian tests because standing a test level in for the dream ({@code DreamService.testLevel})
 * is package-private to the Mind.
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class MeridianDreamGameTests {
    private static final String TEMPLATE = "unwaking_empty";

    private MeridianDreamGameTests() {}

    @GameTest(template = TEMPLATE, timeoutTicks = 40, batch = "meridian_dream_1")
    public static void refusedInTheDreamWithNothingSpent(GameTestHelper helper) {
        ApexService.clear(helper.getLevel().getServer());
        ServerPlayer player = DreamGameTests.sleeper(helper, "meridian-dream-test");
        ApexService.terrainOverride(player, ApexTerrainMode.COSMETIC);
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.EQUINOX.id());
        state.addMaxManaBonus(400);
        state.setMana(state.maxMana());
        helper.assertTrue(DreamService.enter(player, player.getUUID(), true), "the test needs the caster dreaming");
        helper.assertTrue(DreamService.isDream(player), "the caster must stand in the dream");
        int mana = state.mana();
        MagicCastingService.castById(player, MagicContent.EQUINOX.id(), false);
        helper.assertTrue(state.mana() == mana, "a refused cast must cost nothing: " + mana + " -> " + state.mana());
        helper.assertFalse(state.isSkillOnCooldown(MagicContent.EQUINOX.id()), "a refused cast must start no cooldown");
        helper.assertTrue(ApexService.liveCount(helper.getLevel().getServer()) == 0, "nothing may be live");
        DreamService.wake(player);
        helper.succeed();
    }
}

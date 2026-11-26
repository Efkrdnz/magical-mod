package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.gametest.GameTestPlayers;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The blink needs no ground: looked straight up into open sky, Space Walker still folds the walker
 * as far as it reaches and gives them exactly the two seconds of Slow Falling, not the old twelve.
 * The walker starts above the template, whose roof would otherwise be stood on (a blink at a thin
 * ceiling lands on top of it).
 */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class SpaceWalkerGameTests {
    private SpaceWalkerGameTests() {}

    @GameTest(template = "unwaking_empty", timeoutTicks = 40, batch = "space_walker")
    public static void aBlinkIntoOpenAirLandsMidAirWithTwoSecondsOfSlowFalling(GameTestHelper helper) {
        ServerPlayer player = GameTestPlayers.survival(helper, new BlockPos(2, 1, 2), "space-walker-test");
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.unlock(MagicContent.SPACE_WALKER.id());
        state.setMana(state.maxMana());
        net.minecraft.world.phys.Vec3 sky = helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5D, 16.0D, 2.5D));
        player.teleportTo(sky.x, sky.y, sky.z);
        player.setXRot(-90.0F);
        double startY = player.getY();
        int manaBefore = state.mana();

        SpaceWalkerService.blink(player);

        helper.assertTrue(player.getY() > startY + SpaceWalkerService.BLINK_RANGE - 8.0D,
                "the blink did not reach into the open air: " + startY + " -> " + player.getY());
        MobEffectInstance slowFalling = player.getEffect(MobEffects.SLOW_FALLING);
        helper.assertTrue(slowFalling != null, "a mid-air arrival must grant Slow Falling");
        helper.assertTrue(slowFalling.getDuration() <= SpaceWalkerService.SLOW_FALL_TICKS,
                "Slow Falling must last two seconds, not " + slowFalling.getDuration() + " ticks");
        helper.assertTrue(state.mana() < manaBefore, "the blink must be paid for");
        helper.assertTrue(state.isSkillOnCooldown(MagicContent.SPACE_WALKER.id()), "the blink must cool down");
        helper.succeed();
    }
}

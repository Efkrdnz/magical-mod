package com.efkrdnz.magical.boss.lacuna;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.visual.name.SkillNames;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/**
 * What every player who stood in the arena when the Lacuna fell takes away, beyond the loot it
 * drops: a skill they did not have, drawn the way every other reward draws one (rarer the higher its
 * tier). The heart it drops is for whoever struck the last blow.
 */
public final class LacunaRewards {
    private LacunaRewards() {}

    public static void grant(ServerLevel level, LacunaEntity lacuna, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
            RandomSource random = RandomSource.create(player.getUUID().getLeastSignificantBits() ^ level.getGameTime());
            ResourceLocation skill = MagicContent.randomProficiencyReward(state.unlockedSkills(), random);
            player.sendSystemMessage(Component.translatable("message.magical.lacuna.fallen"));
            if (skill != null && state.unlock(skill)) {
                player.sendSystemMessage(Component.translatable("message.magical.skill_unlocked", SkillNames.chat(skill)));
            }
            state.sync(player);
        }
    }
}

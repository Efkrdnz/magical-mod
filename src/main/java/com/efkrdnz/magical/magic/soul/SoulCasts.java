package com.efkrdnz.magical.magic.soul;

import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.SkillTargets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** What every press of the Authority of Soul does before it does anything: its clock, its price, its bodies. */
final class SoulCasts {
    private SoulCasts() {}

    /** The skill's stats once its clock is run out and its mana is paid; null, having said why, otherwise. */
    static MagicSkillResolvedStats pay(ServerPlayer player, PlayerMagicState state, MagicSkillDefinition skill) {
        if (state.isSkillOnCooldown(skill.id())) {
            player.displayClientMessage(Component.translatable("message.magical.skill_cooling"), true);
            return null;
        }
        MagicSkillResolvedStats stats = skill.resolve(state.tuningFor(skill.id()));
        if (!MagicSinService.spendManaForSkill(player, state, stats.manaCost())) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return null;
        }
        state.setSkillCooldown(skill.id(), stats.cooldownTicks());
        state.sync(player);
        return stats;
    }

    /** Every living enemy of the wielder within {@code reach}, nearest first, at most {@code most}. */
    static List<LivingEntity> enemies(ServerPlayer player, double reach, int most) {
        List<LivingEntity> found = new ArrayList<>(Bodies.of(player.serverLevel(), LivingEntity.class, player.getBoundingBox().inflate(reach),
                body -> body != player && body.isAlive() && !body.isSpectator() && !(body instanceof ArmorStand)
                        && body.distanceToSqr(player) <= reach * reach
                        && !SkillTargets.isOwnedBy(player, body) && SkillTargets.isHostile(player, body)));
        found.sort(Comparator.comparingDouble(body -> body.distanceToSqr(player)));
        return found.subList(0, Math.min(most, found.size()));
    }
}

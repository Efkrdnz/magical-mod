package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.entity.TrainingDummyEntity;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Clench and Clap kill outright. Two switches narrow it, both in {@link MagicalConfig}: the level
 * check (off until enemies have levels of their own) and players (off: a player is hurt, not killed).
 * What it never touches is an ally, a training dummy or anything invulnerable.
 */
public final class InstantKill {
    private InstantKill() {}

    /** The whole rule, pure. */
    public static boolean allowed(boolean immune, boolean player, boolean killPlayers, boolean checkLevel, int mine, int theirs) {
        if (immune || player && !killPlayers) {
            return false;
        }
        return !checkLevel || theirs < mine;
    }

    public static boolean allows(ServerPlayer caster, LivingEntity target) {
        boolean immune = target instanceof TrainingDummyEntity || target.isInvulnerable()
                || KinesisService.spared(caster, target);
        boolean checkLevel = MagicalConfig.TELEKINESIS_KILL_LEVEL_CHECK.get();
        int mine = caster.getData(MagicalAttachments.MAGIC_STATE).proficiencyLevel();
        return allowed(immune, target instanceof Player, MagicalConfig.TELEKINESIS_KILL_PLAYERS.get(), checkLevel,
                mine, checkLevel ? EnemyLevel.of(target) : 0);
    }

    /** Kills it if the rule allows, by a real death credited to the caster; true if it died. */
    public static boolean kill(ServerPlayer caster, LivingEntity target, MagicSkillDefinition skill) {
        if (!target.isAlive() || !allows(caster, target)) {
            return false;
        }
        ServerLevel level = caster.serverLevel();
        HeldEntityService.release(target);
        DamageSource source = level.damageSources().indirectMagic(caster, caster);
        target.invulnerableTime = 0;
        ResourceLocation previous = Apex.beginAttribution(skill.id());
        try {
            target.hurtServer(level, source, Float.MAX_VALUE);
            if (target.isAlive()) {
                // A ward, a barrier or a resistance took the blow: this is not a blow.
                target.setLastHurtByPlayer(caster);
                target.setLastHurtByMob(caster);
                target.setHealth(0.0F);
                target.die(source);
            }
        } finally {
            Apex.endAttribution(previous);
        }
        return !target.isAlive();
    }
}

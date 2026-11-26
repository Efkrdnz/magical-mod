package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.entity.MagicOpponentEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;

/**
 * How strong an enemy is on the wielder's own scale (codex level 0 to 5). Nothing in the mod gives a
 * mob a level yet, so this one is read off its body: what says so itself ({@link Leveled}), the bosses
 * and the Ascendants at the top, and everything else by its health.
 */
public final class EnemyLevel {
    public static final int TOP = 5;

    private EnemyLevel() {}

    public static int of(LivingEntity body) {
        if (body instanceof Leveled leveled) {
            return leveled.enemyLevel();
        }
        if (body instanceof EnderDragon || body instanceof WitherBoss
                || body instanceof MagicOpponentEntity opponent && opponent.ascendantTier().isPresent()) {
            return TOP;
        }
        return forHealth(body.getMaxHealth());
    }

    /** A cow is 1, a zombie 2, an enderman 3, an iron golem 4, a warden 5. */
    public static int forHealth(double maxHealth) {
        if (maxHealth <= 10.0D) {
            return 1;
        }
        if (maxHealth <= 24.0D) {
            return 2;
        }
        if (maxHealth <= 50.0D) {
            return 3;
        }
        return maxHealth <= 100.0D ? 4 : TOP;
    }
}

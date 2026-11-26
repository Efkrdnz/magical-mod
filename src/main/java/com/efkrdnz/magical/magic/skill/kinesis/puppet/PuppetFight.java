package com.efkrdnz.magical.magic.skill.kinesis.puppet;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.puppet.Puppetry;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a puppet fights, and how: with its own blow, half again as hard, with its own shot, which is its wielder's, and
 * with itself when it has nothing to strike with. Whatever it kills its wielder killed. Used by a worked body and by a
 * sentry, which fights what comes near where it hangs.
 */
final class PuppetFight {
    /** How long ago a blow at it is still something to answer. */
    private static final int ANSWERS = 60;
    /** How far what it answers may be from it. */
    private static final double ANSWERS_FROM = 12.0D;
    private static final double LUNGE = 0.6D;

    private PuppetFight() {}

    /** What it turns on: whatever struck it of late, else what is nearest to {@code near}. */
    static LivingEntity target(ServerPlayer wielder, LivingEntity body, Vec3 near) {
        return target(wielder, body, near, Puppetry.FIGHTS);
    }

    static LivingEntity target(ServerPlayer wielder, LivingEntity body, Vec3 near, double within) {
        LivingEntity struck = body.getLastHurtByMob();
        if (struck != null && body.tickCount - body.getLastHurtByMobTimestamp() < ANSWERS && isEnemy(wielder, body, struck)
                && struck.distanceTo(body) <= ANSWERS_FROM) {
            return struck;
        }
        List<LivingEntity> there = Bodies.of(body.level(), LivingEntity.class, new AABB(near, near).inflate(within),
                other -> isEnemy(wielder, body, other) && other.getBoundingBox().getCenter().distanceTo(near) <= within);
        return there.stream().min(Comparator.comparingDouble(other -> other.getBoundingBox().getCenter().distanceToSqr(near))).orElse(null);
    }

    /** Something a puppet of theirs may turn on. */
    static boolean isEnemy(ServerPlayer wielder, LivingEntity body, LivingEntity other) {
        if (other == body || other == wielder || !other.isAlive() || other instanceof ArmorStand || !Bodies.isBody(other)
                || FinishService.has(other) || KinesisService.spared(wielder, other) || PuppetWork.isWorkedBy(wielder, other)
                || Ties.isSentryOf(wielder, other)) {
            return false;
        }
        return !(other instanceof Player player) || !player.isCreative() && !player.isSpectator() && wielder.canHarmPlayer(player);
    }

    /** It shoots rather than strikes. */
    static boolean isRanged(LivingEntity body) {
        return body instanceof RangedAttackMob && !(body instanceof Creeper);
    }

    /** One blow, or one shot. */
    static void strike(ServerPlayer wielder, LivingEntity body, LivingEntity target) {
        if (body instanceof Creeper) {
            // It has nothing but the one thing it does, and that is for a jerk.
            return;
        }
        ServerLevel level = wielder.serverLevel();
        if (isRanged(body)) {
            ((RangedAttackMob) body).performRangedAttack(target, 1.0F);
            for (Projectile shot : level.getEntitiesOfClass(Projectile.class, body.getBoundingBox().inflate(2.0D),
                    shot -> shot.getOwner() == body && shot.tickCount == 0)) {
                shot.setOwner(wielder);
            }
            return;
        }
        body.swing(InteractionHand.MAIN_HAND, true);
        AttributeInstance attack = body.getAttribute(Attributes.ATTACK_DAMAGE);
        float amount;
        if (attack != null && attack.getValue() > 0.0D) {
            amount = (float) (attack.getValue() * Puppetry.BLOW);
        } else {
            // Nothing to strike with: it is swung at it.
            amount = Puppetry.swung(body.getMaxHealth());
            Vec3 at = target.position().subtract(body.position());
            if (at.horizontalDistanceSqr() > 1.0E-4D && !(body instanceof Player)) {
                KinesisService.impel(body, new Vec3(at.x, 0.0D, at.z).normalize().scale(LUNGE).add(0.0D, 0.25D, 0.0D));
            }
        }
        MagicDamageService.hurt(target, blow(level, body, wielder), amount, MagicContent.PUPPET_WORK.id());
    }

    /** Its blow, and its wielder's kill. */
    private static DamageSource blow(ServerLevel level, Entity body, ServerPlayer wielder) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.MOB_ATTACK), body, wielder);
    }
}

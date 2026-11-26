package com.efkrdnz.magical.magic.skill.kinesis.soul;

import com.efkrdnz.magical.magic.kinesis.soul.SoulMath;
import com.efkrdnz.magical.magic.service.SkillTargets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

/**
 * Two bodies with each other's souls in them. Each hunts the body it came out of for as long as it lasts; a soul that
 * was a companion's stays its owner's wherever it is, and one in a companion's body hunts them.
 */
public final class ExchangeService {
    private static final int EVERY = 5;
    private static final int BITE_EVERY = 20;
    private static final float BITE = 4.0F;
    private static final double PACE = 1.25D;
    private static final double FOLLOWS = 6.0D;

    /** Who is in this body now: the body they came out of, whose friend they are and whose enemy. */
    private record Soul(UUID from, UUID friend, UUID enemy, long until) {}

    private static final Map<UUID, Soul> IN = new HashMap<>();

    private ExchangeService() {}

    /** Their souls, and the share of health each had. */
    public static void exchange(ServerPlayer wielder, LivingEntity one, LivingEntity other, int ticks) {
        float ones = SoulMath.share(one.getHealth(), one.getMaxHealth(), other.getMaxHealth());
        float others = SoulMath.share(other.getHealth(), other.getMaxHealth(), one.getMaxHealth());
        long until = wielder.serverLevel().getGameTime() + ticks;
        boolean isOnes = SkillTargets.isOwnedBy(wielder, one);
        boolean isOthers = SkillTargets.isOwnedBy(wielder, other);
        UUID id = wielder.getUUID();
        IN.put(one.getUUID(), new Soul(other.getUUID(), isOthers ? id : null, isOnes && !isOthers ? id : null, until));
        IN.put(other.getUUID(), new Soul(one.getUUID(), isOnes ? id : null, isOthers && !isOnes ? id : null, until));
        one.setHealth(others);
        other.setHealth(ones);
        for (LivingEntity body : new LivingEntity[] {one, other}) {
            if (body instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }
    }

    public static boolean isExchanged(Entity body) {
        return IN.containsKey(body.getUUID());
    }

    static void clear() {
        IN.clear();
    }

    /** What something hunts, that would hunt {@code wanted}: what is in it has its own mind. */
    static LivingEntity hunts(LivingEntity hunter, LivingEntity wanted) {
        Soul soul = IN.get(hunter.getUUID());
        if (soul == null || !(hunter.level() instanceof ServerLevel level)) {
            return wanted;
        }
        LivingEntity prey = prey(level, soul);
        if (prey != null) {
            return prey;
        }
        return wanted != null && wanted.getUUID().equals(soul.friend()) ? null : wanted;
    }

    private static LivingEntity prey(ServerLevel level, Soul soul) {
        if (level.getEntity(soul.from()) instanceof LivingEntity body && body.isAlive()) {
            return body;
        }
        return soul.enemy() != null && level.getEntity(soul.enemy()) instanceof LivingEntity enemy && enemy.isAlive()
                && !enemy.isSpectator() && !(enemy instanceof ServerPlayer player && player.isCreative()) ? enemy : null;
    }

    static void tick(MinecraftServer server) {
        if (IN.isEmpty() || server.getTickCount() % EVERY != 0) {
            return;
        }
        for (Map.Entry<UUID, Soul> entry : List.copyOf(IN.entrySet())) {
            boolean seen = false;
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getEntity(entry.getKey()) instanceof LivingEntity body) {
                    seen = true;
                    if (!body.isAlive() || level.getGameTime() >= entry.getValue().until()) {
                        over(body);
                    } else if (body instanceof Mob mob) {
                        drive(level, mob, entry.getValue());
                    }
                }
            }
            if (!seen && server.overworld().getGameTime() >= entry.getValue().until()) {
                IN.remove(entry.getKey());
            }
        }
    }

    private static void over(LivingEntity body) {
        IN.remove(body.getUUID());
        if (body instanceof Mob mob) {
            mob.setTarget(null);
        }
        Vec3 at = body.getBoundingBox().getCenter();
        ((ServerLevel) body.level()).sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 6, 0.2D, 0.3D, 0.2D, 0.02D);
    }

    private static void drive(ServerLevel level, Mob mob, Soul soul) {
        LivingEntity prey = prey(level, soul);
        if (prey == null) {
            follow(level, mob, soul);
            return;
        }
        if (mob.getTarget() != prey) {
            mob.setTarget(prey);
        }
        boolean fights = mob instanceof Enemy && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null;
        if (fights || mob.isNoAi()) {
            return;
        }
        // What never fought has no mind to: it is walked there, and it bites.
        mob.getNavigation().moveTo(prey, PACE);
        mob.getLookControl().setLookAt(prey, 30.0F, 30.0F);
        if (mob.tickCount % BITE_EVERY < EVERY && mob.getBoundingBox().inflate(0.9D).intersects(prey.getBoundingBox()) && mob.hasLineOfSight(prey)) {
            mob.swing(InteractionHand.MAIN_HAND);
            prey.hurtServer(level, level.damageSources().mobAttack(mob), BITE * Math.max(0.5F, Math.min(2.0F, mob.getBbWidth() * mob.getBbHeight())));
        }
    }

    private static void follow(ServerLevel level, Mob mob, Soul soul) {
        if (soul.friend() != null && level.getEntity(soul.friend()) instanceof LivingEntity friend && mob.distanceTo(friend) > FOLLOWS && !mob.isNoAi()) {
            mob.getNavigation().moveTo(friend, PACE);
        }
    }
}

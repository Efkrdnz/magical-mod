package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.kinesis.HandMath;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.magic.skill.kinesis.rend.PocketExits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * One thing on the end of the hand, hung on the spring of {@link HandMath}.
 *
 * <p>A mob is moved by hand with the collision of vanilla and pinned where that leaves it, so it stops
 * at a wall, slides along it and hangs no matter what its AI wants. A player cannot be moved from
 * here (their client says where they are), so they are pulled by velocity the way a knockback is; an
 * item, a projectile or a cart likewise.</p>
 */
final class HeldThing {
    /** A player slips the hand after this many ticks: nobody is held for a whole fight. */
    static final int PLAYER_TICKS = 100;
    private static final int HOLD_REFRESH = 20;
    /** The most a swing moves a thing in a tick, in blocks. */
    private static final double MAX_SWING = 3.5D;

    final Entity entity;
    final double size;
    private final ServerPlayer caster;
    private final double weight;
    private final HeldEntityService.Hold hold;
    private Vec3 velocity = Vec3.ZERO;
    private int age;

    private HeldThing(ServerPlayer caster, Entity entity, double weight, HeldEntityService.Hold hold) {
        this.caster = caster;
        this.entity = entity;
        this.size = Math.max(entity.getBbWidth(), entity.getBbHeight());
        this.weight = weight;
        this.hold = hold;
    }

    static HeldThing take(ServerPlayer caster, Entity entity, int rung) {
        entity.stopRiding();
        double volume = entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight();
        HeldEntityService.Hold hold = null;
        if (entity instanceof LivingEntity living && !(entity instanceof Player)) {
            hold = HeldEntityService.hold(living, living.position(), HOLD_REFRESH, true, caster, KinesisService.HOLD_TAG);
        }
        return new HeldThing(caster, entity, HandMath.weight(volume, rung), hold);
    }

    /** Still there, still in this level, and still ours: the newest holder wins a body. */
    boolean live(ServerLevel level) {
        if (!entity.isAlive() || entity.level() != level) {
            return false;
        }
        if (entity instanceof Player player && (age > PLAYER_TICKS || player.isSpectator() || player.isCreative())) {
            return false;
        }
        return hold == null || HeldEntityService.get(entity) == hold;
    }

    Vec3 centre() {
        return entity.getBoundingBox().getCenter();
    }

    /** How fast it is going, in blocks a tick. */
    Vec3 velocity() {
        return velocity;
    }

    /** One tick toward {@code target}, where its middle should be. */
    void carry(Vec3 target) {
        age++;
        entity.fallDistance = 0.0F;
        if (entity instanceof Player) {
            Vec3 pull = target.subtract(centre()).scale(0.35D);
            velocity = pull.length() > 1.5D ? pull.normalize().scale(1.5D) : pull;
            KinesisService.impel(entity, velocity);
            KinesisService.keepAloft(entity);
            return;
        }
        velocity = HandMath.spring(centre(), velocity, target, weight);
        if (hold == null) {
            KinesisService.impel(entity, velocity);
            if (entity instanceof FallingBlockEntity falling) {
                falling.time = 1;
            }
            return;
        }
        move(velocity);
    }

    /**
     * One tick straight at {@code target}, off the spring: how a power swings what is held.
     *
     * @return the speed a wall or the ground took from it, in blocks a second
     */
    double swing(Vec3 target) {
        age++;
        entity.fallDistance = 0.0F;
        Vec3 step = target.subtract(centre());
        if (step.lengthSqr() > MAX_SWING * MAX_SWING) {
            step = step.normalize().scale(MAX_SWING);
        }
        if (hold == null) {
            velocity = step;
            KinesisService.impel(entity, step);
            KinesisService.keepAloft(entity);
            if (entity instanceof FallingBlockEntity falling) {
                falling.time = 1;
            }
            return 0.0D;
        }
        move(step);
        return step.subtract(velocity).length() * 20.0D;
    }

    private void move(Vec3 step) {
        Vec3 before = entity.position();
        if (entity.level() instanceof ServerLevel level && KinesisService.within(level, before.add(step))) {
            entity.move(MoverType.SELF, step);
        }
        // What a wall took is gone: pressing on it must not wind the spring up.
        velocity = entity.position().subtract(before);
        hold.position = entity.position();
        hold.remaining = HOLD_REFRESH;
        entity.hasImpulse = true;
        if (entity instanceof Mob mob) {
            mob.setTarget(null);
            if (mob instanceof Creeper creeper) {
                creeper.setSwellDir(-1);
            }
        }
    }

    /** In blocks; what a knock weighs one thing against another by. */
    double volume() {
        return entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight();
    }

    /** Let it out of the hand; what it does next is up to the caller. */
    void release() {
        if (hold != null && HeldEntityService.get(entity) == hold) {
            HeldEntityService.release(entity);
        }
        if (entity instanceof Mob mob) {
            PocketExits.letGo(caster, mob);
        }
    }
}

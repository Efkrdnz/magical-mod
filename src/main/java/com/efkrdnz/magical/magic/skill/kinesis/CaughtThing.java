package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.Vec3;

/**
 * A projectile stopped in a palm. It is set down there every tick with no motion of its own, so it
 * meets nothing; then it is thrown back, or let fall - and what cannot fall goes out in the hand.
 */
final class CaughtThing {
    private static final double SLOWEST = 1.2D;
    private static final double FASTEST = 3.5D;

    private final Projectile projectile;
    private final boolean weightless;
    private final double speed;
    private final long until;

    private CaughtThing(Projectile projectile, long until) {
        this.projectile = projectile;
        this.weightless = projectile.isNoGravity();
        this.speed = Mth.clamp(projectile.getDeltaMovement().length(), SLOWEST, FASTEST);
        this.until = until;
    }

    static CaughtThing take(ServerPlayer wielder, Projectile projectile, long until) {
        CaughtThing thing = new CaughtThing(projectile, until);
        projectile.setNoGravity(true);
        own(wielder, projectile);
        return thing;
    }

    /**
     * What is thrown back is the wielder's blow. Never the wielder's item: vanilla lets a player pick up
     * an arrow the moment they own it, and a trident belongs to whoever threw it, loyalty and all.
     */
    private static void own(ServerPlayer wielder, Projectile projectile) {
        if (projectile instanceof ThrownTrident) {
            return;
        }
        AbstractArrow.Pickup pickup = projectile instanceof AbstractArrow arrow ? arrow.pickup : null;
        projectile.setOwner(wielder);
        if (projectile instanceof AbstractArrow arrow) {
            arrow.pickup = pickup;
        }
    }

    boolean is(Entity entity) {
        return projectile == entity;
    }

    int id() {
        return projectile.getId();
    }

    boolean live(ServerPlayer wielder) {
        return projectile.isAlive() && projectile.level() == wielder.level();
    }

    boolean over(long now) {
        return now >= until;
    }

    void carry(Vec3 palm) {
        projectile.setPos(palm.x, palm.y - projectile.getBbHeight() * 0.5D, palm.z);
        projectile.setDeltaMovement(Vec3.ZERO);
        projectile.hasImpulse = true;
    }

    void throwBack(ServerPlayer wielder) {
        projectile.setNoGravity(weightless);
        Vec3 look = wielder.getLookAngle();
        // From in front of the eyes, or it would leave off to one side of what is aimed at.
        Vec3 from = wielder.getEyePosition().add(look.scale(ReadyPose.REACH));
        projectile.setPos(from.x, from.y - projectile.getBbHeight() * 0.5D, from.z);
        own(wielder, projectile);
        KinesisService.impel(projectile, look.scale(speed));
    }

    void letFall() {
        if (!projectile.isAlive()) {
            return;
        }
        projectile.setNoGravity(weightless);
        projectile.setDeltaMovement(Vec3.ZERO);
        projectile.hasImpulse = true;
        if (projectile instanceof AbstractHurtingProjectile || projectile instanceof ShulkerBullet || projectile instanceof FireworkRocketEntity) {
            if (projectile.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SMOKE, projectile.getX(), projectile.getY(), projectile.getZ(), 8, 0.1D, 0.1D, 0.1D, 0.02D);
            }
            projectile.discard();
        }
    }
}

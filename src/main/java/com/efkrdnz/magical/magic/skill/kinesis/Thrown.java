package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.kinesis.HandMath;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A body in flight from the hand. It pays for the speed it loses in a wall, the ground or another
 * body, and the body it meets pays too ({@link HandMath#impact}). The finisher of a Clap, if there is
 * one, lands on the first thing hit.
 *
 * <p>A mob is flown by hand (with the collision of vanilla), so what it asked for and what it got are
 * both known; a player flies on their own client, so their crash is read off the speed they lost.</p>
 */
final class Thrown implements KinesisService.Job {
    private static final int MAX_TICKS = 100;
    private static final double GRAVITY = 0.08D;
    /** The world takes hold of a thrown thing over this many ticks, so a throw goes where it was aimed. */
    private static final double GRAVITY_TICKS = 14.0D;
    /** Speed kept a tick, skidding along the ground. */
    private static final double SKID = 0.82D;
    private static final double AIR = 0.985D;
    /** What is left of the speed after a body is met. */
    private static final double THROUGH_A_BODY = 0.55D;
    /** A player has lost all but this share of the launch when they have hit something. */
    private static final double PLAYER_CRASH = 0.35D;

    private final ServerLevel level;
    private final ServerPlayer caster;
    private final LivingEntity body;
    private final MagicSkillDefinition skill;
    private final float scale;
    private final Consumer<LivingEntity> finisher;
    private final HeldEntityService.Hold hold;
    private final Set<UUID> met = new HashSet<>();
    private final double launch;
    private Vec3 velocity;
    private Vec3 last;
    private Vec3 beforeLast;
    private boolean finished;
    private int age;

    private Thrown(ServerPlayer caster, LivingEntity body, Vec3 velocity, MagicSkillDefinition skill, float scale,
            Consumer<LivingEntity> finisher) {
        this.level = caster.serverLevel();
        this.caster = caster;
        this.body = body;
        this.velocity = velocity;
        this.launch = velocity.length();
        this.skill = skill;
        this.scale = scale;
        this.finisher = finisher;
        this.last = body.position();
        this.beforeLast = last;
        this.hold = body instanceof Player ? null
                : HeldEntityService.hold(body, body.position(), 20, true, caster, KinesisService.HOLD_TAG);
    }

    /** Throw a body at {@code velocity} blocks a tick; {@code finisher} may be null. */
    static void launch(ServerPlayer caster, LivingEntity body, Vec3 velocity, MagicSkillDefinition skill, float scale,
            Consumer<LivingEntity> finisher) {
        if (body instanceof Player) {
            KinesisService.impel(body, velocity);
        }
        KinesisService.start(new Thrown(caster, body, velocity, skill, scale, finisher));
    }

    @Override
    public ServerLevel level() {
        return level;
    }

    @Override
    public boolean tick() {
        if (!body.isAlive() || body.level() != level || finished || ++age > MAX_TICKS) {
            return true;
        }
        if (age % 2 == 0) {
            KinesisService.motes(level, body, 2);
        }
        return hold == null ? flyPlayer() : fly();
    }

    private boolean fly() {
        if (HeldEntityService.get(body) != hold) {
            return true;
        }
        velocity = new Vec3(velocity.x * AIR, (velocity.y - GRAVITY * Math.min(1.0D, age / GRAVITY_TICKS)) * 0.98D, velocity.z * AIR);
        meet(body.getBoundingBox().expandTowards(velocity).inflate(0.15D));
        if (finished || !body.isAlive()) {
            return true;
        }
        Vec3 before = body.position();
        if (!KinesisService.within(level, before.add(velocity))) {
            return true;
        }
        body.move(MoverType.SELF, velocity);
        Vec3 went = body.position().subtract(before);
        hold.position = body.position();
        hold.remaining = 20;
        body.hasImpulse = true;
        body.fallDistance = 0.0F;
        double lost = velocity.subtract(went).length() * 20.0D;
        velocity = went;
        if (lost > HandMath.SAFE_SPEED) {
            strike(lost, HandMath.impact(lost, scale));
            if (finished || !body.isAlive()) {
                return true;
            }
        }
        if (body.isInWater()) {
            return true;
        }
        if (body.verticalCollisionBelow) {
            velocity = new Vec3(velocity.x * SKID, 0.0D, velocity.z * SKID);
            return velocity.horizontalDistance() < 0.15D;
        }
        return false;
    }

    /** A player: their own client flies them, and a hard stop against something is the crash. */
    private boolean flyPlayer() {
        Vec3 now = body.position();
        double speed = now.subtract(beforeLast).length() * 0.5D;
        beforeLast = last;
        last = now;
        if (age < 3) {
            return false;
        }
        boolean against = body.horizontalCollision || body.onGround();
        if (against && speed < launch * PLAYER_CRASH) {
            if (launch * 20.0D > HandMath.SAFE_SPEED) {
                strike(launch * 20.0D, HandMath.impact(launch * 20.0D * 0.8D, scale));
            }
            return true;
        }
        meet(body.getBoundingBox().inflate(0.3D));
        return finished || age > 40;
    }

    /** Bodies in the way pay for being hit, and the thrown one pays half. */
    private void meet(AABB swept) {
        double speed = velocity.length() * 20.0D;
        if (speed < HandMath.SAFE_SPEED) {
            return;
        }
        for (LivingEntity other : Bodies.of(level, LivingEntity.class, swept, other -> other != body && other != caster
                && !met.contains(other.getUUID()) && SkillTargets.isHostile(caster, other) && !KinesisService.spared(caster, other))) {
            met.add(other.getUUID());
            SkillTargets.hurt(level, caster, other, HandMath.impact(speed, scale), skill, false);
            KinesisService.impel(other, velocity.scale(0.4D).add(0.0D, 0.2D, 0.0D));
            strike(speed, HandMath.impact(speed, scale) * 0.5F);
            velocity = velocity.scale(THROUGH_A_BODY);
            if (finished || !body.isAlive()) {
                return;
            }
        }
    }

    /** The thrown body has hit something at {@code speed} blocks a second. */
    private void strike(double speed, float damage) {
        Vec3 at = body.getBoundingBox().getCenter();
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_IMPACT.get(), SoundSource.PLAYERS,
                (float) Math.min(1.6D, 0.5D + speed / 40.0D), 0.9F + level.random.nextFloat() * 0.2F);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 8, 0.3D, 0.3D, 0.3D, 0.06D);
        if (speed > 24.0D) {
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (KinesisService.spared(caster, body)) {
            return;
        }
        if (finisher != null) {
            finished = true;
            finisher.accept(body);
        }
        if (body.isAlive() && damage > 0.0F) {
            body.invulnerableTime = 0;
            SkillTargets.hurt(level, caster, body, damage, skill, false);
        }
    }

    @Override
    public void end() {
        if (hold != null && HeldEntityService.get(body) == hold) {
            HeldEntityService.release(body);
            body.setDeltaMovement(velocity.scale(0.5D));
            body.hasImpulse = true;
        }
    }
}

package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.kinesis.HandMath;
import com.efkrdnz.magical.magic.kinesis.InstantKill;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Crush: the two that kill outright ({@link InstantKill}). */
final class CrushPowers {
    static final int CLENCH_TICKS = 20;
    static final int CLAP_SPREAD_TICKS = 12;
    static final int CLAP_TICKS = 15;
    private static final double CLAP_SPREAD = 2.2D;
    private static final double CLAP_REACH = 10.0D;
    private static final double CLAP_DROP_SPEED = 2.8D;

    private CrushPowers() {}

    /** What a Clench or a Clap does to one thing held. */
    private static void squeeze(KinesisHand hand, Entity entity, MagicSkillDefinition gesture, float damage) {
        Vec3 at = entity.getBoundingBox().getCenter();
        hand.level().sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 10, 0.25D, 0.25D, 0.25D, 0.05D);
        if (entity instanceof LivingEntity body) {
            finish(hand, body, gesture, damage);
        } else if (entity instanceof Projectile) {
            entity.discard();
        }
    }

    private static void finish(KinesisHand hand, LivingEntity body, MagicSkillDefinition gesture, float damage) {
        if (KinesisService.spared(hand.caster(), body) || !body.isAlive()) {
            return;
        }
        if (!InstantKill.kill(hand.caster(), body, gesture) && body.isAlive()) {
            hand.hurt(body, gesture, damage);
        }
    }

    /** A second's wind-up, and then every body held is killed or hurt; ground crumbles, or is packed dense. */
    static final class Clench implements HoldPower {
        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.CLENCH;
        }

        @Override
        public String refusal(KinesisHand hand) {
            return hand.things().isEmpty() && hand.mass() != null && hand.mass().packed() ? "message.magical.kinesis.packed" : null;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            if (age == 1) {
                hand.sound(MagicalSounds.KINESIS_CLENCH.get(), hand.middle(), 1.0F, 1.0F);
            }
            hand.carry(1.0D);
            if (age < CLENCH_TICKS) {
                return Step.GOING;
            }
            float damage = hand.damage(MagicContent.TELEKINESIS_CLENCH);
            for (HeldThing held : List.copyOf(hand.things())) {
                squeeze(hand, held.entity, MagicContent.TELEKINESIS_CLENCH, damage);
            }
            if (hand.mass() != null) {
                if (hand.rung() >= 3) {
                    hand.mass().pack();
                } else {
                    hand.mass().crumble();
                    hand.forgetMass();
                }
            }
            return Step.DONE;
        }
    }

    /** Spread wide, rush together, done: the one power a release does not call back. */
    static final class Clap implements HoldPower {
        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.CLAP;
        }

        @Override
        public boolean twoHanded() {
            return true;
        }

        @Override
        public boolean binding() {
            return true;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(age <= CLAP_SPREAD_TICKS ? CLAP_SPREAD : 0.0D);
            if (age < CLAP_TICKS) {
                return Step.GOING;
            }
            Vec3 at = hand.middle();
            hand.sound(MagicalSounds.KINESIS_CLAP.get(), at, 1.6F, 1.0F);
            hand.level().sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            KinesisService.ripple(hand.level(), at, 2.0D);
            float damage = hand.damage(MagicContent.TELEKINESIS_CLAP);
            List<HeldThing> things = List.copyOf(hand.things());
            boolean alone = hand.mass() == null && things.size() == 1 && things.get(0).entity instanceof LivingEntity;
            for (HeldThing held : things) {
                held.release();
                if (alone) {
                    drive(hand, (LivingEntity) held.entity, damage);
                    continue;
                }
                squeeze(hand, held.entity, MagicContent.TELEKINESIS_CLAP, damage);
                if (held.entity.isAlive()) {
                    KinesisService.impel(held.entity, new Vec3(0.0D, 0.2D, 0.0D));
                }
            }
            hand.forgetThings();
            if (hand.mass() != null) {
                hand.mass().burst(MagicContent.TELEKINESIS_CLAP, damage);
                hand.forgetMass();
            }
            return Step.OVER;
        }

        /** One body alone has nothing to meet but the world: the wall ahead, or else the ground. */
        private static void drive(KinesisHand hand, LivingEntity body, float damage) {
            Vec3 centre = body.getBoundingBox().getCenter();
            Vec3 look = hand.caster().getLookAngle();
            BlockHitResult wall = hand.level().clip(new ClipContext(centre, centre.add(look.scale(CLAP_REACH)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, hand.caster()));
            Vec3 velocity = wall.getType() == HitResult.Type.BLOCK ? look.scale(HandMath.throwCap(hand.rung()) / 20.0D)
                    : new Vec3(0.0D, -CLAP_DROP_SPEED, 0.0D);
            Consumer<LivingEntity> finisher = hit -> finish(hand, hit, MagicContent.TELEKINESIS_CLAP, damage);
            Thrown.launch(hand.caster(), body, velocity, MagicContent.TELEKINESIS_CLAP, hand.impactScale(), finisher);
        }
    }
}

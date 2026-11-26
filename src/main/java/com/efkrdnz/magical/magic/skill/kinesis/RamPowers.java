package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.kinesis.HandMath;
import com.efkrdnz.magical.magic.kinesis.HoldMath;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ram: what is held is a weapon, and stays in the hand to be used again. Nothing here kills outright. */
final class RamPowers {
    private RamPowers() {}

    /** Two or more of what is held, apart and then into each other; the lighter pays more for it. */
    static final class Knock implements HoldPower {
        private static final int APART_TICKS = 7;
        private static final int MEET_TICKS = 11;
        private static final double APART = 1.7D;
        private static final double CLOSE = 0.6D;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.KNOCK;
        }

        @Override
        public boolean twoHanded() {
            return true;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            if (age <= APART_TICKS) {
                hand.carry(APART);
                return Step.GOING;
            }
            Vec3 middle = hand.middle();
            for (HeldThing held : hand.things()) {
                held.swing(held.centre().lerp(middle, CLOSE));
            }
            if (hand.mass() != null) {
                hand.mass().swing(hand.mass().centre().lerp(middle, CLOSE));
            }
            if (age < MEET_TICKS) {
                return Step.GOING;
            }
            meet(hand, middle);
            return Step.DONE;
        }

        private static void meet(KinesisHand hand, Vec3 at) {
            double all = hand.mass() == null ? 0.0D : hand.mass().size();
            for (HeldThing held : hand.things()) {
                all += held.volume();
            }
            double speed = HoldMath.knockSpeed(hand.rung()) * Math.max(0.1D, hand.stats(MagicContent.TELEKINESIS_KNOCK).speed());
            float blow = HandMath.impact(speed, hand.stats(MagicContent.TELEKINESIS_KNOCK).damage());
            for (HeldThing held : List.copyOf(hand.things())) {
                if (held.entity instanceof LivingEntity body) {
                    double own = held.volume();
                    hand.hurt(body, MagicContent.TELEKINESIS_KNOCK, (float) (blow * HoldMath.knockShare(own, all - own)));
                }
            }
            hand.sound(MagicalSounds.KINESIS_IMPACT.get(), at, 1.3F, 0.9F);
            hand.level().sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 16, 0.3D, 0.3D, 0.3D, 0.3D);
            hand.level().sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 8, 0.2D, 0.2D, 0.2D, 0.06D);
        }
    }

    /** Everything held, driven into what is aimed at; then the spring brings it home. */
    static final class Batter implements HoldPower {
        private static final int MAX_TICKS = 16;
        private static final double ARRIVED_SQR = 0.6D;
        private static final float OWN_SHARE = 0.5F;
        private static final double MASS_BLOW = 1.5D;

        private final Set<UUID> met = new HashSet<>();
        private Vec3 aim;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.BATTER;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            if (aim == null) {
                aim = hand.aimPoint();
                hand.sound(MagicalSounds.KINESIS_THROW.get(), hand.middle(), 1.0F, 0.8F);
            }
            MagicSkillDefinition skill = MagicContent.TELEKINESIS_BATTER;
            double step = HandMath.throwCap(hand.rung()) * Math.max(0.1D, hand.stats(skill).speed()) / 20.0D;
            boolean landed = false;
            for (HeldThing held : List.copyOf(hand.things())) {
                landed |= drive(hand, held, step);
            }
            if (hand.mass() != null) {
                HandMass mass = hand.mass();
                mass.swing(toward(mass.centre(), aim, step));
                boolean hit = strike(hand, new AABB(mass.centre(), mass.centre()).inflate(mass.radius()), step, MASS_BLOW);
                landed |= hit || mass.velocity().length() < step * 0.4D || mass.centre().distanceToSqr(aim) < ARRIVED_SQR;
            }
            if (!landed && age < MAX_TICKS) {
                return Step.GOING;
            }
            if (landed) {
                hand.sound(MagicalSounds.KINESIS_IMPACT.get(), aim, 1.2F, 0.85F);
                hand.level().sendParticles(ParticleTypes.POOF, aim.x, aim.y, aim.z, 12, 0.4D, 0.4D, 0.4D, 0.08D);
            }
            return Step.DONE;
        }

        private boolean drive(KinesisHand hand, HeldThing held, double step) {
            MagicSkillDefinition skill = MagicContent.TELEKINESIS_BATTER;
            double lost = held.swing(toward(held.centre(), aim, step));
            boolean hit = strike(hand, held.entity.getBoundingBox(), step, 1.0D);
            boolean wall = lost > HandMath.SAFE_SPEED;
            if ((hit || wall) && held.entity instanceof LivingEntity body) {
                hand.hurt(body, skill, HandMath.impact(wall ? lost : step * 20.0D, hand.stats(skill).damage()) * OWN_SHARE);
            }
            return hit || wall || held.centre().distanceToSqr(aim) < ARRIVED_SQR;
        }

        private static Vec3 toward(Vec3 from, Vec3 to, double step) {
            Vec3 way = to.subtract(from);
            return way.lengthSqr() <= step * step ? to : from.add(way.normalize().scale(step));
        }

        private boolean strike(KinesisHand hand, AABB box, double step, double scale) {
            boolean any = false;
            for (LivingEntity other : hand.enemies(box.inflate(0.5D))) {
                if (!met.add(other.getUUID())) {
                    continue;
                }
                any = true;
                hand.hurt(other, MagicContent.TELEKINESIS_BATTER,
                        (float) (HandMath.impact(step * 20.0D, hand.stats(MagicContent.TELEKINESIS_BATTER).damage()) * scale));
                Vec3 look = hand.caster().getLookAngle();
                double push = hand.stats(MagicContent.TELEKINESIS_BATTER).knockback();
                KinesisService.impel(other, new Vec3(look.x, 0.0D, look.z).scale(push).add(0.0D, 0.3D, 0.0D));
            }
            return any;
        }
    }
}

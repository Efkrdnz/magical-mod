package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.kinesis.HandMath;
import com.efkrdnz.magical.magic.kinesis.HoldMath;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Cast: what is held leaves the hand, straight out of it or round and round first. */
final class CastPowers {
    private CastPowers() {}

    /** Straight at what the wielder looks at, as fast as the rung throws, no swing asked. */
    static final class Launch implements HoldPower {
        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            Vec3 aim = hand.aimPoint();
            Vec3 look = hand.caster().getLookAngle();
            var stats = hand.stats(MagicContent.TELEKINESIS_LAUNCH);
            double speed = HandMath.throwCap(hand.rung()) * Math.max(0.1D, stats.speed()) / 20.0D;
            hand.loose(MagicContent.TELEKINESIS_LAUNCH, stats.damage(), at -> {
                Vec3 way = aim.subtract(at);
                // Something already past the aim goes on along the look rather than back.
                return (way.dot(look) < 1.0D ? look : way.normalize()).scale(speed);
            });
            hand.sound(MagicalSounds.KINESIS_THROW.get(), hand.caster().position(), 1.1F, 0.95F - hand.rung() * 0.05F);
            return Step.OVER;
        }
    }

    /** Round the wielder like a flail, faster every turn, until the button comes up and it flies. */
    static final class Whirl implements HoldPower {
        private static final int STRIKE_EVERY = 10;
        private static final double CHEST = 0.65D;
        private static final double OFF_THE_GROUND = 0.15D;
        private static final float WALL_SHARE = 0.5F;
        /** The base damage of the skill, which is what one unit of a collision is worth. */
        private static final float UNIT = 3.0F;

        private final Map<UUID, Integer> struck = new HashMap<>();
        private double angle = Double.NaN;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.WHIRL;
        }

        @Override
        public boolean held() {
            return true;
        }

        @Override
        public boolean costly() {
            return true;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            double turn = HoldMath.whirlSpeed(age, hand.rung()) * Math.max(0.1D, hand.stats(MagicContent.TELEKINESIS_WHIRL).speed());
            if (letGo) {
                fly(hand, turn);
                return Step.OVER;
            }
            Vec3 feet = hand.caster().position();
            if (Double.isNaN(angle)) {
                Vec3 first = hand.middle().subtract(feet);
                angle = Math.atan2(first.z, first.x);
            }
            angle += turn;
            List<HeldThing> things = hand.things();
            int n = things.size() + (hand.mass() == null ? 0 : 1);
            for (int i = 0; i < things.size(); i++) {
                swing(hand, things.get(i), feet, angle + Math.PI * 2.0D * i / n, turn, age);
            }
            if (hand.mass() != null) {
                HandMass mass = hand.mass();
                double radius = HoldMath.whirlRadius(hand.rung(), mass.radius() * 2.0D);
                Vec3 centre = centre(hand, feet, mass.radius());
                mass.swing(HoldMath.whirlPoint(centre, angle + Math.PI * 2.0D * things.size() / n, radius));
                sweep(hand, new AABB(mass.centre(), mass.centre()).inflate(mass.radius()), turn * radius * 20.0D, feet, age);
            }
            if (age % Math.max(4, (int) (14 - turn * 14.0D)) == 0) {
                hand.sound(MagicalSounds.KINESIS_THROW.get(), hand.middle(), 0.5F, (float) (0.7D + turn * 0.8D));
            }
            return Step.GOING;
        }

        private static void fly(KinesisHand hand, double turn) {
            double cap = HandMath.throwCap(hand.rung()) / 20.0D;
            double speed = Math.min(cap, turn * HoldMath.whirlRadius(hand.rung(), 1.0D) * 1.15D);
            hand.loose(MagicContent.TELEKINESIS_WHIRL, unit(hand), at -> hand.caster().getLookAngle().scale(speed));
            hand.sound(MagicalSounds.KINESIS_THROW.get(), hand.caster().position(), 1.0F, 1.0F);
        }

        private static float unit(KinesisHand hand) {
            return hand.stats(MagicContent.TELEKINESIS_WHIRL).damage() / UNIT;
        }

        /** The middle of the circle for a thing this tall: chest height, or high enough to clear the ground. */
        private static Vec3 centre(KinesisHand hand, Vec3 feet, double halfHeight) {
            return feet.add(0.0D, Math.max(hand.caster().getBbHeight() * CHEST, halfHeight + OFF_THE_GROUND), 0.0D);
        }

        private void swing(KinesisHand hand, HeldThing thing, Vec3 feet, double at, double turn, int age) {
            double radius = HoldMath.whirlRadius(hand.rung(), thing.size);
            double lost = thing.swing(HoldMath.whirlPoint(centre(hand, feet, thing.entity.getBbHeight() * 0.5D), at, radius));
            sweep(hand, thing.entity.getBoundingBox(), turn * radius * 20.0D, feet, age);
            if (lost > HandMath.SAFE_SPEED && thing.entity instanceof LivingEntity body && due(body, age)) {
                hand.hurt(body, MagicContent.TELEKINESIS_WHIRL, HandMath.impact(lost, unit(hand)) * WALL_SHARE);
                hand.sound(MagicalSounds.KINESIS_IMPACT.get(), body.position(), 0.7F, 1.1F);
            }
        }

        private void sweep(KinesisHand hand, AABB box, double speed, Vec3 feet, int age) {
            float blow = Math.max(hand.damage(MagicContent.TELEKINESIS_WHIRL), HandMath.impact(speed, unit(hand)));
            double push = hand.stats(MagicContent.TELEKINESIS_WHIRL).knockback();
            for (LivingEntity other : hand.enemies(box.inflate(0.4D))) {
                if (!due(other, age)) {
                    continue;
                }
                hand.hurt(other, MagicContent.TELEKINESIS_WHIRL, blow);
                SkillTargets.shove(other, feet, push + speed * 0.015D, 0.25D);
                hand.sound(MagicalSounds.KINESIS_IMPACT.get(), other.position(), 0.9F, 1.0F);
            }
        }

        private boolean due(LivingEntity body, int age) {
            Integer last = struck.get(body.getUUID());
            if (last != null && age - last < STRIKE_EVERY) {
                return false;
            }
            struck.put(body.getUUID(), age);
            return true;
        }
    }
}

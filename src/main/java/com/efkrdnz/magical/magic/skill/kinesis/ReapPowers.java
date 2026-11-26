package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.entity.soul.SoulGolemEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.skill.kinesis.soul.ExchangeService;
import com.efkrdnz.magical.magic.skill.kinesis.soul.ReapService;
import com.efkrdnz.magical.magic.skill.kinesis.soul.SoulRules;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The Reap Hold: a soul into the ground that is held, and one for another. */
final class ReapPowers {
    private static final String SAID = "message.magical.kinesis.reap.";

    private ReapPowers() {}

    /** Those held that have a soul to give; nobody who plays. */
    private static List<LivingEntity> souled(KinesisHand hand) {
        return hand.bodies().stream().filter(body -> !(body instanceof Player) && SoulRules.hasSoul(body) && !ExchangeService.isExchanged(body)).toList();
    }

    /** The ground turns in the hands, is drawn in tight, and stands up. */
    static final class Animate implements HoldPower {
        private static final int SOUL_IN = 18;
        private static final int RISES = 30;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.ANIMATE;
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
        public String refusal(KinesisHand hand) {
            if (hand.mass() == null || hand.mass().size() == 0) {
                return SAID + "needs_ground";
            }
            return souled(hand).isEmpty() && ReapService.spares(hand.caster()) == 0 ? SAID + "needs_soul" : null;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(1.0D);
            if (hand.mass() == null) {
                return hand.things().isEmpty() ? Step.OVER : Step.DONE;
            }
            Vec3 at = hand.mass().centre();
            if (age == 1) {
                hand.sound(MagicalSounds.REAP_ANIMATE.get(), at, 1.4F, 1.0F);
            }
            if (age < SOUL_IN && age % 2 == 0) {
                double ring = 0.6D + hand.mass().radius() * (1.0D - age / (double) SOUL_IN);
                hand.level().sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 4, ring * 0.6D, ring * 0.6D, ring * 0.6D, 0.02D);
            }
            if (age < RISES) {
                return Step.GOING;
            }
            rise(hand, at);
            return hand.things().isEmpty() ? Step.OVER : Step.DONE;
        }

        private static void rise(KinesisHand hand, Vec3 at) {
            List<LivingEntity> bodies = souled(hand);
            LivingEntity giver = bodies.isEmpty() ? null : bodies.get(0);
            if (giver == null && ReapService.spares(hand.caster()) == 0) {
                return;
            }
            MagicSkillResolvedStats stats = hand.stats(MagicContent.REAP_ANIMATE);
            HandMass.Given given = hand.mass().given();
            SoulGolemEntity golem = SoulGolemEntity.raise(hand.caster(), at, given.states(), given.kept(), stats, giver);
            if (golem == null) {
                return;
            }
            hand.mass().giveUp();
            hand.forgetMass();
            if (giver == null) {
                ReapService.spend(hand.caster());
            } else {
                hand.things().stream().filter(held -> held.entity == giver).findFirst().ifPresent(held -> {
                    held.release();
                    hand.things().remove(held);
                });
                MagicStatusService.apply(giver, MagicStatus.SOULLESS, stats.durationTicks() + 40, MagicContent.REAP_ANIMATE.id(), hand.caster());
            }
            hand.level().sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 40, golem.getBbWidth() * 0.4D, golem.getBbHeight() * 0.3D, golem.getBbWidth() * 0.4D, 0.08D);
            ApexQuake.shake(hand.level(), golem.position(), 0.3D, 24.0D, 12);
        }
    }

    /** Two of them are drawn apart, and what is in each goes over to the other. */
    static final class Exchange implements HoldPower {
        static final int TICKS = 30;
        private static final int CROSS = 8;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.EXCHANGE;
        }

        @Override
        public boolean twoHanded() {
            return true;
        }

        @Override
        public String refusal(KinesisHand hand) {
            return souled(hand).size() < 2 ? SAID + "needs_two_souls" : null;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(1.0D + 0.8D * Math.min(1.0D, age / (double) CROSS));
            List<LivingEntity> bodies = souled(hand);
            if (bodies.size() < 2) {
                return Step.DONE;
            }
            LivingEntity one = bodies.get(0);
            LivingEntity other = bodies.get(1);
            if (age == CROSS) {
                hand.sound(MagicalSounds.REAP_EXCHANGE.get(), hand.middle(), 1.3F, 1.0F);
            }
            if (age < TICKS) {
                return Step.GOING;
            }
            ExchangeService.exchange(hand.caster(), one, other, hand.stats(MagicContent.REAP_EXCHANGE).durationTicks());
            for (LivingEntity body : List.of(one, other)) {
                Vec3 at = body.getBoundingBox().getCenter();
                hand.level().sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 14, 0.25D, 0.35D, 0.25D, 0.04D);
                hand.sound(MagicalSounds.REAP_HOME.get(), at, 0.9F, 1.2F);
            }
            return Step.DONE;
        }
    }
}

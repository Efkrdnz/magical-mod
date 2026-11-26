package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.kinesis.InstantKill;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.sound.Resonance;
import com.efkrdnz.magical.magic.skill.kinesis.sound.Kindred;
import com.efkrdnz.magical.magic.skill.kinesis.sound.Shattering;
import com.efkrdnz.magical.magic.sound.Riff;
import com.efkrdnz.magical.network.ResoundShowPayload;
import com.efkrdnz.magical.network.ResoundShowPayload.Kind;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Resound Hold: a thing is struck and its kind rings with it, or hummed at until it comes apart. */
final class ResoundPowers {
    private static final String SAID = "message.magical.kinesis.resound.";
    private static final int RGB = 0xF4E6C0;
    private static final double SEEN = 96.0D;

    private ResoundPowers() {}

    private static String refusal(KinesisHand hand) {
        return hand.bodies().isEmpty() && (hand.mass() == null || hand.mass().size() == 0) ? SAID + "needs_thing" : null;
    }

    private static void shell(KinesisHand hand, Vec3 at, double reach, double speed, int note, int rgb) {
        PacketDistributor.sendToPlayersNear(hand.level(), null, at.x, at.y, at.z, SEEN,
                new ResoundShowPayload(Kind.SHELL, hand.caster().getId(), 0, at, Vec3.ZERO, (float) reach, 0.0F, (float) speed, note, rgb));
    }

    /** Stood on one palm and flicked: what is of its kind rings too. */
    static final class Fork implements HoldPower {
        static final int FLICKED = 8;
        private static final int TICKS = 32;
        private static final int LONGEST = 80;
        private static final double REACH = 24.0D;
        private static final double SPEED = 2.0D;
        private static final int MOST = 24;
        private static final float OWN = 1.5F;
        private static final double GROUND = 12.0D;
        private static final int BLOCKS = 64;

        private final Map<LivingEntity, Integer> due = new HashMap<>();

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.FORK;
        }

        @Override
        public boolean twoHanded() {
            return true;
        }

        @Override
        public String refusal(KinesisHand hand) {
            return ResoundPowers.refusal(hand);
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(1.0D);
            if (age == FLICKED) {
                rings(hand);
            }
            MagicSkillResolvedStats stats = hand.stats(MagicContent.RESOUND_FORK);
            due.entrySet().removeIf(entry -> {
                if (entry.getValue() > age) {
                    return false;
                }
                LivingEntity body = entry.getKey();
                hand.hurt(body, MagicContent.RESOUND_FORK, stats.damage());
                body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, stats.durationTicks(), 3, false, false, true));
                Vec3 at = body.getBoundingBox().getCenter();
                shell(hand, at, 1.3D, 0.5D, 16, RGB);
                hand.sound(MagicalSounds.RESOUND_RING.get(), at, 0.6F, 1.3F + 0.2F * hand.level().random.nextFloat());
                return true;
            });
            return age < TICKS || !due.isEmpty() && age < LONGEST ? Step.GOING : hand.things().isEmpty() && hand.mass() == null ? Step.OVER : Step.DONE;
        }

        private void rings(KinesisHand hand) {
            Vec3 at = hand.middle();
            MagicSkillResolvedStats stats = hand.stats(MagicContent.RESOUND_FORK);
            double reach = REACH * Math.sqrt(stats.size());
            hand.sound(MagicalSounds.RESOUND_FORK.get(), at, 1.6F, 1.0F);
            shell(hand, at, reach, SPEED, 14, RGB);
            for (LivingEntity body : hand.bodies()) {
                hand.hurt(body, MagicContent.RESOUND_FORK, stats.damage() * OWN);
                hand.enemies(body.getBoundingBox().inflate(reach)).stream()
                        .filter(other -> other.getType() == body.getType() && other.isAlive() && other.distanceToSqr(at) <= reach * reach)
                        .limit(Math.max(0, MOST - due.size()))
                        .forEach(other -> due.putIfAbsent(other, FLICKED + (int) (Math.sqrt(other.distanceToSqr(at)) / SPEED)));
            }
            if (hand.mass() != null) {
                Block kind = hand.mass().kind();
                if (kind != null) {
                    hand.mass().pop(kind);
                    Shattering.start(hand.caster(), kind, hand.mass().origin(), GROUND, BLOCKS, SPEED, true);
                }
            }
        }
    }

    /** Hummed at, up and down the scale, until it is the note it cannot stand. */
    static final class Shatter implements HoldPower {
        private static final double BURST = 8.0D;
        private static final int BLOCKS = 600;
        private static final double SPEED = 0.7D;

        private int note = Resonance.START;
        private int gained;
        private int lastBeat;
        private boolean moved = true;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.RESONATE;
        }

        @Override
        public boolean twoHanded() {
            return true;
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
        public String refusal(KinesisHand hand) {
            return ResoundPowers.refusal(hand);
        }

        @Override
        public boolean notch(int way) {
            note = Resonance.step(note, way);
            moved = true;
            return true;
        }

        /** Told in how far it has come, so the hands shake with it. */
        @Override
        public int shown(int age) {
            return age % 90 + 100 * gained;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(1.0D);
            String kind = kind(hand);
            if (kind == null || letGo) {
                return Step.DONE;
            }
            int wanted = Resonance.noteOf(kind);
            gained = Math.max(0, gained + Resonance.gain(note, wanted));
            hum(hand, age, wanted);
            if (gained < Resonance.GIVES) {
                return Step.GOING;
            }
            return gives(hand);
        }

        private static String kind(KinesisHand hand) {
            List<LivingEntity> bodies = hand.bodies();
            if (!bodies.isEmpty()) {
                return Kindred.kind(bodies.get(0));
            }
            Block block = hand.mass() == null ? null : hand.mass().kind();
            return block == null ? null : Kindred.kind(block);
        }

        private void hum(KinesisHand hand, int age, int wanted) {
            Vec3 at = hand.middle();
            int beat = Resonance.beat(note, wanted);
            boolean isOn = beat == 0;
            if (moved || age - lastBeat >= (isOn ? 4 : beat)) {
                moved = false;
                lastBeat = age;
                float swell = isOn ? 0.9F + 0.06F * gained : 0.8F;
                hand.sound(isOn ? MagicalSounds.RESOUND_RING.get() : MagicalSounds.RESOUND_BEAT.get(), at, swell, Riff.pitchRate(note));
                shell(hand, at, isOn ? 1.2D + 0.08D * gained : 0.9D, isOn ? 0.6D : 0.25D, note, isOn ? 0xFFD98A : RGB);
                hand.caster().displayClientMessage(Component.translatable(SAID + "note", scale()), true);
            }
        }

        /** Where on the scale it is, and nothing about where it should be. */
        private Component scale() {
            Component marked = Component.literal("|").withStyle(gained > 0 ? ChatFormatting.GOLD : ChatFormatting.WHITE);
            return Component.literal("·".repeat(note)).withStyle(ChatFormatting.GRAY).append(marked)
                    .append(Component.literal("·".repeat(Resonance.NOTES - 1 - note)).withStyle(ChatFormatting.GRAY));
        }

        private Step gives(KinesisHand hand) {
            Vec3 at = hand.middle();
            MagicSkillResolvedStats stats = hand.stats(MagicContent.RESOUND_SHATTER);
            hand.sound(MagicalSounds.RESOUND_SHATTER.get(), at, 2.0F, 0.8F);
            shell(hand, at, 5.0D, 1.2D, note, 0xFFE9B0);
            ApexQuake.shake(hand.level(), at, 0.25D, 24.0D, 8);
            List<LivingEntity> bodies = hand.bodies();
            if (!bodies.isEmpty()) {
                EntityType<?> kind = bodies.get(0).getType();
                for (LivingEntity body : bodies) {
                    if (body.getType() == kind && !InstantKill.kill(hand.caster(), body, MagicContent.RESOUND_SHATTER)) {
                        hand.hurt(body, MagicContent.RESOUND_SHATTER, stats.damage());
                    }
                }
                hand.things().removeIf(held -> {
                    boolean isGone = held.entity instanceof LivingEntity body && !body.isAlive();
                    if (isGone) {
                        held.release();
                    }
                    return isGone;
                });
            } else if (hand.mass() != null) {
                Block kind = hand.mass().kind();
                hand.mass().burst(MagicContent.RESOUND_SHATTER, stats.damage() * 0.5F);
                hand.forgetMass();
                Vec3 struck = looked(hand);
                if (kind != null && struck != null) {
                    Shattering.start(hand.caster(), kind, struck, BURST * Math.sqrt(stats.size()), BLOCKS, SPEED, false);
                }
            }
            return hand.things().isEmpty() && hand.mass() == null ? Step.OVER : Step.DONE;
        }

        /** The ground in the crosshair; null in the open. */
        private static Vec3 looked(KinesisHand hand) {
            BlockHitResult hit = KinesisService.blockRay(hand.caster(), KinesisLadder.range(hand.rung()));
            return hit.getType() == HitResult.Type.BLOCK ? Vec3.atCenterOf(hit.getBlockPos()) : null;
        }
    }
}

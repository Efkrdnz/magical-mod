package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.steel.BlockSword;
import com.efkrdnz.magical.magic.kinesis.steel.PinPose;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordDraws;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordPins;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The Swordhand Hold: a sword out of what is held, or every sword into it. */
final class SteelPowers {
    private static final String SAID = "message.magical.kinesis.swordhand.";

    private SteelPowers() {}

    /** Out of a creature, or the ground itself made one. */
    static final class Draw implements HoldPower {
        /** Ticks to the sword coming free, and to it being behind the back. */
        private static final int FREE = 15;
        private static final int TAKEN = 24;
        private static final int MADE = 28;

        private LivingEntity body;
        private ItemStack sword = ItemStack.EMPTY;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.DRAW;
        }

        @Override
        public boolean twoHanded() {
            return true;
        }

        /** The wound may be the end of it, and the sword is out all the same. */
        @Override
        public boolean lingers() {
            return !sword.isEmpty();
        }

        @Override
        public String refusal(KinesisHand hand) {
            List<LivingEntity> bodies = hand.bodies();
            if (!bodies.isEmpty()) {
                return SwordDraws.refusal(hand.caster(), bodies.getFirst());
            }
            if (hand.mass() == null) {
                return SAID + "draw.nothing";
            }
            return hand.mass().size() < BlockSword.LEAST ? SAID + "draw.few" : null;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            if (age == 1 && !hand.bodies().isEmpty()) {
                body = hand.bodies().getFirst();
            }
            return body != null ? out(hand, age) : made(hand, age);
        }

        private Step out(KinesisHand hand, int age) {
            hand.carry(1.0D);
            if (sword.isEmpty() && (!body.isAlive() || hand.things().stream().noneMatch(held -> held.entity == body))) {
                return hand.things().isEmpty() && hand.mass() == null ? Step.OVER : Step.DONE;
            }
            Vec3 at = body.getBoundingBox().getCenter();
            if (age == 2) {
                hand.sound(MagicalSounds.SWORDHAND_PULL.get(), at, 1.2F, 1.0F);
            }
            if (age == FREE) {
                if (SwordDraws.refusal(hand.caster(), body) != null) {
                    return Step.DONE;
                }
                boolean isPlayer = body instanceof Player;
                sword = SwordDraws.draw(hand.caster(), body);
                SwordDraws.keep(hand.caster(), sword, isPlayer);
                hand.hurt(body, MagicContent.SWORDHAND_DRAW, SwordDraws.taken(body));
                hand.level().sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.3D, at.z, 14, 0.2D, 0.3D, 0.2D, 0.3D);
            }
            if (age < TAKEN) {
                return Step.GOING;
            }
            return hand.things().isEmpty() && hand.mass() == null ? Step.OVER : Step.DONE;
        }

        private static Step made(KinesisHand hand, int age) {
            HandMass mass = hand.mass();
            if (mass == null || mass.size() < BlockSword.LEAST) {
                return hand.things().isEmpty() ? Step.OVER : Step.DONE;
            }
            if (age == 1) {
                mass.arrange(places(hand, BlockSword.of(mass.size())));
                hand.sound(MagicalSounds.SWORDHAND_MAKE.get(), mass.centre(), 1.5F, 1.0F);
            }
            mass.arranged(age / (MADE - 4.0D));
            hand.carry(1.0D);
            if (age < MADE) {
                return Step.GOING;
            }
            HandMass.Given given = mass.given();
            if (!SwordhandService.wield(hand.caster(), given.states(), given.kept())) {
                return Step.DONE;
            }
            mass.giveUp();
            hand.forgetMass();
            return Step.OVER;
        }

        /** Standing on its pommel before the wielder, its flat to them. */
        private static List<Vec3> places(KinesisHand hand, BlockSword sword) {
            Vec3 look = hand.caster().getLookAngle();
            Vec3 ahead = new Vec3(look.x, 0.0D, look.z);
            ahead = ahead.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : ahead.normalize();
            Vec3 right = new Vec3(-ahead.z, 0.0D, ahead.x);
            List<Vec3> places = new ArrayList<>();
            for (BlockSword.Cell cell : sword.cells()) {
                places.add(right.scale(cell.x()).add(0.0D, cell.y() - sword.length() * 0.5D, 0.0D).add(ahead.scale(cell.z())));
            }
            return places;
        }
    }

    /** They ring it round, hang, and go in; the hand opens and leaves it on them. */
    static final class Pincushion implements HoldPower {
        private static final double APART = 1.6D;

        private SwordPins pins;

        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.PINCUSHION;
        }

        @Override
        public String refusal(KinesisHand hand) {
            if (targets(hand).isEmpty() && hand.mass() == null) {
                return "message.magical.kinesis.needs_body";
            }
            return SwordPins.hasSwords(hand.caster()) ? null : SAID + "pin.none";
        }

        private static List<LivingEntity> targets(KinesisHand hand) {
            return hand.bodies().stream().filter(body -> !KinesisService.spared(hand.caster(), body)).toList();
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(1.0D + APART * Math.min(1.0D, age / (double) PinPose.COMES));
            HandMass mass = hand.mass();
            if (age == 1) {
                pins = SwordPins.begin(hand.caster(), targets(hand), mass == null ? null : mass.centre(), mass == null ? 0.0D : mass.radius());
                hand.sound(MagicalSounds.SWORDHAND_HOST.get(), hand.middle(), 1.0F, 1.2F);
            }
            if (!pins.hears(mass == null ? null : mass.centre())) {
                return hand.things().isEmpty() && mass == null ? Step.OVER : Step.DONE;
            }
            if (age < PinPose.IN) {
                return Step.GOING;
            }
            pins.goIn();
            if (mass != null) {
                mass.shatters();
                hand.forgetMass();
            }
            return Step.OVER;
        }
    }
}

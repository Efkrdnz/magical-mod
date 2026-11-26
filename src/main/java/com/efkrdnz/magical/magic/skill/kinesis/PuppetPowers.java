package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.kinesis.puppet.Puppetry;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.Ties;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The Puppeteer Hold: what is held strung up over it, and what is held tied to something else. */
final class PuppetPowers {
    private static final String SAID = "message.magical.kinesis.puppet.";
    /** Ticks of the flick that throws the string up, or across. */
    private static final int THROWS = 6;

    private PuppetPowers() {}

    /** Every thing held that lives. */
    private static List<Entity> bodies(KinesisHand hand) {
        return hand.things().stream().map(held -> held.entity).filter(Entity::isAlive).toList();
    }

    /** Let go of whatever of these is no longer the hand's. */
    private static void letGo(KinesisHand hand, List<Entity> gone) {
        hand.things().removeIf(held -> {
            if (gone.contains(held.entity)) {
                held.release();
                return true;
            }
            return false;
        });
    }

    /** Up on a string to the ceiling, or to a hand in the air. Sneaking, a sentry. Ground in the hand, a boulder. */
    static final class Hang implements HoldPower {
        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.HANG;
        }

        @Override
        public String refusal(KinesisHand hand) {
            return bodies(hand).isEmpty() && (hand.mass() == null || hand.mass().size() == 0) ? SAID + "nothing_to_hang" : null;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(1.0D);
            if (age < THROWS) {
                return Step.GOING;
            }
            ServerPlayer caster = hand.caster();
            List<Entity> bodies = bodies(hand);
            if (!bodies.isEmpty() && Ties.hang(caster, bodies, caster.isShiftKeyDown()) > 0) {
                letGo(hand, bodies.stream().filter(Ties::isTied).toList());
            }
            if (hand.mass() != null && hand.mass().size() > 0) {
                HandMass.Given given = hand.mass().given();
                if (Ties.hangBoulder(caster, hand.mass().centre(), given.states(), given.kept())) {
                    hand.mass().giveUp();
                    hand.forgetMass();
                }
            }
            hand.sound(MagicalSounds.PUPPET_FLICK.get(), hand.middle(), 1.0F, 0.7F);
            return hand.things().isEmpty() && hand.mass() == null ? Step.OVER : Step.DONE;
        }
    }

    /** Tied to what is looked at; to each other when it is nothing. */
    static final class Knot implements HoldPower {
        @Override
        public KinesisHand.Phase phase() {
            return KinesisHand.Phase.KNOT;
        }

        @Override
        public String refusal(KinesisHand hand) {
            List<Entity> bodies = bodies(hand);
            if (bodies.isEmpty()) {
                return SAID + "nothing_to_knot";
            }
            return bodies.size() < 2 && looked(hand, bodies) == null ? SAID + "nothing_to_knot_to" : null;
        }

        @Override
        public Step tick(KinesisHand hand, int age, boolean letGo) {
            hand.carry(1.0D);
            if (age < THROWS) {
                return Step.GOING;
            }
            List<Entity> bodies = bodies(hand);
            HitResult at = looked(hand, bodies);
            Entity to = at instanceof EntityHitResult hit ? hit.getEntity() : null;
            Vec3 block = at instanceof BlockHitResult hit ? hit.getLocation() : null;
            if (Ties.knot(hand.caster(), bodies, to, block) > 0) {
                letGo(hand, bodies.stream().filter(Ties::isTied).toList());
            }
            hand.sound(MagicalSounds.PUPPET_FLICK.get(), hand.middle(), 1.0F, 1.2F);
            return hand.things().isEmpty() && hand.mass() == null ? Step.OVER : Step.DONE;
        }

        /** What its wielder looks at past what they hold: a body, else a block; null for open air. */
        private static HitResult looked(KinesisHand hand, List<Entity> held) {
            ServerPlayer caster = hand.caster();
            Vec3 eye = caster.getEyePosition();
            Vec3 end = eye.add(caster.getLookAngle().scale(Puppetry.KNOT_REACH));
            BlockHitResult wall = caster.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            Vec3 until = wall.getType() == HitResult.Type.MISS ? end : wall.getLocation();
            EntityHitResult body = ProjectileUtil.getEntityHitResult(caster.level(), caster, eye, until, new AABB(eye, until).inflate(1.0D),
                    entity -> entity.isAlive() && entity.isPickable() && !held.contains(entity) && entity != caster, 0.3F);
            if (body != null) {
                return body;
            }
            return wall.getType() == HitResult.Type.MISS ? null : wall;
        }
    }
}

package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.HoldMath;
import com.efkrdnz.magical.magic.kinesis.ManaWell;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalParticles;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Drain: held down, what is in the bodies held flows into the wielder. Life is ordinary damage and half
 * of what it takes heals, with the overflow going to the barrier; mana is real mana, out of whoever has
 * any ({@link ManaWell}).
 */
final class DrinkPower implements HoldPower {
    /** Ticks between two sips. */
    private static final int EVERY = 10;
    private static final float HEAL_SHARE = 0.5F;
    private static final int LIFE_RGB = 0xE2404C;
    private static final int MANA_RGB = 0x58A6FF;
    private static final int STREAMS = 8;
    /** A mote is slowed as it goes; at this share of the way a tick it has just about arrived. */
    private static final double MOTE_SPEED = 0.13D;

    private final boolean life;
    private double owedMana;
    private double owedBarrier;

    DrinkPower(boolean life) {
        this.life = life;
    }

    private MagicSkillDefinition skill() {
        return life ? MagicContent.TELEKINESIS_DRINK_LIFE : MagicContent.TELEKINESIS_DRINK_MANA;
    }

    @Override
    public KinesisHand.Phase phase() {
        return life ? KinesisHand.Phase.DRINK_LIFE : KinesisHand.Phase.DRINK_MANA;
    }

    @Override
    public boolean held() {
        return true;
    }

    private List<LivingEntity> sources(KinesisHand hand) {
        return hand.bodies().stream().filter(body -> life ? ManaWell.hasLife(hand.caster(), body)
                : ManaWell.left(hand.caster(), body) > 0).toList();
    }

    @Override
    public String refusal(KinesisHand hand) {
        return sources(hand).isEmpty() ? life ? "message.magical.kinesis.no_life" : "message.magical.kinesis.no_mana" : null;
    }

    @Override
    public Step tick(KinesisHand hand, int age, boolean letGo) {
        hand.carry(1.0D);
        List<LivingEntity> sources = sources(hand);
        if (letGo || sources.isEmpty()) {
            return Step.DONE;
        }
        streams(hand, sources);
        if (age % EVERY != 0) {
            return Step.GOING;
        }
        double each = HoldMath.drinkPerBody(hand.stats(skill()).damage(), hand.rung(), sources.size()) * EVERY / 20.0D;
        if (life) {
            drinkLife(hand, sources, (float) each);
        } else {
            drinkMana(hand, sources, each);
        }
        return Step.GOING;
    }

    private void drinkLife(KinesisHand hand, List<LivingEntity> sources, float each) {
        ServerPlayer caster = hand.caster();
        float taken = 0.0F;
        for (LivingEntity body : sources) {
            float before = body.getHealth();
            hand.hurt(body, skill(), each);
            taken += Math.max(0.0F, before - Math.max(0.0F, body.getHealth()));
        }
        float heal = taken * HEAL_SHARE;
        float room = caster.getMaxHealth() - caster.getHealth();
        caster.heal(Math.min(heal, room));
        owedBarrier += Math.max(0.0F, heal - room);
        int barrier = (int) owedBarrier;
        if (barrier > 0) {
            owedBarrier -= barrier;
            PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
            state.addBarrier(barrier);
            state.sync(caster);
        }
        hand.sound(SoundEvents.WARDEN_HEARTBEAT, caster.position(), 0.7F, 1.2F);
    }

    private void drinkMana(KinesisHand hand, List<LivingEntity> sources, double each) {
        ServerPlayer caster = hand.caster();
        owedMana += each;
        int sip = (int) owedMana;
        owedMana -= sip;
        int taken = 0;
        for (LivingEntity body : sources) {
            taken += ManaWell.draw(caster, body, sip);
        }
        if (taken > 0) {
            PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
            state.addMana(taken);
            state.sync(caster);
            hand.sound(SoundEvents.AMETHYST_BLOCK_CHIME, caster.position(), 0.8F, 1.1F);
        }
    }

    private void streams(KinesisHand hand, List<LivingEntity> sources) {
        Vec3 right = hand.caster().getLookAngle().cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
        // Into the wielder's side rather than their face, so their own stream passes beside the crosshair.
        Vec3 into = hand.caster().position().add(right.scale(0.35D)).add(0.0D, hand.caster().getBbHeight() * 0.55D, 0.0D);
        TintedParticleOptions mote = new TintedParticleOptions(MagicalParticles.MOTE.get(), life ? LIFE_RGB : MANA_RGB, 1.4F);
        for (int i = 0; i < Math.min(STREAMS, sources.size()); i++) {
            LivingEntity body = sources.get(i);
            var random = hand.level().random;
            Vec3 from = body.getBoundingBox().getCenter().add(random.nextGaussian() * 0.15D,
                    random.nextGaussian() * 0.25D, random.nextGaussian() * 0.15D);
            Vec3 way = into.subtract(from).scale(MOTE_SPEED);
            hand.level().sendParticles(mote, from.x, from.y, from.z, 0, way.x, way.y, way.z, 1.0D);
        }
    }
}

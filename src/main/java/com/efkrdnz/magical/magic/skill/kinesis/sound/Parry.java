package com.efkrdnz.magical.magic.skill.kinesis.sound;

import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.kinesis.GuardRule;
import com.efkrdnz.magical.magic.kinesis.GuardRule.Answer;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.sound.Arrival;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.GuardService;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.network.ResoundShowPayload;
import com.efkrdnz.magical.network.ResoundShowPayload.Kind;
import com.efkrdnz.magical.registry.MagicalSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** A snap in time: what was about to arrive does not, and goes home. */
final class Parry {
    private static final double WATCH = 32.0D;
    private static final double HOME = 64.0D;
    private static final double WIDEST = 1.5D;
    /** Both hands feel what took both of them. */
    private static final int NUMB = 100;
    private static final double SLOWEST_BACK = 1.6D;
    private static final float ECHO = 2.0F;
    private static final double ECHO_REACH = 4.0D;
    private static final int RGB = 0xFFF6DC;

    private Parry() {}

    /** True when this snap has stopped something. */
    static boolean made(ServerPlayer player, int hand, MagicSkillResolvedStats stats) {
        Entity soonest = null;
        double near = Double.MAX_VALUE;
        for (Entity entity : Bodies.around(player.serverLevel(), player, player.getBoundingBox().inflate(WATCH),
                entity -> entity instanceof Projectile || entity instanceof CounterableSkillThreat)) {
            double far = entity.getBoundingBox().getCenter().distanceToSqr(player.getBoundingBox().getCenter());
            if (far < near && isDue(player, entity) && mayStop(player, entity)) {
                soonest = entity;
                near = far;
            }
        }
        if (soonest == null) {
            return false;
        }
        return soonest instanceof CounterableSkillThreat threat ? hush(player, hand, threat, stats) : turn(player, (Projectile) soonest);
    }

    private static boolean isDue(ServerPlayer player, Entity entity) {
        Vec3 step = GuardService.step(entity);
        double wide = entity instanceof SpellEffectEntity spell ? Math.min(WIDEST, spell.radius()) : entity.getBbWidth() * 0.5D;
        return step != null && Arrival.isDue(entity.getBoundingBox().getCenter(), step, player.getBoundingBox(), wide);
    }

    private static boolean mayStop(ServerPlayer player, Entity entity) {
        return entity instanceof CounterableSkillThreat threat ? GuardService.mayMeet(player, threat)
                : entity instanceof Projectile projectile && GuardService.mayCatch(player, projectile);
    }

    private static boolean turn(ServerPlayer player, Projectile projectile) {
        Vec3 from = projectile.position();
        Entity owner = projectile.getOwner();
        double speed = Math.max(SLOWEST_BACK, projectile.getDeltaMovement().length() * 1.2D);
        Vec3 way = owner != null && owner.level() == player.level() && owner.distanceToSqr(player) < HOME * HOME
                ? owner.getBoundingBox().getCenter().subtract(from) : projectile.getDeltaMovement().scale(-1.0D);
        projectile.setOwner(player);
        KinesisService.impel(projectile, way.normalize().scale(speed));
        seen(player.serverLevel(), player, from);
        return true;
    }

    private static boolean hush(ServerPlayer player, int hand, CounterableSkillThreat threat, MagicSkillResolvedStats stats) {
        int rung = KinesisService.rung(player);
        int power = threat.counterPower();
        Answer answer = GuardRule.magic(power, rung, MagicCounterService.forbiddenReach(rung));
        if (answer == Answer.NONE || !ResoundService.pay(player, GuardRule.mana(stats.manaCost(), power, answer))) {
            return false;
        }
        Vec3 from = threat.counterEntity().getBoundingBox().getCenter();
        Entity caster = threat.counterOwner();
        MagicCounterService.expirePrompt(player, threat);
        PrimordialService.quell(threat.counterEntity());
        if (answer.hands() > 1) {
            ReadyHands.spend(player, HandPair.BOTH, NUMB, false);
        }
        seen(player.serverLevel(), player, from);
        if (caster != null && caster.isAlive() && caster.level() == player.level() && caster.distanceToSqr(player) < HOME * HOME) {
            BurstService.loose(player, new BurstService.Sound(0, caster.getBoundingBox().getCenter(), ECHO_REACH, stats.damage() * ECHO, 0.6D, 1.0F, 4, RGB,
                    MagicContent.RESOUND_SNAP));
        }
        player.displayClientMessage(Component.translatable("message.magical.kinesis.resound.parry"), true);
        ResoundService.learn(player);
        return true;
    }

    private static void seen(ServerLevel level, ServerPlayer player, Vec3 at) {
        BurstService.show(level, new ResoundShowPayload(Kind.SHELL, player.getId(), 0, at, Vec3.ZERO, 2.4F, 0.0F, 0.8F, 22, RGB));
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 14, 0.2D, 0.2D, 0.2D, 0.4D);
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.RESOUND_PARRY.get(), SoundSource.PLAYERS, 1.6F, 1.0F);
    }
}

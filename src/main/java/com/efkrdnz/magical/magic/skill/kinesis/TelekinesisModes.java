package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.cast.CastContext;
import com.efkrdnz.magical.magic.cast.CastResult;
import com.efkrdnz.magical.magic.cast.MobCastProfile;
import com.efkrdnz.magical.magic.cast.SkillCastHandler;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.skill.SkillModule;
import com.efkrdnz.magical.magic.visual.VisualProfile;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The gestures of the Telekinesis hand as skills: hidden sub-skills that carry a price and a clock.
 * Repulse is cast whole from here; Uproot and the powers of the Holds ({@link HoldPowers}) are billed
 * by {@link KinesisHand} and act on what it holds.
 */
public final class TelekinesisModes {
    /** What is steered to the caster stops this far in front of their eyes. */
    private static final double STAND_OFF = 2.2D;

    private TelekinesisModes() {}

    /** One mode's behaviour, once the rung has been read and checked. */
    @FunctionalInterface
    public interface Mode {
        CastResult cast(CastContext ctx, ServerPlayer player, int rung);
    }

    /** A mode as a skill module: the registry handler, and the shared invisible profile. */
    public record ModeModule(MagicSkillDefinition definition, Mode mode) implements SkillModule {
        @Override
        public SkillCastHandler handler() {
            return new SkillCastHandler() {
                @Override
                public CastResult cast(CastContext ctx) {
                    if (!(ctx.caster() instanceof ServerPlayer player)) {
                        return CastResult.FAILED;
                    }
                    int rung = KinesisService.rung(ctx.state());
                    if (rung < KinesisLadder.firstRungOf(definition.id().getPath())) {
                        player.displayClientMessage(Component.translatable("message.magical.skill_locked"), true);
                        return CastResult.FAILED;
                    }
                    return mode.cast(ctx, player, rung);
                }

                @Override
                public MobCastProfile mob() {
                    return MobCastProfile.NONE;
                }
            };
        }

        @Override
        public VisualProfile.Builder profile() {
            return KinesisProfiles.mode(definition);
        }
    }

    public static void register() {
        // The powers of the Holds and Uproot happen to what a hand holds (KinesisHand); cast by id there is no hand.
        for (MagicSkillDefinition power : HoldPowers.skills()) {
            new ModeModule(power, TelekinesisModes::needsTheHand).register();
        }
        new ModeModule(MagicContent.TELEKINESIS_UPROOT, TelekinesisModes::needsTheHand).register();
        new ModeModule(MagicContent.TELEKINESIS_GUARD, (ctx, player, rung) -> says(player, "message.magical.kinesis.guard")).register();
        new ModeModule(MagicContent.TELEKINESIS_BRAWL, (ctx, player, rung) -> says(player, "message.magical.kinesis.brawl")).register();
        new ModeModule(MagicContent.TELEKINESIS_REPULSE, TelekinesisModes::repulse).register();
    }

    /** Told once, refunded by the registry: there was nothing there to take hold of. */
    static CastResult nothing(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.magical.kinesis.nothing"), true);
        return CastResult.FAILED;
    }

    static CastResult needsTheHand(CastContext ctx, ServerPlayer player, int rung) {
        player.displayClientMessage(Component.translatable("message.magical.kinesis.hand"), true);
        return CastResult.FAILED;
    }

    /** A stance of the ready hands is not cast: it is stood in. */
    public static CastResult says(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
        return CastResult.FAILED;
    }

    /** Steers a thing toward the point in front of the caster's eyes until it arrives or time runs out. */
    static final class Steer implements KinesisService.Job {
        private final ServerLevel level;
        private final ServerPlayer caster;
        private final Entity target;
        private final double speed;
        private int ticks;

        Steer(ServerLevel level, ServerPlayer caster, Entity target, double speed, int ticks) {
            this.level = level;
            this.caster = caster;
            this.target = target;
            this.speed = speed;
            this.ticks = ticks;
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public boolean tick() {
            if (!target.isAlive() || !caster.isAlive() || target.level() != level || --ticks < 0) {
                return true;
            }
            Vec3 dest = caster.getEyePosition().add(caster.getLookAngle().scale(STAND_OFF))
                    .subtract(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            Vec3 delta = dest.subtract(target.position());
            double distance = delta.length();
            target.fallDistance = 0.0F;
            if (distance < 0.6D) {
                KinesisService.impel(target, Vec3.ZERO);
                return true;
            }
            KinesisService.impel(target, delta.normalize().scale(Math.min(speed, distance * 0.5D)));
            if (ticks % 3 == 0) {
                KinesisService.motes(level, target, 2);
            }
            return false;
        }
    }

    // ---- Repulse: everything round the caster, outward ----

    static CastResult repulse(CastContext ctx, ServerPlayer player, int rung) {
        double radius = ctx.size() * Math.sqrt(KinesisLadder.force(rung));
        Vec3 centre = player.getBoundingBox().getCenter();
        List<Entity> near = com.efkrdnz.magical.magic.service.Bodies.around(ctx.level(), player, player.getBoundingBox().inflate(radius),
                entity -> KinesisService.movable(player, entity) && !KinesisService.spared(player, entity)
                        && entity.getBoundingBox().getCenter().distanceTo(centre) <= radius);
        double strength = ctx.stats().speed() * KinesisLadder.force(rung);
        for (Entity entity : near) {
            Vec3 out = entity.getBoundingBox().getCenter().subtract(centre);
            if (!(entity instanceof Projectile)) {
                out = new Vec3(out.x, 0.0D, out.z);
            }
            if (out.lengthSqr() < 1.0E-4D) {
                out = player.getLookAngle();
            }
            double falloff = 1.0D - 0.5D * Math.min(1.0D, entity.distanceTo(player) / radius);
            KinesisService.impel(entity, out.normalize().scale(strength * falloff).add(0.0D, 0.35D, 0.0D));
        }
        KinesisService.ripple(ctx.level(), player.position(), Math.min(radius, 4.0D));
        KinesisService.ripple(ctx.level(), player.position(), Math.min(radius, 8.0D));
        ctx.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(),
                SoundSource.PLAYERS, 0.8F, 0.8F);
        return CastResult.SUCCESS;
    }
}

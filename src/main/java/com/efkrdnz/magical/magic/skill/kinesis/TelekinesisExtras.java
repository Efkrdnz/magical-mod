package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.cast.CastContext;
import com.efkrdnz.magical.magic.cast.CastResult;
import com.efkrdnz.magical.magic.cast.HoldService;
import com.efkrdnz.magical.magic.cast.MobCastProfile;
import com.efkrdnz.magical.magic.cast.SkillCastHandler;
import com.efkrdnz.magical.magic.cast.SkillCastRegistry;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.MagicSinService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The "Telekinesis: X" skills up to Far Hand: Levitate and Disarm.
 *
 * <p>Each is its own skill on its own row. Every one is {@code selfManaged} and bills itself through
 * {@link #payFor}, the same shape as the sword kit, for the reason the sword kit gives: the registry's
 * windup would draw the default circle these skills do not have, and a held skill charges upkeep
 * that the registry has no notion of.</p>
 *
 * <p>A held skill hears its key through {@link HoldService}. The hold reaches the server a tick or two
 * after the press that started it, so every held job counts the first {@link #HOLD_GRACE} ticks as
 * held whatever it hears.</p>
 */
public final class TelekinesisExtras {
    static final int HOLD_GRACE = 6;
    /** Upkeep is billed once a second while a held skill is held. */
    static final int UPKEEP_INTERVAL = 20;

    private TelekinesisExtras() {}

    @FunctionalInterface
    interface Extra {
        CastResult cast(CastContext ctx, ServerPlayer player, int rung);
    }

    /** Registered straight into the cast registry: no explicit profile, nothing drawn but the motes. */
    static void register(MagicSkillDefinition definition, boolean holdable, Extra extra) {
        SkillCastRegistry.register(definition, new SkillCastHandler() {
            @Override
            public CastResult cast(CastContext ctx) {
                if (!(ctx.caster() instanceof ServerPlayer player)) {
                    return CastResult.FAILED;
                }
                int rung = KinesisService.rung(ctx.state());
                if (rung < 0) {
                    player.displayClientMessage(Component.translatable("message.magical.skill_locked"), true);
                    return CastResult.FAILED;
                }
                return extra.cast(ctx, player, rung);
            }

            @Override
            public boolean selfManaged() {
                return true;
            }

            @Override
            public boolean holdable() {
                return holdable;
            }

            @Override
            public MobCastProfile mob() {
                return MobCastProfile.NONE;
            }
        });
    }

    public static void register() {
        register(MagicContent.TELEKINESIS_LEVITATE, true, TelekinesisExtras::levitate);
        register(MagicContent.TELEKINESIS_DISARM, false, TelekinesisExtras::disarm);
    }

    /**
     * Bill a self-managed kinesis skill: refused while cooling or short of mana (and says so), else
     * the mana is spent, the clock starts and the cast counts toward the class like any other.
     */
    public static boolean payFor(ServerPlayer player, PlayerMagicState state, MagicSkillDefinition skill) {
        if (state.isSkillOnCooldown(skill.id())) {
            player.displayClientMessage(Component.translatable("message.magical.skill_cooling"), true);
            return false;
        }
        MagicSkillResolvedStats stats = skill.resolve(state.tuningFor(skill.id()));
        if (!MagicSinService.spendManaForSkill(player, state, stats.manaCost())) {
            com.efkrdnz.magical.magic.MagicCastingService.refuseForMana(player, state, stats.manaCost());
            return false;
        }
        state.setSkillCooldown(skill.id(), stats.cooldownTicks());
        com.efkrdnz.magical.magic.ClassXpService.onSpellCast(player);
        state.sync(player);
        return true;
    }

    /** One second of a held skill: mana for it, or the hold ends. */
    static boolean upkeep(ServerPlayer player, int mana) {
        PlayerMagicState state = player.getData(com.efkrdnz.magical.registry.MagicalAttachments.MAGIC_STATE);
        if (!MagicSinService.spendManaForSkill(player, state, mana)) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return false;
        }
        state.sync(player);
        return true;
    }

    /** A held job's clock: alive while the key is down (or within the grace), the caster alive, and time left. */
    abstract static class HeldJob implements KinesisService.Job {
        final ServerLevel level;
        final ServerPlayer caster;
        final MagicSkillDefinition skill;
        final int upkeepMana;
        final int maxTicks;
        int age;

        HeldJob(ServerPlayer caster, MagicSkillDefinition skill, int upkeepMana, int maxTicks) {
            this.level = caster.serverLevel();
            this.caster = caster;
            this.skill = skill;
            this.upkeepMana = upkeepMana;
            this.maxTicks = maxTicks;
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public final boolean tick() {
            age++;
            if (!caster.isAlive() || caster.level() != level || age > maxTicks) {
                return true;
            }
            if (age > HOLD_GRACE && !HoldService.isHeldSkill(caster, skill.id())) {
                return true;
            }
            if (upkeepMana > 0 && age % UPKEEP_INTERVAL == 0 && !upkeep(caster, upkeepMana)) {
                return true;
            }
            return step();
        }

        /** One held tick; true to stop early. */
        abstract boolean step();
    }

    // ---- Levitate: hold yourself up ----

    static CastResult levitate(CastContext ctx, ServerPlayer player, int rung) {
        PlayerMagicState state = ctx.state();
        if (!payFor(player, state, ctx.definition())) {
            return CastResult.HANDLED;
        }
        int upkeep = Math.max(1, ctx.definition().resolve(state.tuningFor(ctx.definition().id())).manaCost());
        KinesisService.start(new Levitation(player, ctx.definition(), upkeep, 20 * 60));
        return CastResult.HANDLED;
    }

    /**
     * Vanilla's own levitation and slow falling, refreshed a few ticks at a time: the client predicts
     * both, so the wielder floats as smoothly as under a shulker's shot and is never kicked for flying.
     */
    static final class Levitation extends HeldJob {
        private static final int REFRESH = 6;

        Levitation(ServerPlayer caster, MagicSkillDefinition skill, int upkeepMana, int maxTicks) {
            super(caster, skill, upkeepMana, maxTicks);
        }

        @Override
        boolean step() {
            boolean rising = caster.getXRot() < -20.0F;
            if (rising) {
                caster.removeEffect(MobEffects.SLOW_FALLING);
                caster.addEffect(new MobEffectInstance(MobEffects.LEVITATION, REFRESH, 1, false, false, false));
            } else {
                caster.removeEffect(MobEffects.LEVITATION);
                caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, REFRESH, 0, false, false, false));
            }
            caster.fallDistance = 0.0F;
            if (age % 4 == 0) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, caster.getX(), caster.getY() + 0.1D, caster.getZ(),
                        3, 0.3D, 0.05D, 0.3D, 0.01D);
            }
            return false;
        }

        @Override
        public void end() {
            // Only ours: the short, hidden instances this job keeps topping up.
            dropIfOurs(MobEffects.LEVITATION);
            dropIfOurs(MobEffects.SLOW_FALLING);
        }

        private void dropIfOurs(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
            MobEffectInstance instance = caster.getEffect(effect);
            if (instance != null && instance.getDuration() <= REFRESH && !instance.isVisible()) {
                caster.removeEffect(effect);
            }
        }
    }

    // ---- Disarm: the weapon in the hand you aim at ----

    static CastResult disarm(CastContext ctx, ServerPlayer player, int rung) {
        Entity aimed = KinesisService.entityAt(player, KinesisLadder.range(rung));
        if (!(aimed instanceof LivingEntity target) || target.getMainHandItem().isEmpty()) {
            TelekinesisModes.nothing(player);
            return CastResult.HANDLED;
        }
        if (KinesisService.refuses(player, target) || !payFor(player, ctx.state(), ctx.definition())) {
            return CastResult.HANDLED;
        }
        ItemStack taken = target.getMainHandItem().copy();
        target.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        Vec3 hand = target.getEyePosition().subtract(0.0D, 0.4D, 0.0D);
        ItemEntity item = new ItemEntity(ctx.level(), hand.x, hand.y, hand.z, taken);
        if (target instanceof Player) {
            // A player's weapon lands at their feet: taken out of the hand, not out of their keeping.
            item.setPickUpDelay(40);
            KinesisService.impel(item, new Vec3(0.0D, 0.25D, 0.0D));
            ctx.level().addFreshEntity(item);
        } else {
            if (target instanceof Mob mob) {
                // A mob does not get to drop it again on death as well.
                mob.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
            }
            item.setPickUpDelay(10);
            ctx.level().addFreshEntity(item);
            KinesisService.start(new TelekinesisModes.Steer(ctx.level(), player, item, 1.2D, 40));
        }
        KinesisService.motes(ctx.level(), item, 10);
        ctx.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.4F, 1.6F);
        return CastResult.HANDLED;
    }
}

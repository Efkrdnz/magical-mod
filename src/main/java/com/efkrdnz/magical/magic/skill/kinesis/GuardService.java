package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.boss.unwaking.UnwakingCounterThreatEntity;
import com.efkrdnz.magical.boss.unwaking.UnwakingDamageSource;
import com.efkrdnz.magical.entity.AscendantVerdictEntity;
import com.efkrdnz.magical.entity.TrainingThreatEntity;
import com.efkrdnz.magical.entity.apex.CatastropheEntity;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.ClassXpService;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.SoulAuthorityService;
import com.efkrdnz.magical.magic.kinesis.GuardRule;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.GuardRule.Answer;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.primordial.PrimordialService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.network.HandAnswerPayload;
import com.efkrdnz.magical.network.VowHandPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Guard stance: what the ready hands do about what comes at their wielder ({@link GuardRule}).
 *
 * <p>Two doors. What flies is met before it arrives, so that nothing it carries lands either; what has
 * no body, or was too quick, is taken at the damage event, one hit to an answer. A catastrophe is never
 * ended: the wielder is acquitted of it, as by a counter.</p>
 */
public final class GuardService {
    /** Nothing in the game covers more ground than this in the ticks that are looked ahead. */
    private static final double WATCH = 12.0D;
    private static final double LOOKAHEAD = 2.0D;
    private static final double MARGIN = 0.5D;
    private static final double WIDEST = 1.5D;
    /** Slower than this it is walking with somebody, not thrown at anybody. */
    private static final double IN_FLIGHT_SQR = 0.1D;
    /** With more of vanilla's hurt time left than this, the blow may be swallowed for nothing. */
    private static final int GRACE = 10;

    private GuardService() {}

    // ---- what flies ----

    static void watch(ServerPlayer wielder) {
        if (ReadyHands.ready(wielder) == 0) {
            return;
        }
        for (Entity entity : Bodies.around(wielder.serverLevel(), wielder, wielder.getBoundingBox().inflate(WATCH),
                entity -> entity instanceof Projectile || entity instanceof CounterableSkillThreat)) {
            if (!closing(wielder, entity)) {
                continue;
            }
            if (entity instanceof CounterableSkillThreat threat) {
                meet(wielder, threat);
            } else if (entity instanceof Projectile projectile && mayCatch(wielder, projectile)) {
                take(wielder, projectile, false);
            }
        }
    }

    /** About to arrive: in the wielder's box within two ticks of what it is doing now. */
    public static boolean closing(ServerPlayer wielder, Entity entity) {
        Vec3 at = entity.getBoundingBox().getCenter();
        Vec3 step = step(entity);
        if (step == null || step.dot(wielder.getBoundingBox().getCenter().subtract(at)) <= 0.0D) {
            return false;
        }
        double wide = entity instanceof SpellEffectEntity spell ? Math.min(WIDEST, spell.radius()) : entity.getBbWidth() * 0.5D;
        AABB box = wielder.getBoundingBox().inflate(MARGIN + wide);
        return box.contains(at) || box.clip(at, at.add(step.scale(LOOKAHEAD))).isPresent();
    }

    /** What it covers in a tick; null for what is not in flight. */
    public static Vec3 step(Entity entity) {
        Vec3 moved = new Vec3(entity.getX() - entity.xo, entity.getY() - entity.yo, entity.getZ() - entity.zo);
        boolean projectile = entity instanceof Projectile;
        Vec3 step = projectile ? entity.getDeltaMovement() : moved;
        // An arrow that has stuck may keep its motion and goes nowhere; one only just loosed has not moved yet.
        boolean stuck = projectile && entity.tickCount > 1 && moved.lengthSqr() < 1.0E-3D;
        return stuck || step.lengthSqr() < IN_FLIGHT_SQR ? null : step;
    }

    public static boolean mayCatch(ServerPlayer wielder, Projectile projectile) {
        Entity owner = projectile.getOwner();
        if (!projectile.isAlive() || owner == wielder || owner != null && KinesisService.spared(wielder, owner)) {
            return false;
        }
        if (projectile instanceof FireworkRocketEntity rocket && !rocket.isShotAtAngle()) {
            return false;
        }
        return !(projectile instanceof FishingHook) && !(projectile instanceof ThrownEnderpearl)
                && !(projectile instanceof ThrownExperienceBottle);
    }

    private static boolean take(ServerPlayer wielder, Projectile projectile, boolean landing) {
        Vec3 from = projectile.position();
        int hand = pay(wielder, Answer.CATCH, 0, from);
        if (hand == 0) {
            return false;
        }
        ReadyHands.grip(wielder, hand, projectile, GuardRule.ticks(Answer.CATCH, share(wielder)), landing);
        show(wielder, hand, Answer.CATCH, from);
        return true;
    }

    /** Magic the hands may put an end to: thrown at them, by somebody they do not spare. */
    public static boolean mayMeet(ServerPlayer wielder, CounterableSkillThreat threat) {
        Entity body = threat.counterEntity();
        Entity owner = threat.counterOwner();
        if (body instanceof CatastropheEntity || body instanceof UnwakingCounterThreatEntity || body instanceof AscendantVerdictEntity || body instanceof TrainingThreatEntity
                || owner == wielder || owner != null && KinesisService.spared(wielder, owner)) {
            return false;
        }
        // What somebody wears goes where they go: it was not thrown.
        return owner == null || !owner.getBoundingBox().inflate(0.6D).intersects(body.getBoundingBox());
    }

    private static void meet(ServerPlayer wielder, CounterableSkillThreat threat) {
        if (!mayMeet(wielder, threat)) {
            return;
        }
        Entity body = threat.counterEntity();
        // A counter is the wielder's own to make: the hands wait until it has not been made.
        if (MagicCounterService.hasActivePrompt(wielder, threat)) {
            return;
        }
        Vec3 from = body.getBoundingBox().getCenter();
        Answer answer = answer(wielder, threat.counterPower());
        int hands = pay(wielder, answer, threat.counterPower(), from);
        if (hands != 0) {
            PrimordialService.quell(body);
            show(wielder, hands, answer, from);
        }
    }

    // ---- what lands ----

    /** Called from the incoming-damage event: true when the hands have taken this blow. */
    public static boolean takes(ServerPlayer victim, DamageSource source, float amount) {
        if (amount <= 0.0F || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source instanceof UnwakingDamageSource) {
            return false;
        }
        Entity direct = source.getDirectEntity();
        if (ReadyHands.holds(victim, direct)) {
            return true;
        }
        Entity attacker = source.getEntity();
        if (!ReadyHands.guarding(victim) || victim.invulnerableTime > GRACE || attacker == victim
                || attacker != null && KinesisService.spared(victim, attacker)) {
            return false;
        }
        ResourceLocation id = Apex.skillOf(source);
        MagicSkillDefinition skill = id == null ? null : MagicContent.get(id);
        if (skill == null) {
            return direct instanceof Projectile projectile && mayCatch(victim, projectile) && take(victim, projectile, true);
        }
        int power = direct instanceof CounterableSkillThreat threat ? threat.counterPower()
                : skill.tier() < 0 ? skill.tier() : skill.tier() + Apex.boostOf(attacker);
        Vec3 from = direct != null ? direct.getBoundingBox().getCenter() : victim.getEyePosition().add(victim.getLookAngle());
        Answer answer = answer(victim, power);
        int hands = pay(victim, answer, power, from);
        if (hands == 0) {
            return false;
        }
        show(victim, hands, answer, from);
        if (attacker != null && ApexService.controllerOf(attacker) instanceof CatastropheEntity catastrophe
                && catastrophe.skillId().equals(id)) {
            catastrophe.acquit(victim, meeting(victim, from), MagicContent.TELEKINESIS_GUARD.color());
        }
        return true;
    }

    // ---- what lands on somebody else ----

    /**
     * With the Authority of Soul the hands of a vow are where the other half of it is: a blow on the bound one is
     * answered there as one on the wielder would be. Nothing is watched for at that end.
     */
    public static boolean takesForVow(LivingEntity bound, DamageSource source, float amount) {
        if (amount <= 0.0F || !(bound.level() instanceof ServerLevel level) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source instanceof UnwakingDamageSource || Apex.skillOf(source) == null && !(source.getDirectEntity() instanceof Projectile)) {
            return false;
        }
        ServerPlayer wielder = SoulAuthorityService.findOwnerBoundTo(level, bound);
        Entity attacker = source.getEntity();
        if (wielder == null || wielder == bound || attacker == wielder || attacker == bound || !ReadyHands.guarding(wielder)
                || KinesisService.authority(wielder.getData(MagicalAttachments.MAGIC_STATE)) != HandBond.SOUL
                || bound.invulnerableTime > GRACE || attacker != null && KinesisService.spared(wielder, attacker)) {
            return false;
        }
        Entity direct = source.getDirectEntity();
        ResourceLocation id = Apex.skillOf(source);
        MagicSkillDefinition skill = id == null ? null : MagicContent.get(id);
        boolean isShot = skill == null && direct instanceof Projectile projectile && mayCatch(wielder, projectile);
        if (skill == null && !isShot) {
            return false;
        }
        int power = isShot ? 0 : direct instanceof CounterableSkillThreat threat ? threat.counterPower()
                : skill.tier() < 0 ? skill.tier() : skill.tier() + Apex.boostOf(attacker);
        Vec3 centre = bound.getBoundingBox().getCenter();
        Vec3 from = direct != null ? direct.getBoundingBox().getCenter() : bound.getEyePosition().add(bound.getLookAngle());
        Answer answer = isShot ? Answer.CATCH : answer(wielder, power);
        int hands = pay(wielder, answer, power, wielder.getBoundingBox().getCenter().add(from.subtract(centre)));
        if (hands == 0) {
            return false;
        }
        if (isShot) {
            PrimordialService.quell(direct);
        }
        Vec3 at = ReadyPose.meeting(centre, from);
        Vec3 way = from.subtract(centre);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(bound, new VowHandPayload(at, way.lengthSqr() < 1.0E-4D ? bound.getLookAngle() : way.normalize(), hands));
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 10, 0.2D, 0.2D, 0.2D, 0.04D);
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_IMPACT.get(), SoundSource.PLAYERS, 1.0F, 1.1F);
        wielder.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.magical.kinesis.reap.vow"), true);
        return true;
    }

    // ---- the answer ----

    /** What a hand of this wielder makes of magic of that power. */
    public static Answer answer(ServerPlayer wielder, int power) {
        int rung = KinesisService.rung(wielder);
        return GuardRule.magic(power, rung, MagicCounterService.forbiddenReach(rung));
    }

    private static MagicSkillResolvedStats stats(ServerPlayer wielder) {
        return MagicContent.TELEKINESIS_GUARD.resolve(wielder.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.TELEKINESIS_GUARD.id()));
    }

    /** What the tuning of Guard makes of its clock. */
    private static double share(ServerPlayer wielder) {
        return stats(wielder).cooldownTicks() / (double) Math.max(1, MagicContent.TELEKINESIS_GUARD.baseCooldownTicks());
    }

    /** The hands that answer, paid for and out of service; 0 when there is no answer. */
    private static int pay(ServerPlayer wielder, Answer answer, int power, Vec3 from) {
        int hands = HandPair.answering(ReadyHands.ready(wielder), answer.hands(),
                ReadyPose.onRight(wielder.position(), wielder.getYRot(), from));
        if (hands == 0) {
            return 0;
        }
        PlayerMagicState state = wielder.getData(MagicalAttachments.MAGIC_STATE);
        if (!MagicSinService.spendManaForSkill(wielder, state, GuardRule.mana(stats(wielder).manaCost(), power, answer))) {
            wielder.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return 0;
        }
        ReadyHands.spend(wielder, hands, GuardRule.ticks(answer, share(wielder)), answer.breaks());
        // An arrow is not worth experience: a dispenser shoots all day.
        if (answer != Answer.CATCH) {
            ClassXpService.onSpellCast(wielder);
        }
        state.sync(wielder);
        return hands;
    }

    private static Vec3 meeting(ServerPlayer wielder, Vec3 from) {
        return ReadyPose.meeting(wielder.getBoundingBox().getCenter(), from);
    }

    private static void show(ServerPlayer wielder, int hands, Answer answer, Vec3 from) {
        ServerLevel level = wielder.serverLevel();
        Vec3 at = meeting(wielder, from);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(wielder, new HandAnswerPayload(wielder.getId(), hands, answer.ordinal(), at));
        switch (answer) {
            case CATCH -> {
                level.playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_GRAB.get(), SoundSource.PLAYERS, 0.8F, 1.6F);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 6, 0.1D, 0.1D, 0.1D, 0.02D);
            }
            case FLICK -> {
                level.playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_THROW.get(), SoundSource.PLAYERS, 0.8F, 1.7F);
                level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 10, 0.15D, 0.15D, 0.15D, 0.35D);
            }
            case BLOCK, BRACE -> {
                boolean both = answer == Answer.BRACE;
                level.playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_IMPACT.get(), SoundSource.PLAYERS, both ? 1.5F : 1.0F, both ? 0.7F : 1.0F);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8F, both ? 0.6F : 0.9F);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, both ? 90 : 50, 0.25D, 0.35D, 0.25D, 0.35D);
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, both ? 18 : 9, 0.2D, 0.3D, 0.2D, 0.08D);
                KinesisService.ripple(level, wielder.position(), both ? 1.8D : 1.2D);
            }
            case NONE -> { }
        }
    }
}

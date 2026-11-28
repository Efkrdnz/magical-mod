package com.efkrdnz.magical.magic.blast;

import com.efkrdnz.magical.entity.blast.MagicExplosionEntity;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.blast.BlastNature.Affliction;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.mind.ManifestGuard;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.registry.MagicalEntities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Magical explosions: {@link #explode} sets one off, and the entity it spawns calls back here to
 * charge, burst and dig. The four axes of a {@link BlastSpec} are read where they belong and
 * nowhere else - power and radius by the bodies, destruction by the crater, the visual size only
 * by the shake and the sound - so a blast can be any mix of them.
 *
 * <p>Ground goes the way a vanilla explosion's does, with the mod's rules on top: a block a
 * conjuring or a manifested lie holds is never touched, a blast a player owns asks the break event
 * first so protection can say no, a mob's blast asks {@code mobGriefing}, and the tower's own guard
 * refuses every write inside it whatever is asked here.
 */
public final class MagicExplosionService {
    public static final ResourceKey<DamageType> MAGIC_EXPLOSION = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("magical", "magic_explosion"));
    /** Blocks broken a tick, nearest first, so a big crater is eaten outward over a second rather than in one frame. */
    public static final int BREAKS_PER_TICK = 320;
    /** No douse looks further than this for fire to put out. */
    private static final int DOUSE_REACH = 10;
    /** How far past its radius an implosion's charge draws bodies in. */
    private static final double PULL_REACH = 1.6D;

    private MagicExplosionService() {}

    /** Sets off a blast at {@code centre}. {@code owner} is spared with their allies, and is who the damage is credited to. */
    public static MagicExplosionEntity explode(ServerLevel level, Vec3 centre, BlastSpec spec, @Nullable Entity owner) {
        MagicExplosionEntity blast = new MagicExplosionEntity(MagicalEntities.MAGIC_EXPLOSION.get(), level);
        blast.setPos(centre);
        blast.setup(spec, owner, level.random.nextInt());
        level.addFreshEntity(blast);
        return blast;
    }

    // ---- the charge ----

    static void chargeSound(ServerLevel level, MagicExplosionEntity blast) {
        float volume = 1.5F + blast.timeline().tempo();
        SoundEvent sound = blast.spec().attribute() == MagicAttribute.DARK ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.PORTAL_TRIGGER;
        level.playSound(null, blast.getX(), blast.getY(), blast.getZ(), sound, SoundSource.HOSTILE, volume, 1.6F);
    }

    /** Every tick of the charge: an implosion draws what is near in. {@code age} is negative. */
    public static void charging(ServerLevel level, MagicExplosionEntity blast, int age) {
        BlastSpec spec = blast.spec();
        BlastNature nature = BlastNature.of(spec.attribute());
        if (age == -blast.timeline().chargeTicks()) {
            chargeSound(level, blast);
        }
        if (!nature.implodes()) {
            return;
        }
        float charge = blast.timeline().charge(age);
        Vec3 centre = blast.position();
        Entity owner = blast.owner();
        for (LivingEntity body : SkillTargets.hostilesWithin(level, owner, centre, spec.radius() * PULL_REACH)) {
            Vec3 in = centre.subtract(body.getBoundingBox().getCenter());
            double distance = in.length();
            if (distance < 0.6D) {
                continue;
            }
            double pull = (0.05D + 0.16D * charge) * Math.min(1.0D, distance / 2.0D) * resistance(body);
            KinesisService.impel(body, body.getDeltaMovement().scale(0.6D).add(in.scale(pull / distance)));
        }
    }

    // ---- the bang ----

    public static void detonate(ServerLevel level, MagicExplosionEntity blast) {
        BlastSpec spec = blast.spec();
        BlastNature nature = BlastNature.of(spec.attribute());
        BlastTimeline timeline = blast.timeline();
        Vec3 centre = blast.position();
        Entity owner = blast.owner();
        sound(level, centre, spec, timeline);
        ApexQuake.shake(level, centre, 0.25D + 0.2D * timeline.tempo(), spec.visualSize() * 5.0D + 10.0D, Math.round(6 + 5 * timeline.tempo()));
        hitBodies(level, blast, centre, spec, nature, owner);
        if (nature.douses()) {
            douse(level, centre, spec.radius());
        }
        if (spec.destruction() > 0.0F && mayDig(level, owner)) {
            float destruction = spec.effectiveDestruction();
            List<BlastCrater.Cell> cells = BlastCrater.plan(centre.x, centre.y, centre.z, destruction, blast.seed(),
                    (x, y, z) -> resistance(level, new BlockPos(x, y, z)));
            blast.crater().addAll(cells);
        }
    }

    private static boolean mayDig(ServerLevel level, @Nullable Entity owner) {
        if (owner instanceof Mob) {
            return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        }
        return true;
    }

    private static float resistance(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos)) {
            return Float.POSITIVE_INFINITY;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir() && state.getFluidState().isEmpty()) {
            return -1.0F;
        }
        if (state.getDestroySpeed(level, pos) < 0.0F) {
            return Float.POSITIVE_INFINITY;
        }
        return Math.max(state.getBlock().getExplosionResistance(), state.getFluidState().getExplosionResistance());
    }

    private static void hitBodies(ServerLevel level, MagicExplosionEntity blast, Vec3 centre, BlastSpec spec, BlastNature nature, @Nullable Entity owner) {
        DamageSource source = source(level, blast, owner);
        float dealt = 0.0F;
        for (LivingEntity body : SkillTargets.hostilesWithin(level, owner, centre, spec.radius())) {
            Vec3 middle = body.getBoundingBox().getCenter();
            double distance = middle.distanceTo(centre);
            float seen = ServerExplosion.getSeenPercent(centre, body);
            float damage = BlastFalloff.damage(spec.power(), distance, spec.radius(), seen);
            if (body.getType().is(EntityTypeTags.UNDEAD)) {
                damage *= nature.undeadBonus();
            }
            float before = body.getHealth();
            if (damage > 0.0F) {
                MagicDamageService.hurt(body, source, damage);
                dealt += Math.max(0.0F, before - body.getHealth());
            }
            throwBody(body, centre, middle, distance, spec, nature, seen, blast.seed());
            afflict(body, nature, distance, spec.radius());
        }
        if (nature.drains() > 0.0F && dealt > 0.0F && owner instanceof LivingEntity living && living.isAlive()) {
            living.heal(dealt * nature.drains());
        }
    }

    private static DamageSource source(ServerLevel level, MagicExplosionEntity blast, @Nullable Entity owner) {
        Holder<DamageType> type = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(MAGIC_EXPLOSION);
        return new DamageSource(type, blast, owner, blast.position());
    }

    private static void throwBody(LivingEntity body, Vec3 centre, Vec3 middle, double distance, BlastSpec spec, BlastNature nature, float seen, int seed) {
        float speed = BlastFalloff.throwSpeed(nature.knockback(), distance, spec.radius(), seen,
                (float) (body.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE)));
        if (speed <= 0.01F) {
            return;
        }
        Vec3 out = distance < 0.3D ? new Vec3(0.0D, 1.0D, 0.0D) : middle.subtract(centre).scale(1.0D / distance);
        if (nature.scatters()) {
            // Chaos chooses its own way: a direction hashed from the body and the blast, never straight out.
            float a = BlastCrater.unit(seed, body.getId(), 7, 1) * Mth.TWO_PI;
            float tilt = BlastCrater.unit(seed, body.getId(), 3, 9) * 0.8F + 0.2F;
            out = new Vec3(Math.cos(a) * (1.0D - tilt), tilt, Math.sin(a) * (1.0D - tilt)).normalize();
        }
        Vec3 push = out.scale(speed).add(0.0D, 0.25D * speed + 0.1D, 0.0D);
        KinesisService.impel(body, body.getDeltaMovement().add(push));
    }

    private static void afflict(LivingEntity body, BlastNature nature, double distance, float radius) {
        if (!body.isAlive()) {
            return;
        }
        float near = BlastFalloff.reach(distance, radius);
        if (nature.ignites() > 0) {
            body.igniteForSeconds(nature.ignites() * (0.4F + 0.6F * near));
        }
        if (nature.douses()) {
            body.clearFire();
        }
        Holder<MobEffect> effect = switch (nature.affliction()) {
            case SLOW, STAGGER -> MobEffects.MOVEMENT_SLOWDOWN;
            case WEAKEN -> MobEffects.WEAKNESS;
            case WITHER -> MobEffects.WITHER;
            case GLOW -> MobEffects.GLOWING;
            case NAUSEA -> MobEffects.CONFUSION;
            case DARKNESS -> MobEffects.DARKNESS;
            case NONE -> null;
        };
        if (effect != null && nature.afflictTicks() > 0) {
            int amplifier = nature.affliction() == Affliction.STAGGER ? 3 : nature.affliction() == Affliction.WITHER || nature.affliction() == Affliction.SLOW ? 1 : 0;
            int ticks = Math.max(20, Math.round(nature.afflictTicks() * (0.5F + 0.5F * near)));
            body.addEffect(new MobEffectInstance(effect, ticks, amplifier));
        }
    }

    private static double resistance(LivingEntity body) {
        return 1.0D - Mth.clamp(body.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE), 0.0D, 1.0D);
    }

    private static void douse(ServerLevel level, Vec3 centre, float radius) {
        int r = Math.min(DOUSE_REACH, Mth.ceil(radius));
        BlockPos middle = BlockPos.containing(centre);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -r, -r), middle.offset(r, r, r))) {
            if (pos.distSqr(middle) <= r * r && level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof BaseFireBlock) {
                level.removeBlock(pos, false);
            }
        }
    }

    // ---- the crater ----

    /** One tick's slice of the crater, nearest first. */
    public static void breakSome(ServerLevel level, MagicExplosionEntity blast) {
        BlastSpec spec = blast.spec();
        BlastNature nature = BlastNature.of(spec.attribute());
        Entity owner = blast.owner();
        ServerPlayer player = owner instanceof ServerPlayer p ? p : null;
        float dropChance = 1.0F / Math.max(1.0F, spec.effectiveDestruction());
        int broken = 0;
        while (broken < BREAKS_PER_TICK && !blast.crater().isEmpty()) {
            BlastCrater.Cell cell = blast.crater().pollFirst();
            BlockPos pos = new BlockPos(cell.x(), cell.y(), cell.z());
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F
                    || ConjuredTerrainService.isHeld(level, pos) || ManifestGuard.isHeld(level, pos)) {
                continue;
            }
            if (player != null && NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled()) {
                continue;
            }
            BlockEntity entity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            if (level.random.nextFloat() < dropChance) {
                Block.dropResources(state, level, pos, entity, owner, ItemStack.EMPTY);
            }
            if (!level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL)) {
                continue;
            }
            broken++;
            if (nature.ignites() > 0 && level.random.nextInt(3) == 0) {
                light(level, pos);
            }
        }
    }

    private static void light(ServerLevel level, BlockPos pos) {
        BlockPos above = pos;
        if (level.getBlockState(above).isAir() && level.getBlockState(above.below()).isSolidRender()) {
            level.setBlock(above, BaseFireBlock.getState(level, above), Block.UPDATE_ALL);
        }
    }

    // ---- the sound ----

    private static void sound(ServerLevel level, Vec3 c, BlastSpec spec, BlastTimeline timeline) {
        float tempo = timeline.tempo();
        float volume = 3.0F + 2.0F * tempo;
        float pitch = Mth.clamp(1.15F - 0.22F * tempo, 0.45F, 1.3F) * (0.92F + 0.16F * level.random.nextFloat());
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, volume, pitch);
        SoundEvent layer = switch (spec.attribute()) {
            case ARCANE -> SoundEvents.ILLUSIONER_CAST_SPELL;
            case FIRE -> SoundEvents.BLAZE_SHOOT;
            case WATER -> SoundEvents.GENERIC_SPLASH;
            case SPATIAL -> SoundEvents.ENDERMAN_TELEPORT;
            case SOUL -> SoundEvents.SOUL_ESCAPE.value();
            case DIVINE -> SoundEvents.BEACON_ACTIVATE;
            case DARK -> SoundEvents.WITHER_SHOOT;
            case BLOOD -> SoundEvents.WARDEN_HEARTBEAT;
            case CHAOS -> SoundEvents.GLASS_BREAK;
            case PRIMORDIAL -> SoundEvents.RAVAGER_ROAR;
            case ELDRITCH -> SoundEvents.ELDER_GUARDIAN_CURSE;
            case SWORD -> SoundEvents.ANVIL_LAND;
        };
        level.playSound(null, c.x, c.y, c.z, layer, SoundSource.HOSTILE, volume * 0.6F, pitch * 0.8F);
        if (tempo > 1.6F) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, volume * 0.5F, 0.6F);
        }
    }
}

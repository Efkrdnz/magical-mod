package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.steel.DrawnTrait;
import com.efkrdnz.magical.magic.service.SkillTargets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What a creature was, so far as the sword out of it cares, and what that sword does besides cut. */
final class DrawnTraits {
    private static final TagKey<EntityType<?>> END = tag("drawn_end");
    private static final TagKey<EntityType<?>> POISON = tag("drawn_poison");
    private static final TagKey<EntityType<?>> HEAVY = tag("drawn_heavy");
    private static final int BURNS = 5;
    private static final int LASTS = 80;
    private static final int FROZEN = 120;
    private static final double BURST = 0.6D;
    private static final double BOUNCES = 0.75D;

    /** How many cuts each wielder's has made since it last burst. */
    private static final Map<UUID, Integer> CUTS = new HashMap<>();

    private DrawnTraits() {}

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, name));
    }

    static DrawnTrait of(LivingEntity body) {
        EntityType<?> type = body.getType();
        if (type.fireImmune()) {
            return DrawnTrait.FIRE;
        }
        if (type.is(EntityTypeTags.UNDEAD)) {
            return DrawnTrait.UNDEAD;
        }
        if (type.is(END)) {
            return DrawnTrait.END;
        }
        if (type.is(POISON)) {
            return DrawnTrait.POISON;
        }
        if (type.is(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES)) {
            return DrawnTrait.COLD;
        }
        if (body instanceof Creeper) {
            return DrawnTrait.CREEPER;
        }
        if (type.is(HEAVY) || body.getMaxHealth() > DrawnTrait.HEAVY_HEALTH) {
            return DrawnTrait.HEAVY;
        }
        return body instanceof Slime ? DrawnTrait.SLIME : DrawnTrait.PLAIN;
    }

    static DrawnTrait of(ItemStack arm) {
        DrawnSword sword = DrawnSword.of(arm);
        return sword == null ? DrawnTrait.PLAIN : sword.trait();
    }

    static void forget(UUID id) {
        CUTS.remove(id);
    }

    /** After it has struck; {@code worth} is what the blow was billed at. */
    static void struck(ServerPlayer player, LivingEntity body, ItemStack arm, double worth) {
        switch (of(arm)) {
            case FIRE -> body.igniteForSeconds(BURNS);
            case UNDEAD -> body.addEffect(new MobEffectInstance(MobEffects.WITHER, LASTS, 1), player);
            case POISON -> body.addEffect(new MobEffectInstance(MobEffects.POISON, LASTS, 1), player);
            case COLD -> {
                if (body.canFreeze()) {
                    body.setTicksFrozen(Math.min(body.getTicksRequiredToFreeze() + FROZEN, body.getTicksFrozen() + FROZEN));
                }
                body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LASTS, 1), player);
                player.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, body.getX(), body.getY(0.5D), body.getZ(), 10, 0.3D, 0.4D, 0.3D, 0.05D);
            }
            case CREEPER -> {
                if (CUTS.merge(player.getUUID(), 1, Integer::sum) % DrawnTrait.BURSTS == 0) {
                    bursts(player, body, worth);
                }
            }
            case SLIME -> {
                SwordCuts.impel(body, new Vec3(body.getDeltaMovement().x * 1.5D, BOUNCES, body.getDeltaMovement().z * 1.5D));
                player.level().playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.SLIME_BLOCK_FALL, SoundSource.PLAYERS, 1.0F, 1.2F);
                player.serverLevel().sendParticles(ParticleTypes.ITEM_SLIME, body.getX(), body.getY(), body.getZ(), 10, 0.3D, 0.1D, 0.3D, 0.05D);
            }
            default -> {
            }
        }
    }

    /** How much further what it hits is thrown. */
    static double throwsBy(ItemStack arm) {
        return of(arm) == DrawnTrait.HEAVY ? 2.0D : 1.0D;
    }

    /** What its cut lands on besides what it meets; null for nothing. */
    static LivingEntity faraway(ServerPlayer player, ItemStack arm) {
        return of(arm) != DrawnTrait.END ? null : KinesisService.entityAt(player, DrawnTrait.FAR, entity -> entity instanceof LivingEntity
                && entity != player && SkillTargets.isHostile(player, entity) && !KinesisService.spared(player, entity)) instanceof LivingEntity body ? body : null;
    }

    /** As one does, and no block the worse for it. */
    private static void bursts(ServerPlayer player, LivingEntity body, double worth) {
        Vec3 at = body.getBoundingBox().getCenter();
        player.serverLevel().sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.4D, 0.4D, 0.4D, 0.0D);
        player.level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.3F);
        List<LivingEntity> near = KinesisService.enemies(player, body.getBoundingBox().inflate(DrawnTrait.BURST_REACH), each -> true);
        near.sort(Comparator.comparingDouble(each -> each.distanceToSqr(at)));
        for (LivingEntity each : near) {
            SwordCuts.burst(player, each, worth * BURST);
            Vec3 away = each.getBoundingBox().getCenter().subtract(at);
            SwordCuts.impel(each, (away.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : away.normalize()).scale(0.5D).add(0.0D, 0.3D, 0.0D));
        }
    }
}

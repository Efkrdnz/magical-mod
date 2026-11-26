package com.efkrdnz.magical.magic.physics;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import com.efkrdnz.magical.entity.apex.CatastropheEntity;
import com.efkrdnz.magical.entity.domain.DomainEntity;
import com.efkrdnz.magical.entity.fx.SpellEffectEntity;
import com.efkrdnz.magical.magic.SpaceRuleCategory;
import com.efkrdnz.magical.magic.SpaceRuleOperation;
import com.efkrdnz.magical.magic.SpaceTargetGroup;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The Space laws acting on magic as it lives in the world: a spell body put out, frozen, slowed,
 * held or hurried by the laws where it stands; a burning body and the fire on the ground smothered
 * where the air is gone. Damage is scaled in {@code MagicDamageService.hurt} and casts refused in
 * {@code MagicCastingService}; this is everything that happens between the two.
 *
 * <p>A frozen spell's tick is cancelled and its {@code tickCount} handed back, because the level has
 * already counted the tick before it asks, and an effect that ages by that count would otherwise
 * expire the moment it thawed. Both sides cancel, so the client does not draw it moving on.
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class SpaceMagicEvents {
    /** How often fire on the ground inside an airless subspace is put out. */
    private static final int SMOTHER_EVERY = 20;
    private static final Map<Entity, Integer> HELD = new WeakHashMap<>();

    private SpaceMagicEvents() {}

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof SpaceSubspaceEntity domain) {
            SpaceDomains.add(domain);
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof SpaceSubspaceEntity domain) {
            SpaceDomains.remove(domain);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        Entity body = event.getEntity();
        Level level = body.level();
        if (!SpaceDomains.any(level)) {
            return;
        }
        if (body instanceof LivingEntity) {
            if (level instanceof ServerLevel server && body.tickCount % 5 == 0 && body.isOnFire() && SpaceMagic.smothered(body)) {
                body.clearFire();
                server.sendParticles(ParticleTypes.SMOKE, body.getX(), body.getY() + body.getBbHeight() * 0.6D, body.getZ(),
                        8, 0.25D, 0.3D, 0.25D, 0.01D);
                server.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.5F, 1.6F);
            }
            return;
        }
        // Landscapes are judged where they land on each body, never stopped whole.
        if (body instanceof DomainEntity || body instanceof CatastropheEntity) {
            return;
        }
        MagicPhysics.Verdict verdict = SpaceMagic.onSpell(body);
        boolean server = level instanceof ServerLevel;
        if (verdict.untouched()) {
            if (server) {
                HELD.remove(body);
            }
            return;
        }
        if (verdict.fizzle()) {
            if (level instanceof ServerLevel serverLevel) {
                SpaceMagic.fizzle(serverLevel, body);
            }
            event.setCanceled(true);
            return;
        }
        boolean held = verdict.held() && moving(body);
        if (verdict.frozen() || held || verdict.slowed() && (level.getGameTime() & 1L) == 0L) {
            event.setCanceled(true);
            body.tickCount--;
            if (held && level instanceof ServerLevel serverLevel && HELD.merge(body, 1, Integer::sum) > SpaceMagic.HOLD_LIMIT) {
                HELD.remove(body);
                SpaceMagic.fizzle(serverLevel, body);
            }
            return;
        }
        if (verdict.hurried() && server && body instanceof SpellEffectEntity) {
            body.tickCount++;
        }
    }

    /** An arrow already in the ground is not stopped by a law that stops motion; a spell always is. */
    private static boolean moving(Entity body) {
        return !(body instanceof Projectile) || body.getDeltaMovement().lengthSqr() > 1.0E-4D;
    }

    /** Ordinary fire on a body in air that will not feed it does nothing; lava still burns by touch. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!source.is(DamageTypes.IN_FIRE) && !source.is(DamageTypes.ON_FIRE) && !source.is(DamageTypes.CAMPFIRE)) {
            return;
        }
        if (SpaceMagic.smothered(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /**
     * Puts out fire and lit campfires inside a subspace whose air no longer feeds a flame - only where
     * the law is written for the space itself (Everything, or Everything-except-user), since a law
     * aimed at bodies or projectiles has nothing to say about a block.
     */
    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % SMOTHER_EVERY != 0L || !SpaceDomains.any(level)) {
            return;
        }
        for (SpaceSubspaceEntity domain : SpaceDomains.in(level)) {
            if (smothersBlocks(domain)) {
                smother(level, domain);
            }
        }
    }

    private static boolean smothersBlocks(SpaceSubspaceEntity domain) {
        for (SpaceRuleCategory category : SpaceRuleCategory.values()) {
            SpaceRuleOperation law = domain.law(category);
            SpaceTargetGroup group = domain.lawTarget(category);
            if (law != null && MagicPhysics.smothers(law)
                    && (group == SpaceTargetGroup.EVERYTHING || group == SpaceTargetGroup.EVERYTHING_EXCEPT_USER)) {
                return true;
            }
        }
        return false;
    }

    private static void smother(ServerLevel level, SpaceSubspaceEntity domain) {
        int r = (int) Math.ceil(domain.radius());
        BlockPos centre = domain.blockPosition();
        double r2 = (double) domain.radius() * domain.radius();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r))) {
            if (pos.distToCenterSqr(domain.getX(), domain.getY(), domain.getZ()) > r2 || !level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.FIRE)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            } else if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
                level.setBlock(pos, state.setValue(CampfireBlock.LIT, false), 3);
            } else {
                continue;
            }
            level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5D, pos.getY() + 0.4D, pos.getZ() + 0.5D, 4, 0.2D, 0.1D, 0.2D, 0.01D);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.5F);
        }
    }
}

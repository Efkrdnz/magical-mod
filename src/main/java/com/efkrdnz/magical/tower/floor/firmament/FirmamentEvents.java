package com.efkrdnz.magical.tower.floor.firmament;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.registry.MagicalFirmament;
import com.efkrdnz.magical.tower.floor.FloorDimensions;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The Torn Firmament's two rules of motion, on the server.
 * <ul>
 *   <li><b>The sea throws you back.</b> A player who falls to the sea of light is hurt a little and
 *   cast up over the last firm ground they stood on (or the nearest, {@link RiftReturn}), to float
 *   down on Slow Falling. A tamed pet is sent to its owner; anything else the sea takes.</li>
 *   <li><b>The upfall's top lets you glide.</b> Riding an upfall out of its top grants Slow
 *   Falling, so a rider can drift down onto another island. The lift itself is the block's.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MagicalMod.MODID)
public final class FirmamentEvents {
    /** Below this height the sea has you. */
    public static final int SEA_CATCH = 12;
    public static final float SEA_DAMAGE = 4.0F;
    public static final int GLIDE_TICKS = 300;
    /** A thrown-back player reappears this high over the ground. */
    public static final int THROW_HEIGHT = 24;
    /** The last firm ground is trusted only this far from where the player fell. */
    private static final double TRUST = 800.0;
    private static final Map<UUID, BlockPos> LAST_GROUND = new ConcurrentHashMap<>();

    private FirmamentEvents() {}

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(FloorDimensions.TORN_FIRMAMENT)) {
            return;
        }
        boolean second = level.getGameTime() % 20 == 0;
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.isSpectator()) {
                continue;
            }
            if (player.getY() < SEA_CATCH) {
                throwBack(level, player);
                continue;
            }
            glide(level, player);
            if (second && player.onGround()) {
                LAST_GROUND.put(player.getUUID(), player.blockPosition());
            }
        }
        if (second) {
            List<Entity> fallen = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof Player) && entity.getY() < SEA_CATCH) {
                    fallen.add(entity);
                }
            }
            fallen.forEach(entity -> take(level, entity));
        }
    }

    private static void glide(ServerLevel level, ServerPlayer player) {
        BlockPos feet = player.blockPosition();
        if (!level.getBlockState(feet).is(MagicalFirmament.UPFALL.get()) || level.getBlockState(feet.above(2)).is(MagicalFirmament.UPFALL.get())) {
            return;
        }
        MobEffectInstance current = player.getEffect(MobEffects.SLOW_FALLING);
        if (current == null || current.getDuration() < GLIDE_TICKS - 40) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, GLIDE_TICKS, 0, false, true));
        }
    }

    private static void throwBack(ServerLevel level, ServerPlayer player) {
        int[] at = landing(player);
        if (!player.isCreative()) {
            player.hurtServer(level, level.damageSources().magic(), SEA_DAMAGE);
            if (!player.isAlive()) {
                return;
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.6, 1.2, 0.6, 0.2);
        player.teleportTo(level, at[0] + 0.5, at[1] + THROW_HEIGHT, at[2] + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, true));
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.4, 0.8, 0.4, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.5F);
    }

    /** Where a fallen player is thrown to: their last firm ground if it is near, else the nearest. */
    static int[] landing(ServerPlayer player) {
        BlockPos last = LAST_GROUND.get(player.getUUID());
        if (last != null && Math.hypot(last.getX() - player.getX(), last.getZ() - player.getZ()) < TRUST) {
            return new int[] {last.getX(), last.getY(), last.getZ()};
        }
        return RiftReturn.landing(FirmamentTerrain.WORLD, (int) Math.floor(player.getX()), (int) Math.floor(player.getZ()));
    }

    private static void take(ServerLevel level, Entity entity) {
        if (entity instanceof TamableAnimal pet && pet.getOwner() instanceof ServerPlayer owner && owner.level() == level) {
            pet.teleportTo(owner.getX(), owner.getY(), owner.getZ());
            pet.resetFallDistance();
            return;
        }
        level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY(), entity.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
        entity.discard();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_GROUND.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        LAST_GROUND.remove(event.getEntity().getUUID());
    }
}

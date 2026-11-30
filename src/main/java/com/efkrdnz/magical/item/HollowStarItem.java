package com.efkrdnz.magical.item;

import com.efkrdnz.magical.boss.lacuna.LacunaEntity;
import com.efkrdnz.magical.boss.lacuna.LacunaGlobeEntity;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Hollow Star calls the Lacuna: broken under the open sky, it lets the mage step down out of the
 * dark some way ahead, and it will lock onto the one who called it. Refused where a Lacuna is already
 * near, and under a roof, because it comes down from the sky.
 */
public final class HollowStarItem extends Item {
    /** How far ahead and how high it steps down. */
    public static final double AHEAD = 14.0D;
    public static final double ABOVE = 6.0D;
    /** No second Lacuna is called within this of one. */
    public static final double CROWDED = 96.0D;

    public HollowStarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer caller)) {
            return InteractionResult.SUCCESS;
        }
        if (!server.canSeeSky(caller.blockPosition().above())) {
            caller.displayClientMessage(Component.translatable("message.magical.lacuna.no_sky"), true);
            return InteractionResult.FAIL;
        }
        AABB near = caller.getBoundingBox().inflate(CROWDED);
        if (!Bodies.of(server, LacunaEntity.class, near, LacunaEntity::isAlive).isEmpty()
                || LacunaGlobeEntity.live().stream().anyMatch(g -> g.level() == server && g.distanceTo(caller) < CROWDED)) {
            caller.displayClientMessage(Component.translatable("message.magical.lacuna.already"), true);
            return InteractionResult.FAIL;
        }
        LacunaEntity lacuna = MagicalEntities.LACUNA.get().create(server, EntitySpawnReason.TRIGGERED);
        if (lacuna == null) {
            return InteractionResult.FAIL;
        }
        Vec3 look = caller.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        look = look.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
        Vec3 at = caller.position().add(look.scale(AHEAD)).add(0.0D, ABOVE, 0.0D);
        lacuna.moveTo(at.x, at.y, at.z, caller.getYRot() + 180.0F, 0.0F);
        lacuna.setSummoner(caller.getUUID());
        server.addFreshEntity(lacuna);
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.0D, at.z, 80, 0.6D, 1.4D, 0.6D, 0.15D);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 3.0F, 0.5F);
        caller.displayClientMessage(Component.translatable("message.magical.lacuna.called"), true);
        stack.consume(1, caller);
        caller.getCooldowns().addCooldown(stack, 100);
        return InteractionResult.CONSUME;
    }
}

package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.MagicalKeyMappings;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.skill.kinesis.BrawlService;
import java.lang.reflect.Method;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * When a button is a blow: the hands are out in Brawl or Rend, the player's own are empty, no cast key is down,
 * and a right click is not on something that answers one - a brawler still uses doors. A click of a hand
 * that is broken is the game's own again; one of a hand in the middle of a blow is not.
 */
final class BrawlInput {
    /** Whether a kind of block does anything on an empty-handed right click: it says so itself, a modded one too. */
    private static final ClassValue<Boolean> ANSWERS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> at = type; at != null && at != BlockBehaviour.class; at = at.getSuperclass()) {
                if (declaresUse(at)) {
                    return true;
                }
            }
            return false;
        }
    };

    private BrawlInput() {}

    static boolean strikes(boolean left) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientReadyHands.Shown own = ClientReadyHands.own();
        if (own == null || !own.payload.out() || own.stance() == null || !own.stance().strikes() || minecraft.screen != null
                || !BrawlService.emptyFor(minecraft.player, !left) || minecraft.player.isSpectator()) {
            return false;
        }
        int side = left ? HandPair.LEFT : HandPair.RIGHT;
        if ((own.payload.pair().free(0, minecraft.level.getGameTime()) & side) == 0) {
            return false;
        }
        for (KeyMapping cast : MagicalKeyMappings.CAST_SLOTS) {
            if (cast.isDown()) {
                return false;
            }
        }
        return left || !usable(minecraft);
    }

    /** Whether a block of this class does anything on an empty-handed right click. */
    static boolean answersUse(Class<?> type) {
        return ANSWERS.get(type);
    }

    private static boolean declaresUse(Class<?> type) {
        try {
            for (Method method : type.getDeclaredMethods()) {
                if (method.getName().equals("useWithoutItem")) {
                    return true;
                }
            }
            return false;
        } catch (LinkageError unreadable) {
            // A block written against a mod that is not here: let the click through rather than guess.
            return true;
        }
    }

    private static boolean usable(Minecraft minecraft) {
        HitResult hit = minecraft.hitResult;
        if (hit instanceof EntityHitResult entity) {
            return answers(entity.getEntity());
        }
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = block.getBlockPos();
        BlockState state = minecraft.level.getBlockState(pos);
        return answersUse(state.getBlock().getClass()) || state.getMenuProvider(minecraft.level, pos) != null;
    }

    private static boolean answers(Entity entity) {
        return entity instanceof AbstractVillager || entity instanceof VehicleEntity || entity instanceof HangingEntity
                || entity instanceof ArmorStand || entity instanceof OwnableEntity pet && pet.getOwnerUUID() != null
                // Somebody else's shared slit is reached into by hand; one's own is the hands' to open or shut.
                || entity instanceof com.efkrdnz.magical.entity.rend.TearEntity tear && tear.shared()
                && tear.ownerId() != net.minecraft.client.Minecraft.getInstance().player.getId();
    }
}

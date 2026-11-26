package com.efkrdnz.magical.magic.apex;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where a ground catastrophe is laid and which way it faces: the block under the crosshair within a
 * range, never open sky. It may be at the caster's feet: every catastrophe spares its caster. Asked
 * before any billing, so a refusal costs nothing, and the caster is told why.
 */
public final class ApexAim {
    private ApexAim() {}

    /** The ground point under the crosshair (on top of the struck block), or null after telling the player why not. */
    public static Vec3 groundPoint(ServerPlayer player, double range) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().normalize().scale(range));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            player.displayClientMessage(Component.translatable("message.magical.apex.no_ground"), true);
            return null;
        }
        Vec3 at = hit.getLocation();
        return new Vec3(at.x, hit.getBlockPos().getY() + 1.0D, at.z);
    }

    /** The bearing the caster faces on the ground plane, from +x toward +z; a straight-down look falls back to the yaw. */
    public static double facing(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        if (look.x * look.x + look.z * look.z < 1.0E-6D) {
            double yaw = Math.toRadians(player.getYRot());
            return Math.atan2(Math.cos(yaw), -Math.sin(yaw));
        }
        return Math.atan2(look.z, look.x);
    }
}

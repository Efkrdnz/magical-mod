package com.efkrdnz.magical.magic.skill.kinesis.rend;

import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** The only way a creature leaves a pocket room: let go of by the hand of whoever the room is, and into its exit door within three seconds. */
public final class PocketExits {
    private static final int TICKS = 60;
    /** The way out of a room, which every exit door stands across. */
    private static final double DOOR_YAW = 180.0D;
    private static final Map<UUID, Long> LET_GO = new HashMap<>();

    private PocketExits() {}

    /** A hand has opened. */
    public static void letGo(ServerPlayer wielder, Mob mob) {
        if (mob.level() == wielder.level() && SpacePocketService.inOwnRoom(wielder)) {
            long now = wielder.level().getGameTime();
            LET_GO.values().removeIf(until -> until < now);
            LET_GO.put(mob.getUUID(), now + TICKS);
        }
    }

    public static boolean mayLeave(Mob mob) {
        Long until = LET_GO.get(mob.getUUID());
        return until != null && until >= mob.level().getGameTime();
    }

    /** How fast it goes, which for something a hand has thrown is not what it says itself. */
    public static Vec3 going(Mob mob) {
        Vec3 moved = new Vec3(mob.getX() - mob.xOld, mob.getY() - mob.yOld, mob.getZ() - mob.zOld);
        return moved.lengthSqr() > mob.getDeltaMovement().lengthSqr() ? moved : mob.getDeltaMovement();
    }

    /** Out of the door, as fast as it went in. */
    public static void leave(Mob mob, ServerLevel there, Vec3 at, float yaw) {
        LET_GO.remove(mob.getUUID());
        Vec3 velocity = going(mob).yRot((float) Math.toRadians(DOOR_YAW - yaw));
        HeldEntityService.release(mob);
        Entity out = mob.teleport(new TeleportTransition(there, at, velocity, yaw, mob.getXRot(), TeleportTransition.PLACE_PORTAL_TICKET));
        if (out == null) {
            return;
        }
        out.fallDistance = 0.0F;
        out.setDeltaMovement(velocity);
        out.hasImpulse = true;
        there.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_PASS.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    public static void clear() {
        LET_GO.clear();
    }
}

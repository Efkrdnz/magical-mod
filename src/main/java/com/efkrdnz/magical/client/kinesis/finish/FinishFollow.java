package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.finish.FinishPlace;
import com.efkrdnz.magical.magic.sword.FrameEase;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The place before a wielder that a body is held at, as it is drawn: their eyes exactly, so walking never
 * leaves it behind, and their look a moment late, because a body has weight. A wielder this client can no
 * longer see leaves it where it was.
 */
final class FinishFollow {
    private static final double LOOK_HALF_LIFE = 0.5D;
    private static final double REACH_HALF_LIFE = 1.5D;

    private final ClientLevel level;
    private final int wielder;
    private final FinishPlace.Spot spot;
    private final double width;
    private final double height;
    private Vec3 eye;
    private double floor;
    private float yaw;
    private float lastYaw;
    private float pitch;
    private float lastPitch;
    private double reach = 1.0D;
    private double lastReach = 1.0D;
    /** Where it was, for one that stays there. */
    private final Vec3 there;

    FinishFollow(ClientLevel level, int wielder, FinishPlace.Spot spot, Entity victim) {
        this.level = level;
        this.wielder = wielder;
        this.spot = spot;
        this.width = victim.getBbWidth();
        this.height = victim.getBbHeight();
        this.eye = victim.getEyePosition();
        this.floor = victim.getY();
        this.there = spot.isThere() ? victim.getPosition(1.0F).add(0.0D, spot.rise(), 0.0D) : null;
        Entity who = level.getEntity(wielder);
        if (who != null) {
            yaw = who.getYRot();
            pitch = who.getXRot();
            reach = room(who);
        }
        settle();
    }

    private void settle() {
        lastYaw = yaw;
        lastPitch = pitch;
        lastReach = reach;
    }

    private double room(Entity who) {
        if (there != null) {
            return 1.0D;
        }
        return FinishPlace.reach(level, who, who.getEyePosition(), FinishPlace.offset(spot, yaw, pitch), width);
    }

    void tick() {
        settle();
        Entity who = level.getEntity(wielder);
        if (who == null) {
            return;
        }
        yaw = FrameEase.approachAngle(yaw, who.getYRot(), LOOK_HALF_LIFE, 1.0D);
        pitch = (float) FrameEase.approach(pitch, who.getXRot(), LOOK_HALF_LIFE, 1.0D);
        reach = FrameEase.approach(reach, room(who), REACH_HALF_LIFE, 1.0D);
    }

    Vec3 feet(float partial) {
        if (there != null) {
            return there;
        }
        Entity who = level.getEntity(wielder);
        if (who != null) {
            eye = who.getEyePosition(partial);
            floor = who.getPosition(partial).y;
        }
        float pitchNow = lastPitch + (pitch - lastPitch) * partial;
        Vec3 offset = FinishPlace.offset(spot, lookYaw(partial), pitchNow);
        return FinishPlace.feet(eye, offset, lastReach + (reach - lastReach) * partial, height, floor);
    }

    /** Where another place before the same wielder is, as this one is drawn: a point of the blade of a thrust. */
    Vec3 at(FinishPlace.Spot other, float partial) {
        Entity who = level.getEntity(wielder);
        Vec3 from = who != null ? who.getEyePosition(partial) : eye;
        float pitchNow = lastPitch + (pitch - lastPitch) * partial;
        return from.add(FinishPlace.offset(other, lookYaw(partial), pitchNow));
    }

    /** Degrees, as {@link FinishPlace#stageYaw}. */
    float stageYaw(float partial) {
        return there != null ? spot.angle() : FinishPlace.stageYaw(spot, lookYaw(partial));
    }

    float lookYaw(float partial) {
        return FrameEase.lerpAngle(lastYaw, yaw, partial);
    }
}

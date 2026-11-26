package com.efkrdnz.magical.magic.skill.kinesis.puppet;

import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.puppet.Strand;
import com.efkrdnz.magical.magic.kinesis.puppet.StrandEnd;
import com.efkrdnz.magical.network.StrandsPayload;
import com.efkrdnz.magical.network.StrandsPayload.State;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/** One string, on the server. */
final class Line {
    private static final double FINGERS_APART = 0.07D;

    final int id;
    final int side;
    final int finger;
    /** When it was thrown. */
    final long since;
    /** Where it left from, and where it ends if it meets nothing. */
    final Vec3 from;
    final Vec3 to;
    State state = State.FLYING;
    StrandEnd end;
    Entity body;
    /** What it is in, if it is in a block. */
    BlockPos block;
    double length;
    double health = Strand.HEALTH;
    boolean draws;
    int age;
    /** Where it ran a tick ago; null where it did not. */
    Vec3 lastNear;
    Vec3 lastFar;

    Line(int id, int side, int finger, long since, Vec3 from, Vec3 to) {
        this.id = id;
        this.side = side;
        this.finger = finger;
        this.since = since;
        this.from = from;
        this.to = to;
        this.end = StrandEnd.air(to);
        this.length = from.distanceTo(to);
    }

    boolean isHooked() {
        return state == State.HOOKED;
    }

    boolean isItem() {
        return body instanceof ItemEntity;
    }

    boolean isIn(Entity entity) {
        return entity != null && (body == entity || body != null && body.getRootVehicle() == entity.getRootVehicle());
    }

    /** Where the far end of it is. */
    Vec3 far() {
        return end.at(body, 1.0F);
    }

    /** About where the finger is, as the hand stands: what it is drawn on is the client's to say. */
    Vec3 near(ServerPlayer wielder) {
        boolean isRight = side == HandPair.RIGHT;
        Vec3 look = wielder.getLookAngle();
        Vec3 right = ReadyPose.right(wielder.getYRot());
        return ReadyPose.palm(wielder.position(), wielder.getBbHeight(), wielder.getYRot(), isRight).add(look.scale(0.35D))
                .add(right.scale((finger - 2) * FINGERS_APART * (isRight ? 1.0D : -1.0D)));
    }

    /** What its length is measured from, on both sides alike: a hand moves about. */
    static Vec3 held(Entity wielder, float partial) {
        return Strand.held(wielder.getPosition(partial), wielder.getBbHeight());
    }

    boolean isTaut(ServerPlayer wielder) {
        return isHooked() && Strand.isTaut(held(wielder, 1.0F).distanceTo(far()), length);
    }

    /** Still in something that is there. */
    boolean isWhole(ServerPlayer wielder) {
        if (held(wielder, 1.0F).distanceTo(far()) > Strand.APART) {
            return false;
        }
        if (block != null) {
            return !wielder.level().getBlockState(block).getCollisionShape(wielder.level(), block).isEmpty();
        }
        return body == null || body.isAlive() && !body.isRemoved() && body.level() == wielder.level() && !FinishService.has(body)
                && !(body instanceof LivingEntity living && living.isDeadOrDying());
    }

    StrandsPayload.Row row() {
        return new StrandsPayload.Row(id, finger + (side == HandPair.RIGHT ? Strand.FINGERS : 0), state, end, (float) length, draws);
    }
}

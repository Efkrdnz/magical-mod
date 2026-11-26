package com.efkrdnz.magical.magic.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where a body is held while it is finished: beside its wielder's sight line, on the side of the hand that
 * struck it, or one of several in a fan before them, and with them wherever they look or go. Server and
 * client ask the same thing, so what drops drops where it was seen to die. {@code FinishPlaceTest} pins it.
 */
public final class FinishPlace {
    /** Under the eyes. */
    private static final double DROP = 0.35D;
    private static final double MOST_FAR = 10.0D;
    private static final double MOST_ASIDE = 2.6D;
    private static final float MOST_UP = -55.0F;
    private static final float MOST_DOWN = 35.0F;
    private static final double OFF_THE_GROUND = 0.1D;
    /** Against a wall it is brought no nearer than this share of the way. */
    private static final double LEAST_REACH = 0.45D;
    /** Radians, from the first of a fan to the last. */
    private static final double FAN = 1.6D;
    /** Clear air between two of a fan. */
    private static final double APART = 0.7D;
    /** Of its height, how wide a body is with its arms out. */
    private static final double ARMS = 0.55D;

    /**
     * A place before a wielder.
     *
     * @param angle    degrees to the right of their look
     * @param distance blocks from their eyes
     */
    public record Spot(float angle, float distance) {
        /** Where it was struck, held {@code rise} off it; {@code yaw} is the way from the wielder, in the world. */
        public static Spot there(float yaw, double rise) {
            return new Spot(yaw, (float) (-1.0D - rise));
        }

        public boolean isThere() {
            return distance < 0.0F;
        }

        /** How far off the ground one is that is held where it was. */
        public double rise() {
            return isThere() ? -1.0D - distance : 0.0D;
        }

        /** Of one body; {@code side} is 1 for their right and -1 for their left. */
        public static Spot beside(double width, double height, int side) {
            double far = far(width, height);
            double aside = Math.min(MOST_ASIDE, 0.9D + 0.4D * width);
            return new Spot(side * (float) Math.toDegrees(Math.atan2(aside, far)), (float) Math.hypot(aside, far));
        }

        /** Of several, from the left: {@code widths} and {@code heights} are theirs. */
        public static List<Spot> fanned(double[] widths, double[] heights) {
            double[] along = new double[widths.length];
            double least = 0.0D;
            for (int i = 0; i < widths.length; i++) {
                least = Math.max(least, far(widths[i], heights[i]) + (widths.length > 2 ? 0.8D : 0.2D));
                along[i] = i == 0 ? 0.0D : along[i - 1] + (span(widths[i - 1], heights[i - 1]) + span(widths[i], heights[i])) * 0.5D + APART;
            }
            double all = along[along.length - 1];
            double distance = Math.min(MOST_FAR, Math.max(least, all / FAN));
            double squeeze = Math.min(1.0D / distance, FAN / Math.max(1.0E-6D, all));
            List<Spot> spots = new ArrayList<>();
            for (double at : along) {
                spots.add(new Spot((float) Math.toDegrees((at - all * 0.5D) * squeeze), (float) distance));
            }
            return spots;
        }

        private static double span(double width, double height) {
            return Math.max(width, height * ARMS);
        }
    }

    private FinishPlace() {}

    private static double far(double width, double height) {
        return Math.min(MOST_FAR, 1.5D + 0.3D * Math.max(width, height) + 0.5D * width);
    }

    /** From the wielder's eyes to the middle of the body. */
    public static Vec3 offset(Spot spot, float yaw, float pitch) {
        return ReadyPose.look(stageYaw(spot, yaw), Math.max(MOST_UP, Math.min(MOST_DOWN, pitch))).scale(spot.distance()).subtract(0.0D, DROP, 0.0D);
    }

    /** The way from the wielder to the body: the stage is square on to them, not to their look. */
    public static float stageYaw(Spot spot, float yaw) {
        return spot.isThere() ? spot.angle() : yaw + spot.angle();
    }

    /** How much of {@code offset} there is room for. */
    public static double reach(Level level, Entity wielder, Vec3 eye, Vec3 offset, double width) {
        double length = offset.length();
        double half = width * 0.5D;
        Vec3 to = eye.add(offset.scale((length + half) / length));
        HitResult wall = level.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder));
        return wall.getType() == HitResult.Type.MISS ? 1.0D
                : Math.max(LEAST_REACH, Math.min(1.0D, (wall.getLocation().distanceTo(eye) - half) / length));
    }

    /** Where its feet are, with a wielder standing at {@code floor}. */
    public static Vec3 feet(Vec3 eye, Vec3 offset, double reach, double height, double floor) {
        Vec3 middle = eye.add(offset.scale(reach));
        return new Vec3(middle.x, Math.max(floor + OFF_THE_GROUND, middle.y - height * 0.5D), middle.z);
    }

    /** All of it, for a wielder as they are now. */
    public static Vec3 feet(Entity wielder, double width, double height, Spot spot) {
        Vec3 eye = wielder.getEyePosition();
        Vec3 offset = offset(spot, wielder.getYRot(), wielder.getXRot());
        return feet(eye, offset, reach(wielder.level(), wielder, eye, offset, width), height, wielder.getY());
    }
}

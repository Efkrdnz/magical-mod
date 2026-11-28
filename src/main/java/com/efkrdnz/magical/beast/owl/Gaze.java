package com.efkrdnz.magical.beast.owl;

/**
 * The owl's head: its eyes cannot move, so where it looks is where the head points. Pure, pinned by
 * GazeTest. Angles are Minecraft yaw in degrees (0 is +Z, clockwise from above); a bearing is the yaw
 * from the owl to a point.
 */
public final class Gaze {
    private Gaze() {
    }

    /** {@code a - b} wrapped into [-180, 180). */
    public static double difference(double a, double b) {
        double d = (a - b) % 360.0;
        if (d >= 180.0) {
            d -= 360.0;
        } else if (d < -180.0) {
            d += 360.0;
        }
        return d;
    }

    /** The yaw from {@code (dx, dz)}. */
    public static double bearing(double dx, double dz) {
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** The head turned toward {@code goal} by at most {@code rate} degrees, the short way round. */
    public static double turn(double head, double goal, double rate) {
        double d = difference(goal, head);
        if (Math.abs(d) <= rate) {
            return goal;
        }
        return head + Math.copySign(rate, d);
    }

    /** The head kept within {@code max} degrees of the body, either way. */
    public static double clampToBody(double head, double body, double max) {
        double d = difference(head, body);
        if (d > max) {
            return body + max;
        }
        if (d < -max) {
            return body - max;
        }
        return head;
    }

    /** Whether a point at {@code bearing} is inside a cone of {@code halfAngle} round {@code look}. */
    public static boolean inCone(double look, double bearing, double halfAngle) {
        return Math.abs(difference(bearing, look)) <= halfAngle;
    }
}

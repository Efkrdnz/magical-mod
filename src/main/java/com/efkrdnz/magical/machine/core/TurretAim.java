package com.efkrdnz.magical.machine.core;

/**
 * Which way a turret's head looks, in Minecraft's angles: yaw 0 is south (+z) and turns clockwise seen
 * from above, pitch is positive looking down. The head turns at a limited rate and the short way round.
 */
public record TurretAim(float yaw, float pitch) {
    /** How far it turns a tick, each way. */
    public static final float TURN_A_TICK = 12.0F;
    /** Within this of its target it is on it, and may fire. */
    public static final float ALIGNED = 8.0F;
    /** How far up it can look (pitch is negative up). */
    public static final float HIGHEST = -75.0F;
    /** How far down it can look. */
    public static final float LOWEST = 60.0F;

    public TurretAim {
        yaw = wrap(yaw);
        pitch = Math.max(HIGHEST, Math.min(LOWEST, pitch));
    }

    /** Looking along this way. A way of no length looks level and south. */
    public static TurretAim toward(double dx, double dy, double dz) {
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (flat < 1.0E-6D && Math.abs(dy) < 1.0E-6D) {
            return new TurretAim(0.0F, 0.0F);
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, flat));
        return new TurretAim(yaw, pitch);
    }

    /** One tick of turning toward that, the short way round, no faster than the rate. */
    public TurretAim toward(TurretAim want, float rate) {
        float dyaw = wrap(want.yaw - yaw);
        float dpitch = want.pitch - pitch;
        return new TurretAim(yaw + clamp(dyaw, rate), pitch + clamp(dpitch, rate));
    }

    /** How far off that it is: the larger of the two angles. */
    public float off(TurretAim want) {
        return Math.max(Math.abs(wrap(want.yaw - yaw)), Math.abs(want.pitch - pitch));
    }

    public boolean on(TurretAim want) {
        return off(want) <= ALIGNED;
    }

    /** The way it looks, as a unit vector {x, y, z}. */
    public double[] look() {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        return new double[] {-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p)};
    }

    /** An angle in -180 to 180. */
    public static float wrap(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) {
            wrapped -= 360.0F;
        }
        if (wrapped < -180.0F) {
            wrapped += 360.0F;
        }
        return wrapped;
    }

    private static float clamp(float value, float rate) {
        return Math.max(-rate, Math.min(rate, value));
    }
}

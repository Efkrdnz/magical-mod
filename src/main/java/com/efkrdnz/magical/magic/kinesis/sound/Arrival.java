package com.efkrdnz.magical.magic.kinesis.sound;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Whether a thing that flies is about to arrive: what a snap in time can stop. Pure. */
public final class Arrival {
    /** Ticks ahead a snap is in time. */
    public static final int TICKS = 8;
    private static final double MARGIN = 0.8D;

    private Arrival() {}

    public static boolean isDue(Vec3 at, Vec3 step, AABB body, double wide) {
        if (step.lengthSqr() < 1.0E-3D || step.dot(body.getCenter().subtract(at)) <= 0.0D) {
            return false;
        }
        AABB box = body.inflate(MARGIN + wide);
        return box.contains(at) || box.clip(at, at.add(step.scale(TICKS))).isPresent();
    }
}

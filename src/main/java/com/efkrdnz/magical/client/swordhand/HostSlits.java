package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.client.swordhand.ClientSwordhand.Slit;
import com.efkrdnz.magical.entity.steel.SwordHostEntity;
import com.efkrdnz.magical.magic.kinesis.steel.HostPose;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.phys.Vec3;

/** The line each sword of a Host leaves in the air: sampled however few frames there are. */
public final class HostSlits {
    private static final double FROM = -1.4D;
    private static final double TO = 1.8D;
    private static final double STEP = 0.1D;
    private static final double BASE = 0.35D;

    private static final class Run {
        final double landed;
        Slit slit;
        double seenTo = FROM - STEP;

        Run(double landed) {
            this.landed = landed;
        }
    }

    private static final Map<Long, Run> RUNS = new HashMap<>();

    private HostSlits() {}

    static void clear() {
        RUNS.clear();
    }

    static void tick(double now) {
        RUNS.values().removeIf(run -> now - run.landed > HostPose.AFTER + 2.0D);
    }

    /** One sword of it, {@code t} ticks after its cut lands. */
    public static void sample(SwordHostEntity host, int index, double now, double t, float partial) {
        if (Double.isNaN(t) || t < FROM || t > TO + 1.5D) {
            return;
        }
        long key = (long) host.getId() << 8 | index;
        Run run = RUNS.get(key);
        if (run == null || Math.abs(run.landed - (now - t)) > 1.5D) {
            run = new Run(now - t);
            RUNS.put(key, run);
        }
        for (double at = run.seenTo + STEP; at <= Math.min(t, TO); at += STEP) {
            HostPose pose = host.pose(index, now - (t - at), partial);
            Vec3 tip = pose.at().add(pose.blade().scale(host.blade()));
            if (run.slit == null) {
                run.slit = ClientSwordhand.slit();
            }
            run.slit.add(now - (t - at), pose.at().add(pose.blade().scale(host.blade() * BASE)), tip);
            run.seenTo = at;
        }
    }
}

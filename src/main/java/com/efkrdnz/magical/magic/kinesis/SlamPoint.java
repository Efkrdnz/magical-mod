package com.efkrdnz.magical.magic.kinesis;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Where a slam comes down: what is aimed at, or the ground under as far as the hands go. Both sides ask. */
public final class SlamPoint {
    private static final double AHEAD = 0.75D;
    private static final double DROP = 6.0D;

    private SlamPoint() {}

    public static Vec3 of(Level level, Entity wielder, Vec3 eye, Vec3 look, double reach) {
        Vec3 end = eye.add(look.scale(reach * AHEAD));
        BlockHitResult ahead = clip(level, wielder, eye, end);
        Vec3 over = ahead.getType() == HitResult.Type.MISS ? end : ahead.getLocation().subtract(look.scale(0.1D));
        BlockHitResult under = clip(level, wielder, over, over.subtract(0.0D, DROP, 0.0D));
        return under.getType() == HitResult.Type.MISS ? over : under.getLocation();
    }

    private static BlockHitResult clip(Level level, Entity wielder, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder));
    }
}

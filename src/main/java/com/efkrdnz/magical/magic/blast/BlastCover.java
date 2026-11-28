package com.efkrdnz.magical.magic.blast;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * How much of a body a blast can see, 0..1: the share of a few points on the body that have a clear
 * line back to the centre.
 *
 * <p>Vanilla's {@code ServerExplosion.getSeenPercent} casts a ray from a grid over the whole box,
 * about forty-five for a zombie, each as long as the distance to the blast. A radius-64 front meets
 * two hundred bodies over a handful of ticks, which made cover the dearest thing a big blast did on
 * the server. Five points answer the questions cover is asked - is the body behind a wall, half
 * behind one, or out in the open - at a ninth of the rays: the middle, the head, the feet and one
 * either side across the line to the blast, so a body peeking round a corner is half seen. A body
 * more than one and a half blocks wide or two and a half tall gets four more at its corners.
 */
public final class BlastCover {
    /** Past these, a body is big enough to need its corners looked at too. */
    private static final double WIDE = 1.5D;
    private static final double TALL = 2.5D;

    private BlastCover() {}

    public static float seen(ServerLevel level, Vec3 centre, LivingEntity body) {
        AABB box = body.getBoundingBox();
        if (box.contains(centre)) {
            return 1.0F;
        }
        double cx = (box.minX + box.maxX) * 0.5D;
        double cz = (box.minZ + box.maxZ) * 0.5D;
        double width = Math.max(box.getXsize(), box.getZsize());
        double height = box.getYsize();
        double dx = cx - centre.x;
        double dz = cz - centre.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        // Across the line to the blast, level: the side a body can be half hidden on.
        double sx = flat < 1.0E-4D ? 1.0D : -dz / flat;
        double sz = flat < 1.0E-4D ? 0.0D : dx / flat;
        double side = width * 0.4D;
        double low = box.minY + height * 0.1D;
        double mid = box.minY + height * 0.5D;
        double high = box.maxY - height * 0.1D;
        int clear = 0;
        int asked = 0;
        clear += clear(level, centre, body, cx, mid, cz);
        clear += clear(level, centre, body, cx, high, cz);
        clear += clear(level, centre, body, cx, low, cz);
        clear += clear(level, centre, body, cx + sx * side, mid, cz + sz * side);
        clear += clear(level, centre, body, cx - sx * side, mid, cz - sz * side);
        asked += 5;
        if (width > WIDE || height > TALL) {
            double quarter = height * 0.25D;
            for (int s = -1; s <= 1; s += 2) {
                clear += clear(level, centre, body, cx + s * sx * side, box.minY + quarter, cz + s * sz * side);
                clear += clear(level, centre, body, cx + s * sx * side, box.maxY - quarter, cz + s * sz * side);
            }
            asked += 4;
        }
        return clear / (float) asked;
    }

    private static int clear(ServerLevel level, Vec3 centre, LivingEntity body, double x, double y, double z) {
        HitResult hit = level.clip(new ClipContext(new Vec3(x, y, z), centre, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body));
        return hit.getType() == HitResult.Type.MISS ? 1 : 0;
    }
}

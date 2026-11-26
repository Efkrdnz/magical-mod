package com.efkrdnz.magical.magic.apex;

import net.minecraft.world.phys.Vec3;

/** Exact volumes shared by catastrophe damage, terrain and renderers. */
public final class ZoneMath {
    private ZoneMath() {}

    public static boolean ringWall(Vec3 point, Vec3 centre, double radius, double thickness, double height) {
        double y = point.y - centre.y;
        if (y < -3.0D || y > height) {
            return false;
        }
        double horizontal = Math.hypot(point.x - centre.x, point.z - centre.z);
        return Math.abs(horizontal - radius) <= thickness * 0.5D;
    }

    public static boolean sphere(Vec3 point, Vec3 centre, double radius) {
        return point.distanceToSqr(centre) <= radius * radius;
    }

    public static boolean shell(Vec3 point, Vec3 centre, double radius, double thickness) {
        double distance = point.distanceTo(centre);
        return distance >= Math.max(0.0D, radius - thickness * 0.5D)
                && distance <= radius + thickness * 0.5D;
    }

    public static boolean capsule(Vec3 point, Vec3 from, Vec3 to, double radius) {
        Vec3 axis = to.subtract(from);
        double lengthSqr = axis.lengthSqr();
        double t = lengthSqr < 1.0E-9D ? 0.0D
                : Math.max(0.0D, Math.min(1.0D, point.subtract(from).dot(axis) / lengthSqr));
        return point.distanceToSqr(from.add(axis.scale(t))) <= radius * radius;
    }
}

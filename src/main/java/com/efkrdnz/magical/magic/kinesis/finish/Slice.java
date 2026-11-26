package com.efkrdnz.magical.magic.kinesis.finish;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * A plane something is cut along, and the side of it that is meant: what its {@code normal} points into. Pure;
 * {@code SliceTest} pins it.
 *
 * @param off how far along the normal it is from the origin
 */
public record Slice(Vec3 normal, double off) {
    private static final double ON = 1.0E-5D;

    /** A corner of a face, and where in its picture it is. */
    public record Corner(Vec3 at, double u, double v) {
        private Corner toward(Corner other, double share) {
            return new Corner(at.lerp(other.at, share), u + (other.u - u) * share, v + (other.v - v) * share);
        }
    }

    public static Slice through(Vec3 point, Vec3 normal) {
        return new Slice(normal, point.dot(normal));
    }

    /** How far past it a point is. */
    public double past(Vec3 point) {
        return point.dot(normal) - off;
    }

    /** The same plane, and its other side. */
    public Slice other() {
        return new Slice(normal.scale(-1.0D), -off);
    }

    public boolean isOn(Vec3 point) {
        return Math.abs(past(point)) < ON;
    }

    /** What there is of a convex polygon on this side; nothing for one that only touches it. */
    public List<Corner> keep(List<Corner> polygon) {
        List<Corner> kept = new ArrayList<>();
        for (int i = 0; i < polygon.size(); i++) {
            Corner here = polygon.get(i);
            Corner next = polygon.get((i + 1) % polygon.size());
            double a = past(here.at());
            double b = past(next.at());
            if (a >= -ON) {
                kept.add(here);
            }
            if (a > ON && b < -ON || a < -ON && b > ON) {
                kept.add(here.toward(next, a / (a - b)));
            }
        }
        return kept.stream().anyMatch(corner -> past(corner.at()) > ON) ? kept : List.of();
    }

    /** Round these points of the plane, the least convex shape that has them all: anticlockwise to whoever the normal looks at. */
    public List<Vec3> outline(List<Vec3> points) {
        Vec3 a = across();
        Vec3 b = normal.cross(a);
        List<Vec3> sorted = points.stream().sorted(Comparator.<Vec3>comparingDouble(p -> p.dot(a)).thenComparingDouble(p -> p.dot(b))).toList();
        List<Vec3> round = new ArrayList<>(half(sorted, a, b));
        List<Vec3> back = half(sorted.reversed(), a, b);
        round.addAll(back);
        return round.size() < 3 ? List.of() : round;
    }

    /** Some way along the plane. */
    public Vec3 across() {
        Vec3 side = normal.cross(Math.abs(normal.y) < 0.9D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(1.0D, 0.0D, 0.0D));
        return side.normalize();
    }

    /** One side of the outline, without its last point. */
    private static List<Vec3> half(List<Vec3> sorted, Vec3 a, Vec3 b) {
        List<Vec3> side = new ArrayList<>();
        for (Vec3 point : sorted) {
            while (side.size() > 1 && turn(side.get(side.size() - 2), side.getLast(), point, a, b) <= ON * ON) {
                side.removeLast();
            }
            side.add(point);
        }
        if (!side.isEmpty()) {
            side.removeLast();
        }
        return side;
    }

    private static double turn(Vec3 from, Vec3 over, Vec3 to, Vec3 a, Vec3 b) {
        Vec3 first = over.subtract(from);
        Vec3 then = to.subtract(from);
        return first.dot(a) * then.dot(b) - first.dot(b) * then.dot(a);
    }
}

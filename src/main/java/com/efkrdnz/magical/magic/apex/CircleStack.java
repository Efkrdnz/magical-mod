package com.efkrdnz.magical.magic.apex;

import net.minecraft.world.phys.Vec3;

/**
 * Judgement's one vertical axis: the anchor on the ground, the top of the world above it, and the five
 * sky seals hung under that top. The core that hits, the cover test and the renderer all read it.
 */
public final class CircleStack {
    /** How far under the top each seal hangs, top seal first. */
    public static final double[] SEAL_DROP = {0, 14, 28, 44, 64};
    /** Each seal's radius as a share of the Sentence's radius. */
    public static final double[] SEAL_RADIUS = {1.0D, 0.7D, 0.48D, 0.3D, 0.18D};

    private final Vec3 anchor;
    private final double top;
    private final double radius;

    public CircleStack(Vec3 anchor, double top, double radius) {
        this.anchor = anchor;
        this.top = top;
        this.radius = radius;
    }

    public Vec3 anchor() {
        return anchor;
    }

    public double top() {
        return top;
    }

    public double radius() {
        return radius;
    }

    /** Unit vector up the column: straight up. */
    public Vec3 axis() {
        return new Vec3(0.0D, 1.0D, 0.0D);
    }

    public Vec3 sealCentre(int index) {
        return new Vec3(anchor.x, top - SEAL_DROP[index], anchor.z);
    }

    public double sealRadius(int index) {
        return SEAL_RADIUS[index] * radius;
    }

    /** How far a point stands from the axis, across it. */
    public double distanceToAxis(Vec3 point) {
        return Math.hypot(point.x - anchor.x, point.z - anchor.z);
    }

    /** Inside the column of {@code coreRadius} that runs from {@code below} under the anchor to the top. */
    public boolean capsuleContains(Vec3 point, double coreRadius, double below) {
        return point.y >= anchor.y - below && point.y <= top && distanceToAxis(point) <= coreRadius;
    }
}

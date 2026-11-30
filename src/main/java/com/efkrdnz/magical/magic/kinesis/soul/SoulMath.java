package com.efkrdnz.magical.magic.kinesis.soul;

import net.minecraft.world.phys.Vec3;

/** Where a held soul hangs, how far a spirit may go, and what two souls make of each other's bodies. Pure. */
public final class SoulMath {
    /** Off the eye. */
    public static final double NEAREST = 2.2D;
    public static final double HELD = 3.2D;
    public static final double FARTHEST = 32.0D;
    /** The chest of a body, as a share of its height: where a hand goes in, and what it holds a soul by. */
    public static final double CHEST = 0.64D;
    private static final double ASIDE = 0.62D;
    private static final double BELOW = 0.18D;

    /** A spirit is drawn back from here. */
    public static final double TETHER = 48.0D;
    /** And from here it is simply home. */
    public static final double TORN = 64.0D;

    private SoulMath() {}

    /** Where the chest of a soul in a hand is. */
    public static Vec3 held(Vec3 eye, Vec3 look, Vec3 right, boolean rightHand, double distance) {
        Vec3 up = right.cross(look);
        return eye.add(look.scale(distance)).add(right.scale((rightHand ? ASIDE : -ASIDE) * distance / HELD)).subtract(up.scale(BELOW * distance));
    }

    public static double reach(double distance, int notches) {
        // A notch moves it further the further out it is, so the far end of the reach is a few notches away, not forty.
        return Math.max(NEAREST, Math.min(FARTHEST, distance + notches * Math.max(0.6D, distance * 0.15D)));
    }

    /** What is added to the way a spirit moves at this place, its body being there; nothing inside the tether. */
    public static Vec3 tether(Vec3 at, Vec3 body) {
        Vec3 back = body.subtract(at);
        double over = back.length() - TETHER;
        return over <= 0.0D ? Vec3.ZERO : back.normalize().scale(Math.min(1.5D, 0.15D + over * 0.12D));
    }

    /** The health of a body that has the share another one had; never dead of it. */
    public static float share(float health, float max, float into) {
        float share = max <= 0.0F ? 1.0F : Math.max(0.0F, Math.min(1.0F, health / max));
        return Math.max(1.0F, share * into);
    }

    /** As much of a wound as leaves a point of life. */
    public static float sparing(float damage, float life) {
        return Math.max(0.0F, Math.min(damage, life - 1.0F));
    }
}

package com.efkrdnz.magical.magic.apex;

import com.efkrdnz.magical.network.FirstPersonEffectPayload;
import com.efkrdnz.magical.network.MagicalNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The ground shaking under a catastrophe, felt by every player near it rather than only the caster.
 * The camera shake already exists ({@link FirstPersonEffectPayload#shake}); this decides who gets it
 * and how hard, falling off as the square of the distance left to the edge.
 */
public final class ApexQuake {
    /** Below this a shake is not worth a packet. */
    public static final double FLOOR = 0.02D;

    private ApexQuake() {}

    /** The shake a body {@code distance} from the centre feels; zero at and past the radius. */
    public static double felt(double strength, double distance, double radius) {
        if (radius <= 0.0D || distance >= radius) {
            return 0.0D;
        }
        double left = 1.0D - Math.max(0.0D, distance) / radius;
        double s = strength * left * left;
        return s < FLOOR ? 0.0D : s;
    }

    public static void shake(ServerLevel level, Vec3 centre, double strength, double radius, int ticks) {
        double reach = radius * radius;
        for (ServerPlayer player : level.players()) {
            double d2 = player.distanceToSqr(centre);
            if (d2 >= reach) {
                continue;
            }
            double s = felt(strength, Math.sqrt(d2), radius);
            if (s > 0.0D) {
                MagicalNetwork.playFirstPersonEffect(player, FirstPersonEffectPayload.shake(ticks, (float) s));
            }
        }
    }
}

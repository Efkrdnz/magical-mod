package com.efkrdnz.magical.magic.kinesis.finish;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a wire did to a body, as it is set on the stage. Pure; {@code SlicedTest} pins it.
 *
 * @param plane  it went through it in, the upper side of it meant
 * @param motion the body's, a tick
 */
public record Severed(Slice plane, Vec3 motion) {
    /** Of the way from the middle of a body to its skin: no nearer to that is it cut, or there is nothing to fall off. */
    private static final double INSIDE = 0.8D;

    public Severed {
        plane = plane.normal().y < 0.0D ? plane.other() : plane;
    }

    /** The same plane, or the one nearest to it that goes well through this. */
    Slice within(AABB core) {
        Vec3 n = plane.normal();
        double reach = INSIDE * 0.5D * (Math.abs(n.x) * core.getXsize() + Math.abs(n.y) * core.getYsize() + Math.abs(n.z) * core.getZsize());
        double off = plane.past(core.getCenter());
        double to = Math.max(-reach, Math.min(reach, off));
        return to == off ? plane : new Slice(n, plane.off() + off - to);
    }
}

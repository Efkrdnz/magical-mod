package com.efkrdnz.magical.magic.kinesis.finish;

import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.about;
import static com.efkrdnz.magical.magic.kinesis.finish.FinishShow.smooth;

import net.minecraft.world.phys.Vec3;

/** Where a body is as it is whirled: round where they all meet with its feet flung out, or on the spot if it is alone. */
final class Whirl {
    /** Radians a tick, at the fastest. */
    private static final double SPOT = 0.8D;
    private static final double ORBIT = 0.5D;
    private static final double TILT = 0.95D;
    /** Feet that are flung out would be in the wielder's face. */
    private static final double AWAY = 0.9D;

    private final FinishShow show;
    private final Vec3 centre;

    Whirl(FinishShow show) {
        this.show = show;
        this.centre = show.body.core().getCenter();
    }

    /** How far round, in radians: faster and faster, and then no faster. */
    double round(double t) {
        double since = Math.max(0.0D, t - show.grab());
        double full = show.grip.climax() - show.grab();
        double rate = show.isGroup ? ORBIT : SPOT;
        return since <= full ? 0.5D * rate * since * since / full : rate * (since - full * 0.5D);
    }

    Vec3 place(Vec3 point, double t) {
        double work = show.work(t);
        if (!show.isGroup) {
            return about(point, centre, FinishShow.UP, round(t));
        }
        Vec3 ahead = Together.ahead(show);
        double bearing = Math.PI * (0.5D + 2.0D * show.among.at() / show.among.count());
        Vec3 out = ahead.scale(Math.cos(bearing)).add(Together.left(show).scale(Math.sin(bearing)));
        double wide = Math.max(show.body.core().getXsize(), show.body.core().getZsize());
        double radius = Math.max(0.75D + 0.4D * wide, 0.4D * show.among.count());
        Vec3 heart = show.meet.add(ahead.scale(AWAY));
        Vec3 seat = new Vec3(heart.x, centre.y, heart.z).add(out.scale(radius));
        Vec3 tilted = about(point, centre, out.cross(FinishShow.UP), TILT * smooth((work - 0.1D) / 0.9D));
        return about(tilted.add(seat.subtract(centre).scale(smooth(work / 0.4D))), heart, FinishShow.UP, round(t));
    }

    /** A direction of the body, as it is turned. */
    Vec3 way(Vec3 way, double t) {
        return place(centre.add(way), t).subtract(place(centre, t));
    }

    /** What something at a point of it is let go with, a tick. */
    Vec3 speed(Vec3 point, double t) {
        return place(point, t).subtract(place(point, t - 0.5D)).scale(2.0D);
    }
}

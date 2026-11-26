package com.efkrdnz.magical.magic.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy.Build;
import net.minecraft.world.phys.Vec3;

/**
 * How a body is set on the stage of a {@link FinishShow}: a tall one facing its wielder, a long one side on
 * with its head to their right, and one that is to lie rolled over on its side with its head there too.
 *
 * @param yaw    about y from facing away
 * @param isLaid rolled a quarter turn about its middle, as high as {@code middle}
 */
public record Staging(double yaw, boolean isLaid, double middle) {
    private static final double QUARTER = Math.PI * 0.5D;
    private static final Vec3 FRONT = new Vec3(0.0D, 0.0D, 1.0D);

    public static Staging of(Finisher finisher, Anatomy body) {
        boolean isSideOn = body.build() == Build.LONG && finisher != Finisher.TOSS && finisher.end() != Finisher.End.LIMBS && finisher != Finisher.MASH;
        return new Staging(isSideOn ? -QUARTER : Math.PI, finisher == Finisher.DRAW && !isSideOn, body.whole().getCenter().y);
    }

    /** As it stands; {@code yaw} is from its own facing to the stage's. */
    public static Staging standing(double yaw, Anatomy body) {
        return new Staging(yaw, false, body.whole().getCenter().y);
    }

    /** A point of the body as it stood, on the stage. */
    public Vec3 place(Vec3 point) {
        Vec3 turned = Anatomy.turned(point, yaw);
        return isLaid ? new Vec3(middle - turned.y, turned.x + middle, turned.z) : turned;
    }

    /** And a direction. */
    public Vec3 way(Vec3 way) {
        Vec3 turned = Anatomy.turned(way, yaw);
        return isLaid ? new Vec3(-turned.y, turned.x, turned.z) : turned;
    }

    public Anatomy placed(Anatomy body) {
        return body.mapped(this::place);
    }

    /** How far a laid body is still rolled back, at {@code share} of standing up. */
    public double roll(double share) {
        return isLaid ? -QUARTER * share : 0.0D;
    }

    /** A point of the stage with the body {@code share} of the way back to standing. */
    public Vec3 upright(Vec3 point, double share) {
        return isLaid ? FinishShow.about(point, new Vec3(0.0D, middle, 0.0D), FRONT, roll(share)) : point;
    }
}

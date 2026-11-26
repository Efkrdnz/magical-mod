package com.efkrdnz.magical.magic.kinesis;

import net.minecraft.world.phys.Vec3;

/**
 * Where a striking hand is, in the wielder's own frame: x to their right, y up, z the way they look,
 * from the eye. It leaves its post, draws back, lands on the tick the blow does and comes home, growing
 * to the size it hits at on the way. Pure; {@code StrikePoseTest} pins it.
 *
 * @param scale  how big the hand is
 * @param weight 0 as it stood ready, 1 wholly in the blow: how far palm, fingers and curl are the blow's own
 */
public record StrikePose(Vec3 at, Vec3 palm, Vec3 fingers, float curl, double scale, double weight) {
    private static final float FIST = 0.93F;
    /** Ticks a hand stays where it has landed. */
    private static final float STAY = 1.5F;
    /** Ticks a plunging hand takes to get under its wielder. */
    private static final float UNDER = 4.0F;

    /** What a blow is drawn with. {@code mark} is where a blow on the ground falls. */
    public record Frame(Vec3 post, Vec3 mark, double hand, double reach, double rest, float total) {}

    public static StrikePose of(Strike strike, float t, Frame frame, boolean rightHand) {
        double side = rightHand ? 1.0D : -1.0D;
        Vec3 draw = drawn(strike, frame, side);
        Vec3 land = landing(strike, frame, side);
        float lands = strike == Strike.PLUNGE ? UNDER : Math.max(0.01F, strike.lands());
        float drawTicks = Math.min(lands * 0.6F, strike == Strike.SLAM ? 5.5F : 2.0F);
        double weight;
        Vec3 at;
        if (t < drawTicks) {
            weight = smooth(t / drawTicks);
            at = frame.post().lerp(draw, weight);
        } else if (t < lands) {
            double u = (t - drawTicks) / (lands - drawTicks);
            weight = 1.0D;
            at = draw.lerp(land, u * u).add(bulge(strike, frame, u * u));
        } else if (strike == Strike.PLUNGE || t < lands + STAY) {
            weight = 1.0D;
            at = land;
        } else {
            weight = 1.0D - smooth((t - lands - STAY) / Math.max(1.0F, frame.total() - lands - STAY));
            at = frame.post().lerp(land, weight);
        }
        // A straight blow grows on its way out: beside its wielder's eyes a full-sized fist is a wall.
        boolean isStraight = strike == Strike.PUNCH || strike == Strike.LUNGE;
        double out = Math.max(0.0D, (t - drawTicks) / (lands - drawTicks));
        double grown = t >= lands ? weight : isStraight ? out * out * out : smooth(t / lands);
        return new StrikePose(at, palm(strike, side), fingers(strike), curl(strike), frame.rest() + (frame.hand() - frame.rest()) * grown, weight);
    }

    private static Vec3 drawn(Strike strike, Frame frame, double side) {
        double hand = frame.hand();
        return switch (strike) {
            case UPPERCUT -> new Vec3(side * 0.25D * hand, -0.5D - 0.8D * hand, frame.reach() * 0.45D);
            case SWEEP -> new Vec3(side * frame.reach() * 0.75D, -0.1D, frame.reach() * 0.35D);
            case SLAM -> new Vec3(side * 0.4D * hand, 0.6D + 0.9D * hand, frame.reach() * 0.4D);
            case PLUNGE, CRASH -> frame.post();
            default -> frame.post().add(0.0D, 0.0D, -0.35D);
        };
    }

    private static Vec3 landing(Strike strike, Frame frame, double side) {
        double hand = frame.hand();
        return switch (strike) {
            case UPPERCUT -> new Vec3(side * 0.1D * hand, 0.3D + 0.8D * hand, frame.reach() * 0.6D);
            case SWEEP -> new Vec3(-side * frame.reach() * 0.75D, -0.1D, frame.reach() * 0.35D);
            case SLAM, PLUNGE, CRASH -> frame.mark().add(side * 0.4D * hand, 0.0D, 0.0D);
            default -> new Vec3(side * 0.1D * hand, -0.12D, Math.max(0.9D, frame.reach() - hand * 0.5D));
        };
    }

    /** A sweep goes out in front on its way across. */
    private static Vec3 bulge(Strike strike, Frame frame, double u) {
        return strike == Strike.SWEEP ? new Vec3(0.0D, 0.0D, Math.sin(Math.PI * u) * frame.reach() * 0.45D) : Vec3.ZERO;
    }

    private static Vec3 palm(Strike strike, double side) {
        return switch (strike) {
            case UPPERCUT -> new Vec3(0.0D, 0.0D, -1.0D);
            case SWEEP, SLAM -> new Vec3(-side, 0.0D, 0.0D);
            case PLUNGE, CRASH -> new Vec3(0.0D, -1.0D, 0.0D);
            default -> new Vec3(-side * 0.45D, -0.9D, 0.0D).normalize();
        };
    }

    private static Vec3 fingers(Strike strike) {
        return switch (strike) {
            case UPPERCUT -> new Vec3(0.0D, 1.0D, 0.0D);
            case PLUNGE, CRASH -> new Vec3(0.0D, 0.0D, 1.0D);
            default -> new Vec3(0.0D, 0.1D, 1.0D);
        };
    }

    private static float curl(Strike strike) {
        return switch (strike) {
            case SWEEP, PLUNGE, CRASH -> 0.1F;
            default -> FIST;
        };
    }

    private static double smooth(double u) {
        double t = Math.max(0.0D, Math.min(1.0D, u));
        return t * t * (3.0D - 2.0D * t);
    }
}

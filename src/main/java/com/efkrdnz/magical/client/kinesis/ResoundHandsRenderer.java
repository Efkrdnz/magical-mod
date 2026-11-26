package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.ClientKinesisHands.Place;
import com.efkrdnz.magical.client.kinesis.ClientKinesisHands.Shown;
import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.client.resound.ClientResound;
import com.efkrdnz.magical.client.resound.ClientResound.Act;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.kinesis.sound.Resonance;
import com.efkrdnz.magical.magic.kinesis.sound.SoundPose;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.Phase;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The hands of Sound while they make one ({@link SoundPose}), and round a thing that is struck or hummed at. */
public final class ResoundHandsRenderer {
    private static final int WHITE = 0xFFFFFF;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    /** How much of a ringing hand is seen where it is not. */
    private static final float BLUR = 0.42F;
    private static final float FLICKED = 8.0F;
    private static final float RINGS = 24.0F;

    private ResoundHandsRenderer() {}

    /** A wielder's own frame, from the eye: their right, their up and the way they look. */
    public record Stand(Vec3 eye, Vec3 side, Vec3 up, Vec3 look) {
        public static Stand of(Entity wielder, boolean own, float partial) {
            Vec3 look = own ? wielder.getViewVector(partial) : ReadyPose.look(wielder.getViewYRot(partial), wielder.getViewXRot(partial) * 0.6F);
            Vec3 side = ReadyPose.right(wielder.getViewYRot(partial));
            return new Stand(wielder.getEyePosition(partial), side, side.cross(look), look);
        }

        public Vec3 at(Vec3 local) {
            return eye.add(way(local));
        }

        public Vec3 way(Vec3 local) {
            return side.scale(local.x).add(up.scale(local.y)).add(look.scale(local.z));
        }

        public Vec3 local(Vec3 at) {
            Vec3 off = at.subtract(eye);
            return new Vec3(off.dot(side), off.dot(up), off.dot(look));
        }
    }

    /** True when this hand is making a sound, and so has been drawn here. */
    static boolean draw(Frame frame, Entity wielder, boolean right, Vec3 post, ReadyPose stood, float rest, boolean own, float presence, float age, float partial) {
        Act act = ClientResound.act(wielder.getId(), right ? HandPair.RIGHT : HandPair.LEFT);
        if (act == null) {
            return false;
        }
        Stand stand = Stand.of(wielder, own, partial);
        Vec3 home = stand.local(post);
        SoundPose pose = pose(act, act.age(partial), home, rest, right);
        Vec3 at = stand.at(pose.at());
        Vec3 palm = stand.way(pose.palm()).lerp(stood.palm(), pose.home()).normalize();
        Vec3 fingers = stand.way(pose.fingers()).lerp(stood.fingers(), pose.home());
        Fingers joints = pose.joints().toward(Fingers.curl(stood.curl()), pose.home());
        rung(frame, at, palm, fingers, (float) pose.scale(), joints, right, presence, age, pose.tremble() / Math.max(0.2D, rest) * pose.scale(), WHITE);
        return true;
    }

    private static SoundPose pose(Act act, float t, Vec3 home, float rest, boolean right) {
        return switch (act.gesture) {
            case DRAW -> SoundPose.draw(t, home, rest, right);
            case RING -> SoundPose.ring(t, rest, right);
            case CLAP -> SoundPose.clap(t, home, rest, act.charge, right);
            default -> SoundPose.of(act.gesture, t, new SoundPose.Frame(home, rest, act.total, act.plays && (act.raised || t >= act.gesture.lands())), right);
        };
    }

    /** A hand that rings is seen where it is and, fainter, at either end of its shaking. */
    private static void rung(Frame frame, Vec3 at, Vec3 palm, Vec3 fingers, float size, Fingers joints, boolean right, float alpha, float age, double tremble, int rgb) {
        GhostHandRenderer.draw(frame, at.add(palm.scale(0.35D * tremble * Mth.sin(age * 9.1F))), palm, fingers, size, joints, right, alpha, age, rgb);
        if (tremble > 0.003D) {
            float faint = alpha * BLUR * (float) Math.min(1.0D, tremble / 0.03D);
            Vec3 shake = palm.scale(tremble).add(fingers.cross(palm).normalize().scale(0.5D * tremble * Mth.sin(age * 5.3F)));
            frame.later().add(over -> {
                GhostHandRenderer.draw(over, at.add(shake), palm, fingers, size * 1.01F, joints, right, faint, age, rgb);
                GhostHandRenderer.draw(over, at.subtract(shake), palm, fingers, size * 1.01F, joints, right, faint, age, rgb);
            });
        }
    }

    // ---- round what is held ----

    /** True when this phase is one of theirs, and the hands have been drawn. */
    static boolean held(Frame frame, Minecraft minecraft, Entity caster, Shown shown, float presence, float partial) {
        if (shown.fading >= 0 || shown.phase() != Phase.FORK && shown.phase() != Phase.RESONATE || shown.places.isEmpty()) {
            return false;
        }
        Vec3 eye = caster.getEyePosition(partial);
        float age = shown.age + partial;
        for (Place place : shown.places) {
            Place now = GhostHandRenderer.live(minecraft, shown, place, partial);
            if (shown.phase() == Phase.FORK) {
                fork(frame, eye, now, shown.phaseAge + partial, presence, age);
            } else {
                hum(frame, eye, now, shown.phaseAge, presence, age);
            }
        }
        return true;
    }

    private static Vec3 across(Vec3 forward) {
        Vec3 across = forward.cross(UP);
        return across.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : across.normalize();
    }

    /** Stood on the one palm, and the other cocked beside it and let go. */
    private static void fork(Frame frame, Vec3 eye, Place place, float t, float presence, float age) {
        Vec3 forward = place.centre().subtract(eye);
        forward = forward.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : forward.normalize();
        Vec3 side = across(forward);
        float size = (float) Math.max(0.9D, Math.max(place.width(), place.height()) * 0.8D);
        double ring = t < FLICKED ? 0.0D : 0.05D * size * Math.exp(-(t - FLICKED) / RINGS * 3.0D);
        Vec3 under = place.centre().subtract(0.0D, place.height() * 0.5D + 0.1D * size, 0.0D).add(0.0D, 0.3D * ring * Mth.sin(age * 11.0F), 0.0D);
        rung(frame, under, UP, forward.add(side.scale(0.4D)), size, Fingers.curl(0.1F), false, presence, age, ring, WHITE);
        float in = Mth.clamp(t / 5.0F, 0.0F, 1.0F);
        float went = Mth.clamp((t - FLICKED + 0.7F) / 0.7F, 0.0F, 1.0F);
        double off = place.width() * 0.5D + size * (0.95D - 0.25D * in + 0.12D * went + 0.5D * Mth.clamp((t - FLICKED - 2.0F) / 12.0F, 0.0F, 1.0F));
        Vec3 at = place.centre().add(side.scale(off)).add(0.0D, 0.1D * size, 0.0D).subtract(forward.scale(0.12D * size));
        Vec3 palm = UP.scale(-0.75D).add(forward.scale(0.6D)).normalize();
        rung(frame, at, palm, side.scale(-1.0D).add(0.0D, 0.15D, 0.0D), size * 0.9F, Fingers.COCKED.toward(Fingers.FLICKED, went), true, presence, age, 0.4D * ring, WHITE);
    }

    /** Between two open palms that shake with it, and come in as it gives. */
    private static void hum(Frame frame, Vec3 eye, Place place, int told, float presence, float age) {
        double gained = Mth.clamp(told / 100 / (double) Resonance.GIVES, 0.0D, 1.0D);
        Vec3 forward = place.centre().subtract(eye);
        forward = forward.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : forward.normalize();
        Vec3 side = across(forward);
        float size = (float) Math.max(0.9D, Math.max(place.width(), place.height()) * 0.8D);
        double off = place.width() * 0.5D + size * (0.34D - 0.16D * gained);
        double shake = size * (0.012D + 0.055D * gained);
        for (boolean right : new boolean[] {false, true}) {
            Vec3 out = side.scale(right ? 1.0D : -1.0D);
            rung(frame, place.centre().add(out.scale(off)), out.scale(-1.0D).add(forward.scale(0.15D)).normalize(), UP.add(forward.scale(0.35D)), size,
                    Fingers.curl((float) (0.08F + 0.2F * gained)), right, presence, age + (right ? 5.0F : 0.0F), shake, gained > 0.0D ? 0xFFF0CC : WHITE);
        }
    }
}

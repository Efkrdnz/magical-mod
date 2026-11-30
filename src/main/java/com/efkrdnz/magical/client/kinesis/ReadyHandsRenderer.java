package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.kinesis.ClientReadyHands.Reach;
import com.efkrdnz.magical.client.kinesis.ClientReadyHands.Shown;
import com.efkrdnz.magical.client.kinesis.GhostHandRenderer.Frame;
import com.efkrdnz.magical.client.rend.ClientRend;
import com.efkrdnz.magical.client.resound.ClientResound;
import com.efkrdnz.magical.client.soul.ClientSouls;
import com.efkrdnz.magical.client.soul.ClientSpirits;
import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.magic.kinesis.GuardRule.Answer;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandPair.State;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The two hands standing beside a wielder: at their posts, out to meet something, round a caught
 * projectile, or not there at all while they are broken or at work elsewhere. They collide with
 * nothing; a wall between the shoulder and the post pulls a hand in, and one inside a block fades.
 */
public final class ReadyHandsRenderer {
    /** Ticks a hand is out meeting something. */
    static final int REACH_TICKS = 11;
    private static final float OUT_TICKS = 2.5F;
    private static final float BACK_FROM = 5.5F;
    /** A hand that breaks is seen this long at the place it broke. */
    private static final float SHATTER_TICKS = 4.0F;
    private static final float MEND_TICKS = 14.0F;
    private static final float SIZE = 0.62F;
    private static final float OWN_SIZE = 0.5F;
    private static final float RESTING_ALPHA = 0.5F;
    private static final float BURIED_ALPHA = 0.3F;
    private static final double HELD_NEAR_SQR = 6.25D;
    private static final double FLICK_SWIPE = 0.7D;

    /** A hand at its post. */
    public record Home(Vec3 at, Vec3 palm, Vec3 fingers, float curl, float size) {}

    private ReadyHandsRenderer() {}

    /** Where a hand of this wielder stands when it has nothing to do, for one that is on its way there or back. */
    public static Home home(Minecraft minecraft, Entity wielder, boolean right, float partial) {
        boolean own = wielder == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        Shown shown = ClientReadyHands.of(wielder.getId());
        float yaw = shown == null ? wielder.getViewYRot(partial) : shown.yaw(partial);
        float pitch = shown == null ? wielder.getViewXRot(partial) : shown.pitch(partial);
        Vec3 at = post(minecraft, wielder, wielder.getPosition(partial), yaw, pitch, right, own, partial);
        ReadyPose pose = ReadyPose.of(shown == null ? HandStance.BRAWL : shown.stance(), ReadyPose.look(yaw, own ? pitch : pitch * 0.4F), yaw, right);
        return new Home(at, pose.palm(), pose.fingers(), (float) pose.curl(), own ? OWN_SIZE : SIZE);
    }

    /** True when anything was drawn. */
    static boolean draw(Frame frame, Minecraft minecraft, Shown shown, float partial) {
        Entity wielder = minecraft.level.getEntity(shown.payload.wielder());
        float presence = shown.presence(partial);
        if (wielder == null || presence <= 0.01F || wielder.isSpectator() || com.efkrdnz.magical.client.rend.ClientRift.hides(wielder)) {
            return false;
        }
        boolean own = wielder == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        int busy = ClientKinesisHands.busy(shown.payload.wielder());
        boolean drawn = false;
        for (int side : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
            drawn |= hand(frame, minecraft, wielder, shown, side, busy, presence, own, partial);
        }
        return drawn;
    }

    private static boolean hand(Frame frame, Minecraft minecraft, Entity wielder, Shown shown, int side, int busy, float presence,
            boolean own, float partial) {
        boolean right = side == HandPair.RIGHT;
        long now = minecraft.level.getGameTime();
        State state = shown.payload.pair().state(side, busy, now);
        TearEntity tear = ClientRend.handsOn(wielder.getId());
        if (tear != null) {
            float yaw = shown.yaw(partial);
            float pitch = shown.pitch(partial);
            Vec3 post = post(minecraft, wielder, wielder.getPosition(partial), yaw, pitch, right, own, partial);
            ReadyPose stood = ReadyPose.of(shown.stance(), ReadyPose.look(yaw, own ? pitch : pitch * 0.4F), yaw, right);
            RipRenderer.draw(frame, wielder, tear, right, post, stood, own ? OWN_SIZE : SIZE, own, presence, shown.age + partial, partial);
            return true;
        }
        ClientRend.Press press = ClientRend.pressing(wielder.getId());
        if (press != null && shown.stance() == HandStance.REND && shown.blow(side) == null && state != State.BUSY && state != State.BROKEN) {
            float yaw = shown.yaw(partial);
            float pitch = shown.pitch(partial);
            Vec3 post = post(minecraft, wielder, wielder.getPosition(partial), yaw, pitch, right, own, partial);
            ReadyPose stood = ReadyPose.of(shown.stance(), ReadyPose.look(yaw, own ? pitch : pitch * 0.4F), yaw, right);
            SqueezeRenderer.draw(frame, wielder, press, right, post, stood, own ? OWN_SIZE : SIZE, own, presence, shown.age + partial, partial);
            return true;
        }
        if (state != State.BUSY && (ClientSouls.pull(wielder.getId(), side) != null || ClientSpirits.drawing(wielder.getId(), partial) >= 0.0F)) {
            float yaw = shown.yaw(partial);
            float pitch = shown.pitch(partial);
            Vec3 post = post(minecraft, wielder, wielder.getPosition(partial), yaw, pitch, right, own, partial);
            ReadyPose stood = ReadyPose.of(shown.stance(), ReadyPose.look(yaw, own ? pitch : pitch * 0.4F), yaw, right);
            return ReapHandsRenderer.draw(frame, wielder, right, post, stood, own ? OWN_SIZE : SIZE, own, presence, shown.age + partial, partial);
        }
        if (state != State.BROKEN && ClientResound.act(wielder.getId(), side) != null) {
            float yaw = shown.yaw(partial);
            float pitch = shown.pitch(partial);
            Vec3 post = post(minecraft, wielder, wielder.getPosition(partial), yaw, pitch, right, own, partial);
            ReadyPose stood = ReadyPose.of(shown.stance(), ReadyPose.look(yaw, own ? pitch : pitch * 0.4F), yaw, right);
            return ResoundHandsRenderer.draw(frame, wielder, right, post, stood, own ? OWN_SIZE : SIZE, own, presence, shown.age + partial, partial);
        }
        if (shown.stance() == HandStance.SWORDHAND && state != State.BUSY && state != State.BROKEN && shown.blow(side) == null) {
            float yaw = shown.yaw(partial);
            float pitch = shown.pitch(partial);
            Vec3 post = post(minecraft, wielder, wielder.getPosition(partial), yaw, pitch, right, own, partial);
            ReadyPose stood = ReadyPose.of(shown.stance(), ReadyPose.look(yaw, own ? pitch : pitch * 0.4F), yaw, right);
            if (SwordhandRenderer.draw(frame, minecraft, wielder, right, post, stood, own ? OWN_SIZE : SIZE, own, presence, shown.age + partial, partial)) {
                return true;
            }
        }
        if (shown.stance() == HandStance.PUPPETEER && state != State.BUSY && state != State.BROKEN && shown.blow(side) == null) {
            float yaw = shown.yaw(partial);
            float pitch = shown.pitch(partial);
            Vec3 post = post(minecraft, wielder, wielder.getPosition(partial), yaw, pitch, right, own, partial);
            ReadyPose stood = ReadyPose.of(shown.stance(), ReadyPose.look(yaw, own ? pitch : pitch * 0.4F), yaw, right);
            PuppetHandsRenderer.draw(frame, wielder, right, post, stood, own ? OWN_SIZE : SIZE, own, presence, shown.age + partial, partial);
            return true;
        }
        Reach reach = shown.reach(side);
        float out = reach == null ? REACH_TICKS : reach.age + partial;
        float alpha = presence * seen(shown.payload.pair().hand(side), state, reach == null ? REACH_TICKS : out, now + partial);
        if (alpha <= 0.01F) {
            return false;
        }
        float yaw = shown.yaw(partial);
        float pitch = shown.pitch(partial);
        Vec3 feet = wielder.getPosition(partial);
        Vec3 look = own ? ReadyPose.look(yaw, pitch) : ReadyPose.look(yaw, pitch * 0.4F);
        Vec3 at = post(minecraft, wielder, feet, yaw, pitch, right, own, partial);
        at = at.add(0.0D, Mth.sin((shown.age + partial) * 0.09F + (right ? 0.0F : 1.7F)) * 0.025D, 0.0D);
        ReadyPose pose = ReadyPose.of(shown.stance(), look, yaw, right);
        ClientReadyHands.Blow blow = shown.blow(side);
        if (blow != null) {
            StrikeRenderer.draw(frame, minecraft, wielder, blow, right, at, pose, own ? OWN_SIZE : SIZE, presence, shown.age + partial, partial);
            return true;
        }
        Vec3 palm = pose.palm();
        float curl = pose.curl();
        Entity held = shown.held(side) < 0 ? null : minecraft.level.getEntity(shown.held(side));
        // The client's copy of a shot takes a moment to arrive in the palm: the hand does not run out to it.
        if (held != null && held.distanceToSqr(wielder) > HELD_NEAR_SQR) {
            held = null;
        }
        if (held != null) {
            at = held.getPosition(partial).add(0.0D, held.getBbHeight() * 0.5D, 0.0D);
            palm = ReadyPose.right(yaw).scale(right ? -1.0D : 1.0D);
            at = at.subtract(palm.scale(0.12D));
            curl = 0.72F;
        }
        // A hand that has caught something is where that is.
        if (reach != null && held == null) {
            float far = far(out);
            Vec3 middle = feet.add(0.0D, wielder.getBbHeight() * 0.5D, 0.0D);
            Vec3 toward = reach.at.subtract(middle).normalize();
            Vec3 met = reach.at.add(ReadyPose.right(yaw).scale((right ? 1.0D : -1.0D) * beside(reach.answer, out)));
            at = at.lerp(met, far);
            palm = palm.lerp(toward, far).normalize();
            curl = Mth.lerp(far, curl, reach.answer == Answer.CATCH ? 0.6F : 0.04F);
        }
        if (minecraft.level.getBlockState(BlockPos.containing(at)).isSuffocating(minecraft.level, BlockPos.containing(at))) {
            alpha *= BURIED_ALPHA;
        }
        GhostHandRenderer.draw(frame, at, palm, pose.fingers(), own ? OWN_SIZE : SIZE, curl, right, alpha, shown.age + partial);
        return true;
    }

    /** How much of a hand there is to see. */
    private static float seen(HandPair.Hand hand, State state, float out, float now) {
        return switch (state) {
            case BUSY -> 0.0F;
            case BROKEN -> out >= SHATTER_TICKS ? 0.0F : 1.0F - out / SHATTER_TICKS * 0.4F;
            case RESTING -> out < REACH_TICKS ? 1.0F : RESTING_ALPHA;
            case READY -> hand.broken() ? Mth.clamp((now - hand.until()) / MEND_TICKS, 0.0F, 1.0F) : 1.0F;
        };
    }

    /** 0 at the post, 1 at what is met. */
    private static float far(float out) {
        if (out < OUT_TICKS) {
            float t = out / OUT_TICKS;
            return t * (2.0F - t);
        }
        return out < BACK_FROM ? 1.0F : Math.max(0.0F, 1.0F - (out - BACK_FROM) / (REACH_TICKS - BACK_FROM));
    }

    /** How far to its own side of what is met a hand is: two do not stand in each other, and a flick swipes across. */
    private static double beside(Answer answer, float out) {
        return switch (answer) {
            case BRACE -> 0.34D;
            case FLICK -> FLICK_SWIPE * (Mth.clamp(out / BACK_FROM, 0.0F, 1.0F) - 0.4D);
            default -> 0.0D;
        };
    }

    private static Vec3 post(Minecraft minecraft, Entity wielder, Vec3 feet, float yaw, float pitch, boolean right, boolean own, float partial) {
        Vec3 from = own ? wielder.getEyePosition(partial) : ReadyPose.shoulder(feet, wielder.getBbHeight(), yaw, right);
        Vec3 post = own ? ReadyPose.ownPost(from, yaw, pitch, right) : ReadyPose.post(feet, wielder.getBbHeight(), yaw, right);
        HitResult hit = minecraft.level.clip(new ClipContext(from, post, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder));
        return hit.getType() == HitResult.Type.MISS ? post : ReadyPose.pulledIn(from, post, hit.getLocation().distanceTo(from));
    }
}

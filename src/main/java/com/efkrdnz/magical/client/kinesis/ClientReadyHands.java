package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.GuardRule.Answer;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.Strike;
import com.efkrdnz.magical.magic.sword.FrameEase;
import com.efkrdnz.magical.network.HandAnswerPayload;
import com.efkrdnz.magical.network.HandStrikePayload;
import com.efkrdnz.magical.network.ReadyHandsPayload;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** The ready hands of every wielder this client has been told of, and the clocks of its own player's. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientReadyHands {
    private static final float FADE_TICKS = 8.0F;
    /** Told once a second while the hands are out. */
    private static final int LOST_TICKS = 60;

    /** A hand gone out to meet something. */
    static final class Reach {
        final Answer answer;
        final Vec3 at;
        int age;

        Reach(Answer answer, Vec3 at) {
            this.answer = answer;
            this.at = at;
        }
    }

    /** A hand in the middle of a blow. */
    static final class Blow {
        final Strike strike;
        final int rung;
        final float size;
        final int total;
        int age;

        Blow(HandStrikePayload payload, Strike strike) {
            this.strike = strike;
            this.rung = payload.rung();
            this.size = payload.size();
            this.total = payload.ticks();
        }
    }

    static final class Shown {
        ReadyHandsPayload payload;
        private float presence;
        private float lastPresence;
        private float yaw;
        private float lastYaw;
        private float pitch;
        private float lastPitch;
        private boolean framed;
        private int quiet;
        int age;
        private Reach left;
        private Reach right;
        private Blow leftBlow;
        private Blow rightBlow;

        Blow blow(int side) {
            return side == HandPair.LEFT ? leftBlow : rightBlow;
        }

        /** The hands that are striking. */
        int striking() {
            return (leftBlow == null ? 0 : HandPair.LEFT) | (rightBlow == null ? 0 : HandPair.RIGHT);
        }

        HandStance stance() {
            HandStance stance = HandStance.byOrdinal(payload.stance());
            return stance == null ? HandStance.GUARD : stance;
        }

        /** The mode of the stance, or null for a stance of one. */
        com.efkrdnz.magical.magic.kinesis.StanceMode mode() {
            return com.efkrdnz.magical.magic.kinesis.StanceMode.byOrdinal(payload.mode());
        }

        Reach reach(int side) {
            return side == HandPair.LEFT ? left : right;
        }

        int held(int side) {
            return side == HandPair.LEFT ? payload.leftHeld() : payload.rightHeld();
        }

        float presence(float partial) {
            return Mth.lerp(partial, lastPresence, presence);
        }

        float yaw(float partial) {
            return FrameEase.lerpAngle(lastYaw, yaw, partial);
        }

        float pitch(float partial) {
            return Mth.lerp(partial, lastPitch, pitch);
        }

        private void meet(int hands, Reach reach) {
            if ((hands & HandPair.LEFT) != 0) {
                left = new Reach(reach.answer, reach.at);
            }
            if ((hands & HandPair.RIGHT) != 0) {
                right = new Reach(reach.answer, reach.at);
            }
        }

        private void strike(HandStrikePayload payload) {
            Strike strike = Strike.byOrdinal(payload.strike());
            if ((payload.hands() & HandPair.LEFT) != 0) {
                leftBlow = strike == Strike.NONE ? null : new Blow(payload, strike);
            }
            if ((payload.hands() & HandPair.RIGHT) != 0) {
                rightBlow = strike == Strike.NONE ? null : new Blow(payload, strike);
            }
        }

        private static Blow older(Blow blow) {
            return blow == null || ++blow.age >= blow.total ? null : blow;
        }

        private void tick(Entity wielder) {
            age++;
            lastPresence = presence;
            presence = Mth.clamp(presence + (payload.out() ? 1.0F : -1.0F) / FADE_TICKS, 0.0F, 1.0F);
            lastYaw = framed ? yaw : wielder.getViewYRot(1.0F);
            lastPitch = framed ? pitch : wielder.getViewXRot(1.0F);
            yaw = framed ? FrameEase.approachAngle(yaw, wielder.getViewYRot(1.0F), ReadyPose.LAG, 1.0D) : lastYaw;
            pitch = framed ? (float) FrameEase.approach(pitch, wielder.getViewXRot(1.0F), ReadyPose.LAG, 1.0D) : lastPitch;
            framed = true;
            left = older(left);
            right = older(right);
            leftBlow = older(leftBlow);
            rightBlow = older(rightBlow);
        }

        private static Reach older(Reach reach) {
            return reach == null || ++reach.age > ReadyHandsRenderer.REACH_TICKS ? null : reach;
        }
    }

    private static final Map<Integer, Shown> HANDS = new HashMap<>();

    private ClientReadyHands() {}

    public static void receive(ReadyHandsPayload payload) {
        Shown shown = HANDS.computeIfAbsent(payload.wielder(), id -> new Shown());
        shown.payload = payload;
        shown.quiet = 0;
    }

    public static void receive(HandAnswerPayload payload) {
        Shown shown = HANDS.get(payload.wielder());
        if (shown != null) {
            shown.meet(payload.hands(), new Reach(Answer.byOrdinal(payload.answer()), payload.at()));
        }
    }

    public static void receive(HandStrikePayload payload) {
        Shown shown = HANDS.get(payload.wielder());
        if (shown != null) {
            shown.strike(payload);
        }
    }

    /** Whether they have their hands called out, whatever those are at. */
    public static boolean isOut(int wielder) {
        Shown shown = HANDS.get(wielder);
        return shown != null && shown.payload.out();
    }

    /** Null for one nothing has been said of. */
    static Shown of(int wielder) {
        return HANDS.get(wielder);
    }

    static Collection<Shown> all() {
        return HANDS.values();
    }

    /** How the hands of the player at this screen stand, or null when nothing has been said of them. */
    static Shown own() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == null ? null : HANDS.get(minecraft.player.getId());
    }

    /** The button on this side throws back what that palm holds: only with nothing in the main hand. */
    static boolean throwable(boolean left) {
        Minecraft minecraft = Minecraft.getInstance();
        Shown own = own();
        return own != null && own.payload.out() && minecraft.screen == null && minecraft.player.getMainHandItem().isEmpty()
                && own.held(left ? HandPair.LEFT : HandPair.RIGHT) >= 0;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            HANDS.clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        HANDS.values().removeIf(shown -> tick(minecraft.level, shown));
    }

    private static boolean tick(ClientLevel level, Shown shown) {
        Entity wielder = level.getEntity(shown.payload.wielder());
        shown.quiet++;
        if (wielder == null) {
            return shown.quiet > LOST_TICKS;
        }
        shown.tick(wielder);
        boolean lost = shown.payload.out() && shown.quiet > LOST_TICKS;
        return lost || !shown.payload.out() && shown.presence <= 0.0F && shown.payload.pair().whole(level.getGameTime());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        HANDS.clear();
    }
}

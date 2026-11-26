package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.kinesis.finish.ClientFinishers;
import com.efkrdnz.magical.magic.kinesis.KinesisHold;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.Phase;
import com.efkrdnz.magical.network.KinesisHandPayload;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Every Telekinesis hand this client can see, by its wielder. The server says what is held and what
 * the hand is doing; where that is on screen is read off the bodies themselves, and a hand that ends
 * opens and fades where it last was rather than flying off after what it threw.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientKinesisHands {
    /** A hand the server has gone quiet about is over: no hand lives without being told of. */
    private static final int LOST_TICKS = 40;
    static final int FORM_TICKS = 6;
    /** Empty hands are not shown until the key has been down longer than a tap. */
    static final int TAP_TICKS = 6;
    static final int FADE_TICKS = 8;

    /** One place a hand is: what it holds there, and how big that is. */
    record Place(Vec3 centre, double width, double height, int entityId) {
        Place at(Vec3 moved) {
            return new Place(moved, width, height, entityId);
        }
    }

    static final class Shown {
        KinesisHandPayload payload;
        int age;
        int phaseAge;
        int quiet;
        int fading = -1;
        Vec3 mass = Vec3.ZERO;
        Vec3 lastMass = Vec3.ZERO;
        List<Place> places = List.of();
        /** What a Rend Hold is pushing through; null when it is not. */
        PushRenderer.Push push;

        Phase phase() {
            return Phase.values()[Mth.clamp(payload.phase(), 0, Phase.values().length - 1)];
        }

        KinesisHold hold() {
            KinesisHold hold = KinesisHold.byOrdinal(payload.hold());
            return hold == null ? KinesisHold.CAST : hold;
        }

        boolean isPushing() {
            return phase() == Phase.STOW || phase() == Phase.FOLD;
        }

        /** 0 as it forms and when it has faded, 1 while it holds. */
        float presence(float partial) {
            float since = phase() == Phase.AIR ? age - TAP_TICKS : age;
            float formed = Mth.clamp((since + partial) / FORM_TICKS, 0.0F, 1.0F);
            return fading < 0 ? formed : formed * Math.max(0.0F, 1.0F - (fading + partial) / FADE_TICKS);
        }
    }

    private static final Map<Integer, Shown> HANDS = new HashMap<>();

    private ClientKinesisHands() {}

    public static void receive(KinesisHandPayload payload) {
        Shown shown = HANDS.get(payload.caster());
        if (payload.phase() == Phase.END.ordinal()) {
            if (shown != null && shown.fading < 0) {
                shown.fading = 0;
            }
            return;
        }
        if (shown == null || shown.fading >= 0) {
            shown = new Shown();
            shown.mass = payload.mass();
            shown.lastMass = payload.mass();
            HANDS.put(payload.caster(), shown);
        }
        boolean wasPushing = shown.payload != null && shown.isPushing();
        shown.payload = payload;
        if (!shown.isPushing()) {
            shown.push = null;
        } else if (!wasPushing) {
            shown.push = push(shown);
        }
        shown.phaseAge = payload.phaseAge();
        shown.quiet = 0;
    }

    private static PushRenderer.Push push(Shown shown) {
        ClientLevel level = Minecraft.getInstance().level;
        Entity wielder = level == null ? null : level.getEntity(shown.payload.caster());
        if (wielder == null || shown.places.isEmpty()) {
            return null;
        }
        Vec3 sum = Vec3.ZERO;
        for (Place place : shown.places) {
            sum = sum.add(place.centre());
        }
        Vec3 middle = sum.scale(1.0D / shown.places.size());
        double half = 0.3D;
        for (Place place : shown.places) {
            half = Math.max(half, place.centre().distanceTo(middle) + Math.max(place.width(), place.height()) * 0.5D);
        }
        return new PushRenderer.Push(middle, wielder.getViewVector(1.0F), half);
    }

    /** The hand of this wielder; null for none. */
    static Shown of(int wielder) {
        return HANDS.get(wielder);
    }

    /** Which of a wielder's two hands are at work ({@code HandPair} mask); a key that may yet be a tap is not work. */
    static int busy(int wielder) {
        Shown shown = HANDS.get(wielder);
        int holding = shown == null || shown.fading >= 0 || shown.phase() == Phase.AIR && shown.age <= TAP_TICKS ? 0 : shown.payload.hands();
        return holding | ClientFinishers.busy(wielder);
    }

    static Collection<Shown> all() {
        return HANDS.values();
    }

    /** The hand of the player at this screen, while it is up; null otherwise. */
    static Shown own() {
        Minecraft minecraft = Minecraft.getInstance();
        Shown shown = minecraft.player == null ? null : HANDS.get(minecraft.player.getId());
        return shown == null || shown.fading >= 0 ? null : shown;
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
        shown.age++;
        shown.phaseAge++;
        if (shown.fading >= 0) {
            return ++shown.fading > FADE_TICKS;
        }
        if (++shown.quiet > LOST_TICKS || level.getEntity(shown.payload.caster()) == null) {
            shown.fading = 0;
            return false;
        }
        shown.lastMass = shown.mass;
        shown.mass = shown.mass.lerp(shown.payload.mass(), 0.5D);
        if (!shown.isPushing()) {
            shown.places = places(level, shown);
        }
        return false;
    }

    private static List<Place> places(ClientLevel level, Shown shown) {
        List<Place> places = new ArrayList<>();
        for (int id : shown.payload.held()) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                AABB box = entity.getBoundingBox();
                places.add(new Place(box.getCenter(), entity.getBbWidth(), entity.getBbHeight(), id));
            }
        }
        if (shown.payload.massRadius() > 0.0F) {
            double across = shown.payload.massRadius() * 2.0D;
            places.add(new Place(shown.mass, across, across, -1));
        }
        return places;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        HANDS.clear();
    }
}

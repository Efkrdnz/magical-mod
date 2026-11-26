package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.hud.MagicalClientConfig;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.finish.Anatomy;
import com.efkrdnz.magical.magic.kinesis.finish.FinishPlace;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher;
import com.efkrdnz.magical.magic.kinesis.finish.Grip;
import com.efkrdnz.magical.magic.kinesis.finish.Hedgehog;
import com.efkrdnz.magical.magic.kinesis.finish.Skewer;
import com.efkrdnz.magical.magic.kinesis.steel.HostPose;
import com.efkrdnz.magical.network.FinisherEndPayload;
import com.efkrdnz.magical.network.FinisherPayload;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.slf4j.Logger;

/** Every finisher this client has been told of, what is left of those that are over, and the bodies not to draw. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientFinishers {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** More pieces than this on the ground and the oldest go. */
    private static final int DEBRIS_LIMIT = 160;
    /** Under one slam, more than this many fall over like anything else. */
    private static final int FLAT_LIMIT = 12;
    /** Degrees. */
    private static final float KICK = 2.2F;
    /** Blocks a skewer's blade is drawn out past the farthest body on it. */
    private static final double REACH_PAST = 0.55D;

    private static final List<FinishScene> SCENES = new ArrayList<>();
    private static final List<Debris> DEBRIS = new ArrayList<>();
    /** By entity id; the entity itself too, because a player who comes back has the same id. */
    private static final Map<Integer, Entity> HIDDEN = new HashMap<>();
    private static final Map<Integer, Finisher> LAST = new HashMap<>();

    private static ClientLevel shownIn;
    private static float kick;
    private static float lastKick;

    private ClientFinishers() {}

    /** The death in this player's own hands. */
    static void kick(int wielder) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getId() == wielder && !MagicalClientConfig.REDUCED_MOTION.get()) {
            kick = KICK;
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float now = Mth.lerp((float) event.getPartialTick(), lastKick, kick);
        if (now != 0.0F) {
            event.setPitch(event.getPitch() - now);
            event.setRoll(event.getRoll() + now * 0.6F);
        }
    }

    public static void receive(FinisherPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        Grip grip = Grip.byOrdinal(payload.grip());
        if (grip.isShown() && SCENES.size() >= FLAT_LIMIT) {
            return;
        }
        List<Cast> cast = new ArrayList<>();
        for (FinisherPayload.Body body : payload.bodies()) {
            if (minecraft.level.getEntity(body.victim()) instanceof LivingEntity victim && victim != minecraft.getCameraEntity()) {
                read(body, victim, cast);
            }
        }
        if (cast.isEmpty()) {
            return;
        }
        try {
            begin(minecraft.level, payload, cast, grip);
        } catch (RuntimeException | LinkageError failed) {
            LOGGER.warn("A finisher could not be shown on {}", cast.getFirst().victim.getType(), failed);
        }
    }

    /** One body of a finisher, as it was read. */
    private record Cast(FinisherPayload.Body body, LivingEntity victim, CorpseMesh corpse) {}

    private static void read(FinisherPayload.Body body, LivingEntity victim, List<Cast> cast) {
        try {
            cast.add(new Cast(body, victim, CorpseReader.read(victim, 1.0F)));
        } catch (RuntimeException | LinkageError failed) {
            // A model nobody thought of is a death without a show, not a lost connection.
            LOGGER.warn("A finisher could not be shown on {}", victim.getType(), failed);
        }
    }

    private static void begin(ClientLevel level, FinisherPayload payload, List<Cast> cast, Grip grip) {
        for (FinishScene scene : SCENES) {
            if (!grip.isShown() && scene.wielder() == payload.wielder()) {
                scene.letGo();
            }
        }
        List<Anatomy> bodies = cast.stream().map(one -> one.corpse.anatomy).toList();
        Finisher finisher = Finisher.pick(grip, bodies, payload.seed(), LAST.get(payload.wielder()));
        FinishGroup group = new FinishGroup(level, payload.wielder(), payload.hands(), grip, finisher, bodies,
                cast.stream().map(one -> new FinishPlace.Spot(one.body.angle(), one.body.distance())).toList());
        // All of them or none: each is staged for as many as there are.
        List<FinishScene> scenes = new ArrayList<>();
        for (int i = 0; i < cast.size(); i++) {
            Cast one = cast.get(i);
            scenes.add(new FinishScene(group, i, one.body, one.victim, one.corpse, level));
        }
        SCENES.addAll(scenes);
        for (Cast one : cast) {
            // Nothing was recorded of one that draws nothing a finisher can draw: leave it be drawn.
            if (!one.corpse.faces.isEmpty()) {
                HIDDEN.put(one.victim.getId(), one.victim);
            }
        }
        if (!grip.isShown()) {
            LAST.put(payload.wielder(), finisher);
        }
    }

    public static void receive(FinisherEndPayload payload) {
        Iterator<FinishScene> scenes = SCENES.iterator();
        while (scenes.hasNext()) {
            FinishScene scene = scenes.next();
            if (scene.victim() != payload.victim() || scene.isDead()) {
                continue;
            }
            if (payload.spared()) {
                HIDDEN.remove(payload.victim());
                scene.leave(DEBRIS);
                scenes.remove();
            } else {
                scene.end();
            }
        }
    }

    /** Not drawn: its finisher has drawn it, and it is not to be seen falling over whole. */
    public static boolean hides(Entity entity) {
        return !HIDDEN.isEmpty() && HIDDEN.get(entity.getId()) == entity;
    }

    /** The hands of a wielder that are at a finisher ({@code HandPair} mask). */
    public static int busy(int wielder) {
        int busy = 0;
        for (FinishScene scene : SCENES) {
            if (scene.wielder() == wielder) {
                busy |= scene.hands();
            }
        }
        return busy;
    }

    /** A finisher that is done with swords: {@code ticks} into it, and when two cuts of it are made. */
    public record Steel(Finisher finisher, double ticks, double first, double second) {}

    /** What the swords of a wielder's own hands are at; null for nothing. */
    public static Steel steel(int wielder, float partial) {
        for (FinishScene scene : SCENES) {
            FinishGroup group = scene.group();
            if (group.wielder == wielder && (group.grip == Grip.EDGE || group.grip == Grip.EDGES || group.grip == Grip.POINT) && !scene.isLetGo()) {
                return new Steel(group.finisher, scene.ticks(partial), scene.beat(0), scene.beat(1));
            }
        }
        return null;
    }

    /** The sword a thrust of theirs has bodies on: its grip, the way its blade goes, and the way its edge is turned. */
    public record Skewered(Vec3 grip, Vec3 blade, Vec3 edge, double reach) {}

    /** Null for none: from the nearest of them, since the blade is the same through all of them. */
    public static Skewered skewered(int wielder, float partial) {
        double reach = 0.0D;
        Vec3[] found = null;
        FinishScene first = null;
        for (FinishScene scene : SCENES) {
            if (scene.wielder() != wielder) {
                continue;
            }
            Vec3[] blade = scene.blade(partial);
            if (blade == null) {
                continue;
            }
            // Out past the farthest of them, so that it is seen to go through every one.
            reach = Math.max(reach, scene.stood(partial).subtract(blade[0]).dot(blade[1].normalize()) + REACH_PAST);
            if (scene.at() == 0) {
                found = blade;
                first = scene;
            }
        }
        if (found == null) {
            return null;
        }
        Vec3 way = found[1].normalize();
        Vec3 square = way.cross(new Vec3(0.0D, 1.0D, 0.0D));
        Vec3 edge = square.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : square.normalize();
        double turned = Skewer.turned(first.ticks(partial), (first.group().hands & HandPair.RIGHT) != 0 ? 1 : -1);
        // The edge turns with the twist: Rodrigues about the blade.
        Vec3 twisted = edge.scale(Math.cos(turned)).add(way.cross(edge).scale(Math.sin(turned))).add(way.scale(way.dot(edge) * (1.0D - Math.cos(turned))));
        return new Skewered(found[0], way, twisted, reach);
    }

    /** Whether the swords of a Host of theirs are in somebody. */
    public static boolean isHosting(int wielder) {
        return SCENES.stream().anyMatch(scene -> scene.wielder() == wielder && scene.pins() > 0);
    }

    /** A sword in somebody, and where it would stand: null for one that is of no Host any more. */
    public record Pinned(ItemStack stack, Hedgehog.Pin pin, HostPose stands, double length, double reach) {}

    public static List<Pinned> pinned(float partial) {
        List<Pinned> all = new ArrayList<>();
        for (FinishScene scene : SCENES) {
            for (int i = 0; i < scene.pins(); i++) {
                all.add(new Pinned(scene.group().sword(scene.at(), i), scene.pin(i, partial), scene.group().stands(scene.at(), i, partial), scene.group().swordLength(), scene.reach()));
            }
        }
        return all;
    }

    static List<FinishScene> scenes() {
        return SCENES;
    }

    static List<Debris> debris() {
        return DEBRIS;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != shownIn) {
            // The end of one left behind in another world is never heard of.
            shownIn = minecraft.level;
            clear();
        }
        if (minecraft.level == null) {
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        lastKick = kick;
        kick = Math.abs(kick) < 0.05F ? 0.0F : kick * -0.45F;
        List<Debris> born = new ArrayList<>();
        for (Debris piece : DEBRIS) {
            born.addAll(piece.tick(minecraft.level));
        }
        SCENES.forEach(FinishScene::follow);
        SCENES.forEach(scene -> scene.tick(minecraft.level, born));
        SCENES.removeIf(FinishScene::isOver);
        DEBRIS.removeIf(Debris::isOver);
        DEBRIS.addAll(born);
        if (DEBRIS.size() > DEBRIS_LIMIT) {
            DEBRIS.subList(0, DEBRIS.size() - DEBRIS_LIMIT).clear();
        }
        HIDDEN.values().removeIf(ClientFinishers::isDone);
    }

    private static boolean isDone(Entity entity) {
        return SCENES.stream().noneMatch(scene -> scene.victim() == entity.getId())
                && (entity.isRemoved() || !(entity instanceof LivingEntity living) || !living.isDeadOrDying());
    }

    private static void clear() {
        SCENES.clear();
        DEBRIS.clear();
        HIDDEN.clear();
        LAST.clear();
        kick = 0.0F;
        lastKick = 0.0F;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }
}

package com.efkrdnz.magical.client.rend;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.entity.rend.TearEntity.State;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.rend.SqueezePose;
import com.efkrdnz.magical.magic.physics.SpaceDomains;
import com.efkrdnz.magical.network.RendFistPayload;
import com.efkrdnz.magical.network.RendSnapPayload;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What a client knows of the hands of Space beyond what stands in the world: fists out of cracks, and whose hands are in an opening. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientRend {
    /** Ticks a fist is out of a crack. */
    public static final int FIST_TICKS = 11;
    /** Ticks hands are on their way back from an opening they have let go of. */
    public static final int HOMING_TICKS = 12;

    /** A fist out of a crack it did not go into. */
    public static final class Fist {
        public final RendFistPayload payload;
        public int age;

        private Fist(RendFistPayload payload) {
            this.payload = payload;
        }
    }

    /** A domain being drawn in or let out: what its wielder's hands and its wall are doing about it. */
    public static final class Press {
        public final SpaceSubspaceEntity domain;
        /** The axis the two hands press along: their wielder's right. */
        public final Vec3 axis;
        /** -1 in, 1 out. */
        public int way;
        /** Ticks since the hands came to it, and since the last notch. */
        public int in;
        public int since;

        private Press(SpaceSubspaceEntity domain, Vec3 axis) {
            this.domain = domain;
            this.axis = axis;
        }

        /** How much of the room it was raised with it has. */
        public double open(float partial) {
            return domain.raised() <= 0.0F ? 1.0D : domain.shownRadius(partial) / domain.raised();
        }
    }

    private static final Map<Integer, Float> RADII = new HashMap<>();
    private static final Map<Integer, Press> PRESSES = new HashMap<>();
    private static final List<Fist> FISTS = new ArrayList<>();
    private static List<TearEntity> tears = List.of();
    private static ClientLevel seen;

    private ClientRend() {}

    public static void receive(RendSnapPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        for (RendSnapPayload.Snap snap : payload.snaps()) {
            Entity entity = level.getEntity(snap.entity());
            if (entity != null && !entity.isControlledByLocalInstance()) {
                entity.cancelLerp();
                entity.moveTo(snap.at(), entity.getYRot(), entity.getXRot());
            }
        }
    }

    public static void receive(RendFistPayload payload) {
        FISTS.add(new Fist(payload));
    }

    public static List<Fist> fists() {
        return FISTS;
    }

    public static List<TearEntity> tears() {
        return tears;
    }

    /** The opening this wielder's hands are in, on or just off; null when they are at their posts. */
    public static TearEntity handsOn(int wielder) {
        TearEntity best = null;
        for (TearEntity tear : tears) {
            if (tear.ownerId() != wielder || tear.isRemoved()) {
                continue;
            }
            boolean isOn = switch (tear.state()) {
                case RIPPING -> true;
                case SHUTTING -> tear.stateAge(0.0F) < TearEntity.SHUTTING_TICKS;
                default -> tear.cameFrom() == State.RIPPING && tear.stateAge(0.0F) < HOMING_TICKS;
            };
            if (isOn && (best == null || tear.state() == State.RIPPING || tear.stateAge(0.0F) < best.stateAge(0.0F) && best.state() != State.RIPPING)) {
                best = tear;
            }
        }
        return best;
    }

    public static Collection<Press> presses() {
        return PRESSES.values();
    }

    /** What this wielder is doing to a domain of theirs; null for nothing. */
    public static Press pressing(int wielder) {
        for (Press press : PRESSES.values()) {
            if (press.domain.ownerId() == wielder) {
                return press;
            }
        }
        return null;
    }

    /** Nothing is sent of a notch: the wall of it is synced, and it only ever moves by one. */
    private static void watchWalls(ClientLevel level) {
        List<SpaceSubspaceEntity> domains = SpaceDomains.in(level);
        RADII.keySet().removeIf(id -> domains.stream().noneMatch(domain -> domain.getId() == id));
        for (SpaceSubspaceEntity domain : domains) {
            Float was = RADII.put(domain.getId(), domain.radius());
            // The first tick it is here its radius is still arriving.
            if (was == null || Math.abs(was - domain.radius()) < 0.01F || domain.tickCount < 5) {
                continue;
            }
            Entity wielder = level.getEntity(domain.ownerId());
            Press press = PRESSES.computeIfAbsent(domain.getId(), id -> new Press(domain,
                    wielder == null ? new Vec3(1.0D, 0.0D, 0.0D) : ReadyPose.right(wielder.getYRot())));
            press.way = domain.radius() < was ? -1 : 1;
            press.since = 0;
        }
        PRESSES.values().removeIf(press -> {
            press.in++;
            return ++press.since > SqueezePose.TICKS || press.domain.isRemoved();
        });
    }

    /** The player at this screen has their hands in the air. */
    public static boolean ripping() {
        Minecraft minecraft = Minecraft.getInstance();
        TearEntity tear = minecraft.player == null ? null : handsOn(minecraft.player.getId());
        return tear != null && tear.state() == State.RIPPING;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != seen) {
            seen = level;
            FISTS.clear();
            PRESSES.clear();
            RADII.clear();
        }
        if (level == null) {
            tears = List.of();
            return;
        }
        watchWalls(level);
        FISTS.removeIf(fist -> ++fist.age > FIST_TICKS);
        List<TearEntity> found = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof TearEntity tear) {
                found.add(tear);
            }
        }
        tears = List.copyOf(found);
    }
}

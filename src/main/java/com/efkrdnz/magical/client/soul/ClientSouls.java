package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.ClientStatusState;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity.State;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.soul.PullPose;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.network.SpareClawPayload;
import com.efkrdnz.magical.network.SpareHandsPayload;
import com.efkrdnz.magical.network.VowHandPayload;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** What a client knows of the hands of Soul: which are in somebody, which have just let go, and the ones that are to spare. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientSouls {
    /** Ticks of a spare hand's going for somebody, and of one at the other end of a vow. */
    public static final int CLAW_TICKS = 10;
    public static final int VOW_TICKS = 13;
    /** Told every two seconds while there are any. */
    private static final int LOST_TICKS = 100;

    /** One hand at it, until it is home. */
    public static final class Pull {
        private PulledSoulEntity soul;
        /** Ticks since it let go, -1 while it has not. */
        private int letGo = -1;
        private Vec3 from = Vec3.ZERO;

        public PulledSoulEntity soul() {
            return soul;
        }

        public boolean hasLetGo() {
            return letGo >= 0;
        }

        public float letGo(float partial) {
            return letGo + partial;
        }

        /** Where it let go. */
        public Vec3 from() {
            return from;
        }
    }

    /** The hands to spare of one wielder. */
    public static final class Spares {
        public int count;
        /** Ticks since the last of them came. */
        public int age;
        private int quiet;
    }

    public static final class Claw {
        public final SpareClawPayload payload;
        public int age;

        private Claw(SpareClawPayload payload) {
            this.payload = payload;
        }
    }

    public static final class Vow {
        public final VowHandPayload payload;
        public int age;

        private Vow(VowHandPayload payload) {
            this.payload = payload;
        }
    }

    private static final Map<Integer, Pull> PULLS = new HashMap<>();
    private static final Map<Integer, Spares> SPARES = new HashMap<>();
    private static final List<Claw> CLAWS = new ArrayList<>();
    private static final List<Vow> VOWS = new ArrayList<>();
    private static Set<Integer> emptied = Set.of();
    private static ClientLevel seen;

    private ClientSouls() {}

    // ---- what is told ----

    public static void receive(SpareHandsPayload payload) {
        if (payload.count() <= 0) {
            SPARES.remove(payload.wielder());
            return;
        }
        Spares spares = SPARES.computeIfAbsent(payload.wielder(), id -> new Spares());
        if (payload.count() > spares.count) {
            spares.age = 0;
        }
        spares.count = payload.count();
        spares.quiet = 0;
    }

    public static void receive(SpareClawPayload payload) {
        CLAWS.add(new Claw(payload));
    }

    public static void receive(VowHandPayload payload) {
        VOWS.add(new Vow(payload));
    }

    // ---- what is asked ----

    /** What this hand has in somebody, or had; null when it is at its post. */
    public static Pull pull(int wielder, int side) {
        return PULLS.get(key(wielder, side));
    }

    public static Map<Integer, Spares> spares() {
        return SPARES;
    }

    /** What this one of a wielder's hands to spare is at; null for nothing. */
    public static Claw claw(int wielder, int hand) {
        for (Claw claw : CLAWS) {
            if (claw.payload.wielder() == wielder && claw.payload.hand() == hand) {
                return claw;
            }
        }
        return null;
    }

    public static Collection<Vow> vows() {
        return VOWS;
    }

    /** Its soul is out of it, as far as can be seen from here. */
    public static boolean isEmptied(int body) {
        return emptied.contains(body);
    }

    /** The player at this screen has a soul in a hand. */
    public static boolean holding() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && (holds(minecraft.player.getId(), HandPair.LEFT) || holds(minecraft.player.getId(), HandPair.RIGHT));
    }

    private static boolean holds(int wielder, int side) {
        Pull pull = pull(wielder, side);
        return pull != null && !pull.hasLetGo() && pull.soul.state() == State.OUT;
    }

    private static int key(int wielder, int side) {
        return wielder << 2 | side;
    }

    // ---- the tick ----

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != seen) {
            seen = minecraft.level;
            PULLS.clear();
            SPARES.clear();
            CLAWS.clear();
            VOWS.clear();
            emptied = Set.of();
        }
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        Set<Integer> out = null;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof PulledSoulEntity soul) {
                out = out == null ? new HashSet<>() : out;
                watch(soul, out);
            }
        }
        emptied = out == null ? Set.of() : out;
        PULLS.values().removeIf(ClientSouls::tick);
        CLAWS.removeIf(claw -> ++claw.age > CLAW_TICKS);
        VOWS.removeIf(vow -> ++vow.age > VOW_TICKS);
        SPARES.values().removeIf(spares -> {
            spares.age++;
            return ++spares.quiet > LOST_TICKS;
        });
    }

    private static void watch(PulledSoulEntity soul, Set<Integer> out) {
        State state = soul.state();
        if (state.isOut() || state == State.RETURNING) {
            out.add(soul.bodyId());
        }
        // Until it is let go of there is a hand on it.
        boolean inHand = state == State.REACHING || state == State.MISSED || state == State.OUT;
        Pull pull = PULLS.get(key(soul.ownerId(), soul.side()));
        if (inHand && !soul.isRemoved() && (pull == null || pull.soul != soul)) {
            Pull begun = new Pull();
            begun.soul = soul;
            PULLS.put(key(soul.ownerId(), soul.side()), begun);
        }
    }

    /** True when it is over. */
    private static boolean tick(Pull pull) {
        PulledSoulEntity soul = pull.soul;
        if (pull.letGo >= 0) {
            return PullPose.isHome(++pull.letGo);
        }
        boolean has = !soul.isRemoved() && (soul.state() == State.REACHING || soul.state() == State.MISSED || soul.state() == State.OUT);
        if (has) {
            return false;
        }
        // One that found nothing is already on its way back by itself.
        boolean missed = soul.state() == State.MISSED;
        pull.letGo = 0;
        pull.from = soul.chest(1.0F);
        return missed;
    }

    // ---- a player nobody is in ----

    private static boolean isEmpty() {
        return ClientStatusState.has(MagicStatus.SOULLESS);
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (isEmpty()) {
            event.getInput().forwardImpulse = 0.0F;
            event.getInput().leftImpulse = 0.0F;
            event.getInput().keyPresses = net.minecraft.world.entity.player.Input.EMPTY;
        }
    }

    /** A button held down goes on mining without asking anybody: it is let up. */
    @SubscribeEvent
    public static void onTickBegin(ClientTickEvent.Pre event) {
        if (isEmpty() || ClientSpirits.isOwnOut()) {
            Minecraft.getInstance().options.keyAttack.setDown(false);
        }
    }

    /** What is out has no arm to show. */
    @SubscribeEvent
    public static void onArm(RenderHandEvent event) {
        if (ClientSpirits.isOwnOut()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onButton(InputEvent.InteractionKeyMappingTriggered event) {
        if (isEmpty() || ClientSpirits.isOwnOut()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }
}

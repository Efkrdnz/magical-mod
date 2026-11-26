package com.efkrdnz.magical.client.puppet;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.kinesis.ReadyHandsRenderer;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.puppet.PuppetAct;
import com.efkrdnz.magical.magic.kinesis.puppet.Strand;
import com.efkrdnz.magical.magic.kinesis.puppet.StrandEnd;
import com.efkrdnz.magical.network.PuppetActPayload;
import com.efkrdnz.magical.network.PuppetWorkPayload;
import com.efkrdnz.magical.network.TiesPayload;
import com.efkrdnz.magical.network.StrandShowPayload;
import com.efkrdnz.magical.network.StrandsPayload;
import com.efkrdnz.magical.network.StrandsPayload.Row;
import com.efkrdnz.magical.network.StrandsPayload.State;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What a client knows of every Puppeteer: their strings, what was done to them, and what each hand is at. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientPuppets {
    static final int HOME = 5;
    static final int CURLS = 16;
    static final int LIGHTS = 10;
    private static final float TAKES = 1.5F;
    private static final int LONG_AGO = 1000;

    /** One string. */
    public static final class Shown {
        Row row;
        int age;
        /** Since it was struck, how hard that was, and since something went through it and where. */
        int plucked = LONG_AGO;
        double hard;
        int lit = LONG_AGO;
        float litAt;
        int hooked;
        boolean isTaut;
        /** Where its end was drawn before it was in anything. */
        private Vec3 was;
        /** Where its end was when it was let go of; null while it is held. */
        Vec3 left;
        int leaving;

        private Shown(Row row) {
            this.row = row;
        }

        public int side() {
            return row.finger() < Strand.FINGERS ? HandPair.LEFT : HandPair.RIGHT;
        }

        public int finger() {
            return row.finger() % Strand.FINGERS;
        }

        boolean isHooked() {
            return left == null && row.state() == State.HOOKED;
        }
    }

    /** What is left of one that was cut. */
    record Cut(int wielder, int side, int finger, StrandEnd end, Vec3 at, int[] age) {}

    /** What a hand is at. */
    public static final class Act {
        public final PuppetAct act;
        public final int finger;
        private int age;

        private Act(PuppetAct act, int finger) {
            this.act = act;
            this.finger = finger;
        }

        public float age(float partial) {
            return age + partial;
        }
    }

    /** One wielder's. */
    private static final class Hands {
        final Map<Integer, Shown> strings = new HashMap<>();
        final Map<Integer, Act> acts = new HashMap<>();
        final Map<Integer, Vec3[]> tips = new HashMap<>();
        /** Ticks the wielder has not been in this level; past GONE their strings are forgotten, since nobody will say they ended. */
        int gone;
    }

    private static final int GONE = 10;
    /** How fast a player who is a puppet is walked on their own client, a tick. */
    private static final double WALKED = 0.2D;

    /** A body somebody works on its strings. */
    public static final class Worked {
        public final int wielder;
        public final int side;
        public int state;
        Vec3 to;
        int age;
        int stateAge;
        int gone;

        private Worked(int wielder, int side) {
            this.wielder = wielder;
            this.side = side;
        }

        public float age(float partial) {
            return age + partial;
        }

        public float stateAge(float partial) {
            return stateAge + partial;
        }
    }

    private static final Map<Integer, Worked> WORKED = new HashMap<>();
    private static final Map<Integer, List<TiesPayload.Row>> TIES = new HashMap<>();

    private static final Map<Integer, Hands> WIELDERS = new HashMap<>();
    private static final List<Cut> CUTS = new ArrayList<>();
    private static ClientLevel level;

    private ClientPuppets() {}

    private static Hands of(int wielder) {
        settle();
        return WIELDERS.computeIfAbsent(wielder, id -> new Hands());
    }

    private static void settle() {
        ClientLevel now = Minecraft.getInstance().level;
        if (now != level) {
            level = now;
            WIELDERS.clear();
            CUTS.clear();
            WORKED.clear();
            TIES.clear();
        }
    }

    // ---- told ----

    public static void receive(StrandsPayload payload) {
        Hands hands = of(payload.wielder());
        Map<Integer, Shown> before = new HashMap<>(hands.strings);
        for (Row row : payload.rows()) {
            Shown shown = before.remove(row.id());
            if (shown == null || shown.left != null) {
                hands.strings.put(row.id(), new Shown(row));
            } else {
                if (row.state() == State.HOOKED && shown.row.state() != State.HOOKED) {
                    shown.was = far(payload.wielder(), shown, 1.0F);
                    shown.hooked = 0;
                    shown.plucked = 0;
                    shown.hard = 0.16D;
                }
                shown.row = row;
            }
        }
        for (Shown gone : before.values()) {
            if (gone.left == null) {
                gone.left = far(payload.wielder(), gone, 1.0F);
            }
        }
    }

    public static void receive(StrandShowPayload payload) {
        Hands hands = of(payload.wielder());
        Shown shown = hands.strings.get(payload.strand());
        if (shown == null || shown.left != null) {
            return;
        }
        switch (payload.kind()) {
            case PLUCKED -> pluck(shown, 0.3D);
            case CUTS -> {
                pluck(shown, 0.12D);
                shown.lit = 0;
                shown.litAt = payload.share();
            }
            case CUT -> {
                hands.strings.remove(payload.strand());
                Vec3 near = tip(payload.wielder(), shown.side(), shown.finger(), 1.0F);
                Vec3 far = far(payload.wielder(), shown, 1.0F);
                CUTS.add(new Cut(payload.wielder(), shown.side(), shown.finger(), shown.row.end(), near.lerp(far, payload.share()), new int[1]));
            }
        }
    }

    private static void pluck(Shown shown, double hard) {
        shown.plucked = 0;
        shown.hard = hard;
    }

    public static void receive(PuppetActPayload payload) {
        Hands hands = of(payload.wielder());
        for (int side : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
            if ((payload.hands() & side) != 0) {
                hands.acts.put(side, new Act(PuppetAct.byOrdinal(payload.act()), payload.finger()));
            }
        }
    }

    public static void receive(PuppetWorkPayload payload) {
        settle();
        if (payload.state() == PuppetWorkPayload.ENDED) {
            WORKED.remove(payload.body());
            return;
        }
        Worked worked = WORKED.computeIfAbsent(payload.body(), id -> new Worked(payload.wielder(), payload.side()));
        if (worked.state != payload.state()) {
            worked.stateAge = 0;
        }
        worked.state = payload.state();
        worked.to = new Vec3(payload.x(), payload.y(), payload.z());
    }

    public static void receive(TiesPayload payload) {
        settle();
        if (payload.rows().isEmpty()) {
            TIES.remove(payload.wielder());
        } else {
            TIES.put(payload.wielder(), payload.rows());
        }
    }

    /** What somebody does to this body by its strings; null for nothing. */
    public static Worked worked(int body) {
        return WORKED.get(body);
    }

    /** Whether a hand of this wielder works a body. */
    public static boolean works(int wielder, int side) {
        return WORKED.values().stream().anyMatch(worked -> worked.wielder == wielder && worked.side == side && worked.state == PuppetWorkPayload.WORKED);
    }

    static Map<Integer, List<TiesPayload.Row>> ties() {
        return TIES;
    }

    /** Whether a body hangs from somebody's string, to kick. */
    static boolean isHung(int body) {
        for (List<TiesPayload.Row> rows : TIES.values()) {
            for (TiesPayload.Row row : rows) {
                if ((row.kind() == TiesPayload.Kind.HANG || row.kind() == TiesPayload.Kind.SENTRY) && row.to().entity() == body) {
                    return true;
                }
            }
        }
        return false;
    }

    static float age() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0.0F : minecraft.level.getGameTime();
    }

    // ---- the tick ----

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        settle();
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        CUTS.removeIf(cut -> ++cut.age[0] > CURLS);
        for (Map.Entry<Integer, Hands> entry : WIELDERS.entrySet()) {
            Hands hands = entry.getValue();
            hands.acts.values().removeIf(act -> ++act.age >= act.act.ticks());
            hands.strings.values().removeIf(shown -> shown.left != null && ++shown.leaving > HOME);
            for (Shown shown : hands.strings.values()) {
                tick(minecraft, entry.getKey(), shown);
            }
        }
        WIELDERS.entrySet().removeIf(entry -> {
            Hands hands = entry.getValue();
            hands.gone = minecraft.level.getEntity(entry.getKey()) == null ? hands.gone + 1 : 0;
            return hands.gone > GONE || hands.gone > 0 && hands.strings.isEmpty();
        });
        CUTS.removeIf(cut -> minecraft.level.getEntity(cut.wielder()) == null);
        WORKED.entrySet().removeIf(entry -> {
            Worked worked = entry.getValue();
            worked.age++;
            worked.stateAge++;
            worked.gone = minecraft.level.getEntity(entry.getKey()) == null ? worked.gone + 1 : 0;
            return worked.gone > GONE;
        });
        TIES.keySet().removeIf(wielder -> minecraft.level.getEntity(wielder) == null);
    }

    /** A player who is somebody's puppet is walked by their own client, where the strings say. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || event.getEntity() != minecraft.player) {
            return;
        }
        Worked worked = WORKED.get(minecraft.player.getId());
        if (worked == null || worked.state != PuppetWorkPayload.WORKED || worked.to == null) {
            return;
        }
        Vec3 off = worked.to.subtract(minecraft.player.position());
        Vec3 flat = new Vec3(off.x, 0.0D, off.z);
        Vec3 motion = minecraft.player.getDeltaMovement();
        Vec3 walk = flat.lengthSqr() < 0.64D ? Vec3.ZERO : flat.normalize().scale(Math.min(WALKED, flat.length()));
        double y = minecraft.player.horizontalCollision && minecraft.player.onGround() ? 0.42D : motion.y;
        minecraft.player.setDeltaMovement(walk.x, y, walk.z);
        if (walk.lengthSqr() > 1.0E-4D) {
            minecraft.player.setYRot((float) Math.toDegrees(Math.atan2(-walk.x, walk.z)));
        }
    }

    private static void tick(Minecraft minecraft, int wielder, Shown shown) {
        shown.age++;
        shown.plucked++;
        shown.lit++;
        shown.hooked++;
        boolean isTaut = tension(wielder, shown, 1.0F) > 0.5D;
        if (isTaut && !shown.isTaut) {
            Vec3 at = tip(wielder, shown.side(), shown.finger(), 1.0F);
            pluck(shown, Math.max(0.07D, shown.plucked < 6 ? shown.hard : 0.0D));
            minecraft.level.playLocalSound(at.x, at.y, at.z, MagicalSounds.PUPPET_STRAIN.get(), SoundSource.PLAYERS, 0.35F, 0.9F + 0.06F * shown.finger(), false);
        }
        shown.isTaut = isTaut;
    }

    // ---- asked ----

    static Collection<Integer> wielders() {
        return WIELDERS.keySet();
    }

    static Collection<Shown> strings(int wielder) {
        Hands hands = WIELDERS.get(wielder);
        return hands == null ? List.of() : hands.strings.values();
    }

    static List<Cut> cuts() {
        return CUTS;
    }

    static boolean isEmpty() {
        return CUTS.isEmpty() && TIES.isEmpty() && WIELDERS.values().stream().allMatch(hands -> hands.strings.isEmpty());
    }

    public static Act act(int wielder, int side) {
        Hands hands = WIELDERS.get(wielder);
        return hands == null ? null : hands.acts.get(side);
    }

    /** Which fingers of a hand have one on them, {@code 1 << finger}. */
    public static int strung(int wielder, int side) {
        int strung = 0;
        for (Shown shown : strings(wielder)) {
            strung |= shown.left == null && shown.side() == side ? 1 << shown.finger() : 0;
        }
        return strung;
    }

    /** Which way the strings of a hand draw it, as long as they do so hard. */
    public static Vec3 load(int wielder, int side, Vec3 hand, float partial) {
        Vec3 all = Vec3.ZERO;
        for (Shown shown : strings(wielder)) {
            if (shown.side() == side && shown.isHooked()) {
                Vec3 to = far(wielder, shown, partial).subtract(hand);
                all = all.add(to.normalize().scale(0.45D * tension(wielder, shown, partial)));
            }
        }
        return all.length() > 1.0D ? all.normalize() : all;
    }

    /** Where the fingers of a hand have been drawn. */
    public static void drawn(int wielder, int side, Vec3[] tips) {
        of(wielder).tips.put(side, tips);
    }

    static Vec3 tip(int wielder, int side, int finger, float partial) {
        Hands hands = WIELDERS.get(wielder);
        Vec3[] tips = hands == null ? null : hands.tips.get(side);
        Minecraft minecraft = Minecraft.getInstance();
        Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(wielder);
        if (tips != null && (entity == null || tips[finger].distanceToSqr(entity.getPosition(partial)) < 36.0D)) {
            return tips[finger];
        }
        return entity == null ? Vec3.ZERO : ReadyHandsRenderer.home(minecraft, entity, side == HandPair.RIGHT, partial).at();
    }

    static Entity body(StrandEnd end) {
        Minecraft minecraft = Minecraft.getInstance();
        return end.isBody() && minecraft.level != null ? minecraft.level.getEntity(end.entity()) : null;
    }

    /** Whether the end can be found at all: a body that is not here has no place. */
    static boolean isThere(StrandEnd end) {
        return !end.isBody() || body(end) != null;
    }

    static Vec3 end(StrandEnd end, float partial) {
        return end.at(body(end), partial);
    }

    /** Where the end of it is now. */
    static Vec3 far(int wielder, Shown shown, float partial) {
        Vec3 near = tip(wielder, shown.side(), shown.finger(), partial);
        if (shown.left != null) {
            double t = Math.min(1.0D, (shown.leaving + partial) / HOME);
            return shown.left.lerp(near, t * t);
        }
        if (shown.row.state() == State.FLYING) {
            double t = Math.min(1.0D, (shown.age + partial) / Strand.FLIES);
            return near.lerp(shown.row.end().where(), t * (1.6D - 0.6D * t));
        }
        if (shown.row.end().isBody() && body(shown.row.end()) == null) {
            return shown.was != null ? shown.was : near;
        }
        Vec3 end = end(shown.row.end(), partial);
        double in = (shown.hooked + partial) / TAKES;
        return shown.was == null || in >= 1.0D ? end : shown.was.lerp(end, in);
    }

    /** 0 for one that is loose, 1 for one at the end of it. */
    static double tension(int wielder, Shown shown, float partial) {
        Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(wielder);
        if (!shown.isHooked() || entity == null) {
            return 0.0D;
        }
        double share = Strand.held(entity.getPosition(partial), entity.getBbHeight()).distanceTo(far(wielder, shown, partial)) / shown.row.length();
        double t = Math.max(0.0D, Math.min(1.0D, (share - 0.9D) / 0.07D));
        return t * t * (3.0D - 2.0D * t);
    }

    /** How long it would lie between its ends, of how far they are apart. */
    static double slack(int wielder, Shown shown, float partial) {
        Entity entity = Minecraft.getInstance().level.getEntity(wielder);
        if (!shown.isHooked() || entity == null) {
            return 1.04D;
        }
        double far = Strand.held(entity.getPosition(partial), entity.getBbHeight()).distanceTo(far(wielder, shown, partial));
        return Math.max(1.0D, shown.row.length() / Math.max(0.5D, far));
    }
}

package com.efkrdnz.magical.client.swordhand;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.steel.Cut;
import com.efkrdnz.magical.magic.kinesis.steel.GuestPose;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordWeapons;
import com.efkrdnz.magical.network.SwordhandArmsPayload;
import com.efkrdnz.magical.network.SwordhandCaughtPayload;
import com.efkrdnz.magical.network.SwordhandCutPayload;
import com.efkrdnz.magical.network.SwordhandGuestsPayload;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What a client knows of the hands of Swordhand: the weapon in each, what it is doing, and the air it has cut. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class ClientSwordhand {
    /** Told every two seconds while there is anything in them. */
    private static final int LOST_TICKS = 100;
    private static final int LINGERS = 3;
    /** Ticks a cut in the air is seen. */
    public static final double SLIT = 9.0D;
    private static final int MOST_SLITS = 64;

    /** The two weapons of a wielder. */
    public static final class Arms {
        private final SwordhandArmsPayload payload;
        private final WeaponKind left;
        private final WeaponKind right;
        private int quiet;

        private Arms(SwordhandArmsPayload payload) {
            this.payload = payload;
            this.left = SwordWeapons.kind(payload.left());
            this.right = SwordWeapons.kind(payload.right());
        }

        public ItemStack stack(int side) {
            return side == HandPair.LEFT ? payload.left() : payload.right();
        }

        public WeaponKind kind(int side) {
            return side == HandPair.LEFT ? left : right;
        }

        /** Thrown, and not back yet. */
        public boolean isOut(int side) {
            return (payload.out() & side) != 0;
        }

        public int rung() {
            return payload.rung();
        }

        public float size() {
            return payload.size();
        }
    }

    /** One hand at it. */
    public static final class Act {
        public final Cut cut;
        public final int total;
        public final float drawn;
        /** The swing it goes on from. */
        public final Cut before;
        private int age;
        private Slit slit;

        private Act(SwordhandCutPayload payload, Cut cut, Act last) {
            this.cut = cut;
            this.total = Math.max(1, payload.total());
            this.drawn = payload.drawn();
            this.before = last == null || cut != Cut.FINISH ? Cut.NONE : last.cut == Cut.FINISH ? last.before : last.cut;
        }

        /** Held at the end of it for a moment, until what comes next is told. */
        public float age(float partial) {
            return Math.min(total, age + partial);
        }

        /** The air this swing has cut. */
        public Slit slit() {
            if (slit == null) {
                slit = ClientSwordhand.slit();
            }
            return slit;
        }
    }

    /** Where the blade has been: from its base to its point, and when. */
    public static final class Slit {
        /** In game ticks. */
        public record Sample(double time, Vec3 base, Vec3 tip) {}

        private final List<Sample> samples = new ArrayList<>();
        /** How far into its swing it was last seen. */
        public double seenTo = -1.0D;

        public void add(double time, Vec3 base, Vec3 tip) {
            samples.add(new Sample(time, base, tip));
        }

        public List<Sample> samples() {
            return samples;
        }

        boolean isOver(double now) {
            return samples.isEmpty() || now - samples.get(samples.size() - 1).time() > SLIT;
        }
    }

    /** A sword, and how it is drawn. */
    public record Blade(ItemStack stack, WeaponKind kind) {
        static Blade of(ItemStack stack) {
            return new Blade(stack, SwordWeapons.kind(stack));
        }
    }

    /** Those behind a back that are not its own. */
    public static final class Guests {
        public final List<Blade> standing;
        private int quiet;

        private Guests(List<Blade> standing) {
            this.standing = standing;
        }
    }

    /** One between two palms. */
    public static final class Caught {
        public final Blade blade;
        private int age;

        private Caught(Blade blade) {
            this.blade = blade;
        }

        public float age(float partial) {
            return age + partial;
        }
    }

    private static final Map<Integer, Guests> GUESTS = new HashMap<>();
    private static final Map<Integer, Caught> CAUGHT = new HashMap<>();
    /** What is not seen in whose hand, and for how long yet. */
    private record Emptied(Item item, int left) {}

    private static final Map<Integer, Emptied> EMPTIED = new HashMap<>();
    private static final Map<Integer, Arms> ARMS = new HashMap<>();
    private static final Map<Integer, Act> LEFT = new HashMap<>();
    private static final Map<Integer, Act> RIGHT = new HashMap<>();
    private static final List<Slit> SLITS = new ArrayList<>();
    private static ClientLevel seen;

    private ClientSwordhand() {}

    public static void receive(SwordhandArmsPayload payload) {
        if (payload.left().isEmpty() && payload.right().isEmpty()) {
            ARMS.remove(payload.wielder());
            // Hands on a blade that falls have nothing of their own in them.
            LEFT.computeIfPresent(payload.wielder(), (id, act) -> act.cut == Cut.FALL ? act : null);
            RIGHT.computeIfPresent(payload.wielder(), (id, act) -> act.cut == Cut.FALL ? act : null);
        } else {
            ARMS.put(payload.wielder(), new Arms(payload));
        }
    }

    public static void receive(SwordhandCutPayload payload) {
        Cut cut = Cut.byOrdinal(payload.cut());
        Map<Integer, Act> hands = payload.hand() == HandPair.LEFT ? LEFT : RIGHT;
        if (cut == Cut.NONE) {
            hands.remove(payload.wielder());
        } else {
            hands.put(payload.wielder(), new Act(payload, cut, hands.get(payload.wielder())));
        }
    }

    public static void receive(SwordhandGuestsPayload payload) {
        if (payload.standing().isEmpty()) {
            GUESTS.remove(payload.wielder());
        } else {
            GUESTS.put(payload.wielder(), new Guests(payload.standing().stream().map(Blade::of).toList()));
        }
    }

    public static void receive(SwordhandCaughtPayload payload) {
        if (!payload.blade().isEmpty()) {
            CAUGHT.put(payload.wielder(), new Caught(Blade.of(payload.blade())));
            EMPTIED.put(payload.from(), new Emptied(payload.blade().getItem(), payload.ticks()));
        } else if (payload.ticks() == SwordhandCaughtPayload.GIVEN_BACK) {
            CAUGHT.remove(payload.wielder());
            EMPTIED.remove(payload.from());
        }
    }

    public static Map<Integer, Guests> guests() {
        return GUESTS;
    }

    /** Null for one with nothing between their palms. */
    public static Caught caught(int wielder) {
        return CAUGHT.get(wielder);
    }

    static boolean isEmptied(LivingEntity body) {
        Emptied emptied = EMPTIED.get(body.getId());
        return emptied != null && body.getMainHandItem().is(emptied.item());
    }

    /** A new cut in the air, with nothing in it: whoever asks adds to it at once. */
    static Slit slit() {
        Slit slit = new Slit();
        SLITS.add(slit);
        if (SLITS.size() > MOST_SLITS) {
            SLITS.remove(0);
        }
        return slit;
    }

    /** Null for a wielder with nothing in their hands. */
    public static Arms arms(int wielder) {
        return ARMS.get(wielder);
    }

    /** What this hand is doing; null for one that stands ready. */
    public static Act act(int wielder, int side) {
        return (side == HandPair.LEFT ? LEFT : RIGHT).get(wielder);
    }

    static Collection<Slit> slits() {
        return SLITS;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != seen) {
            seen = minecraft.level;
            ARMS.clear();
            LEFT.clear();
            RIGHT.clear();
            SLITS.clear();
            GUESTS.clear();
            CAUGHT.clear();
            EMPTIED.clear();
            HostSlits.clear();
            PartedRenderer.clear();
        }
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        ARMS.values().removeIf(arms -> ++arms.quiet > LOST_TICKS);
        for (Map<Integer, Act> hands : List.of(LEFT, RIGHT)) {
            hands.entrySet().removeIf(entry -> ++entry.getValue().age >= entry.getValue().total + (entry.getValue().cut.isHeld() ? LINGERS : 0)
                    || minecraft.level.getEntity(entry.getKey()) == null);
        }
        GUESTS.values().removeIf(guests -> ++guests.quiet > LOST_TICKS);
        CAUGHT.values().removeIf(caught -> ++caught.age >= GuestPose.TAKEN);
        EMPTIED.replaceAll((entity, emptied) -> new Emptied(emptied.item(), emptied.left() - 1));
        EMPTIED.values().removeIf(emptied -> emptied.left() <= 0);
        double now = minecraft.level.getGameTime();
        HostSlits.tick(now);
        // One that has only just begun has nothing in it yet.
        SLITS.removeIf(slit -> !slit.samples().isEmpty() && slit.isOver(now) || slit.samples().isEmpty() && slit.seenTo < 0.0D);
    }
}

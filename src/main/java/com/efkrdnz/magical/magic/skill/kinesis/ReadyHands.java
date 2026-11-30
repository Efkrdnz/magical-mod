package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.entity.SovereignAegisEntity;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.skill.kinesis.rend.CrackService;
import com.efkrdnz.magical.magic.skill.kinesis.puppet.StringService;
import com.efkrdnz.magical.magic.skill.kinesis.soul.ReapService;
import com.efkrdnz.magical.magic.skill.kinesis.sound.ResoundService;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService;
import com.efkrdnz.magical.magic.skill.kinesis.rend.SqueezeService;
import com.efkrdnz.magical.magic.skill.kinesis.rend.TearService;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.network.ReadyHandsPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The two ghost hands of a Telekinesis wielder, and the hands standing ready beside one who has called
 * them out.
 *
 * <p>The clocks ({@link HandPair}) belong to the wielder whether the hands are out or not: a hand that
 * was broken is broken for a grab as well ({@link KinesisHand}). They are kept by player id, so putting
 * the hands away, logging out and changing dimension mend nothing; death clears them. Whether the hands
 * are out is not saved, the stance is.</p>
 */
public final class ReadyHands {
    private static final int SYNC_INTERVAL = 20;

    private static final Map<UUID, HandPair> PAIRS = new HashMap<>();
    private static final Map<UUID, ReadyHands> OUT = new HashMap<>();

    private ServerPlayer wielder;
    private final Map<Integer, CaughtThing> caught = new HashMap<>();
    private int age;
    private boolean untold;

    private ReadyHands(ServerPlayer wielder) {
        this.wielder = wielder;
    }

    // ---- the pair ----

    static long now(ServerPlayer player) {
        return player.serverLevel().getGameTime();
    }

    public static HandPair pair(ServerPlayer player) {
        return PAIRS.getOrDefault(player.getUUID(), HandPair.WHOLE);
    }

    private static int busy(ServerPlayer player) {
        KinesisHand hand = KinesisHand.of(player);
        return (hand == null ? 0 : hand.hands()) | BrawlService.hands(player) | CrackService.hands(player) | ReapService.hands(player)
                | ResoundService.hands(player) | SwordhandService.hands(player) | FinishService.hands(player);
    }

    /** Every hand at work but for {@code theirs}, which are about to turn to something else. */
    static int busyBut(ServerPlayer player, int theirs) {
        return busy(player) & ~theirs;
    }

    /** The hands neither broken nor at work, but for at what {@code theirs} are at. */
    public static int wellBut(ServerPlayer player, int theirs) {
        return pair(player).free(busyBut(player, theirs), now(player));
    }

    /** The hands that may answer something now, if what {@code theirs} are at is no reason not to. */
    public static int able(ServerPlayer player, int theirs) {
        return pair(player).ready(busyBut(player, theirs), now(player));
    }

    /** The hands that may answer something now. */
    public static int ready(ServerPlayer player) {
        return pair(player).ready(busy(player), now(player));
    }

    /** The hands that may take hold of something now. */
    public static int free(ServerPlayer player) {
        return pair(player).free(busy(player), now(player));
    }

    /** These are out of service for that long, broken or only tired. */
    public static void spend(ServerPlayer player, int hands, int ticks, boolean breaks) {
        HandPair pair = pair(player);
        PAIRS.put(player.getUUID(), breaks ? pair.shatter(hands, now(player), ticks) : pair.rest(hands, now(player), ticks));
        if (breaks) {
            letFall(player, hands);
        }
        tell(player);
    }

    // ---- out and away ----

    public static boolean out(ServerPlayer player) {
        return OUT.containsKey(player.getUUID());
    }

    /** The stance chosen, or null for a wielder whose rung has none. */
    public static HandStance stance(ServerPlayer player) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        return HandStance.pick(state.kinesisStance(), KinesisService.bonds(state));
    }

    /** The mode of the stance chosen, or null for a stance that has only one thing on its buttons. */
    public static com.efkrdnz.magical.magic.kinesis.StanceMode mode(ServerPlayer player) {
        HandStance stance = stance(player);
        if (stance == null) {
            return null;
        }
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        return com.efkrdnz.magical.magic.kinesis.StanceMode.pick(stance, state.kinesisMode(stance.name()));
    }

    /** Whether the hands are out in this stance and its buttons are set to this mode. */
    public static boolean in(ServerPlayer player, com.efkrdnz.magical.magic.kinesis.StanceMode mode) {
        return mode != null && standing(player, mode.stance()) && mode(player) == mode;
    }

    /** Sneak and scroll: the next mode of the stance the hands are out in, said on the action bar. */
    public static void cycleMode(ServerPlayer player, int by) {
        HandStance stance = stance(player);
        if (!out(player) || stance == null || !com.efkrdnz.magical.magic.kinesis.StanceMode.hasModes(stance)) {
            return;
        }
        com.efkrdnz.magical.magic.kinesis.StanceMode next = com.efkrdnz.magical.magic.kinesis.StanceMode.step(stance, mode(player), by);
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.setKinesisMode(stance.name(), next.name());
        player.displayClientMessage(Component.translatable("message.magical.kinesis.mode",
                Component.translatable("hud.magical.kinesis.stance." + stance.key()),
                Component.translatable("hud.magical.kinesis.mode." + next.key()),
                Component.translatable("hud.magical.kinesis.mode." + next.key() + ".hint")), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), MagicalSounds.KINESIS_GRAB.get(), SoundSource.PLAYERS, 0.35F, 1.9F);
        tell(player);
    }

    /** Out, in Guard, and nothing forbids the wielder magic. */
    static boolean guarding(ServerPlayer player) {
        return standing(player, HandStance.GUARD);
    }

    /** Out, in Reap, and nothing forbids the wielder magic. */
    public static boolean reaping(ServerPlayer player) {
        return standing(player, HandStance.REAP);
    }

    /** Out, in Resound, and nothing forbids the wielder magic. */
    public static boolean resounding(ServerPlayer player) {
        return standing(player, HandStance.RESOUND);
    }

    /** Out, in Swordhand, and nothing forbids the wielder magic. */
    public static boolean swordhanding(ServerPlayer player) {
        return standing(player, HandStance.SWORDHAND);
    }

    /** Out, in Puppeteer, and nothing forbids the wielder magic. */
    public static boolean puppeteering(ServerPlayer player) {
        return standing(player, HandStance.PUPPETEER);
    }

    private static boolean standing(ServerPlayer player, HandStance stance) {
        return out(player) && stance(player) == stance && !SovereignAegisEntity.isSealed(player)
                && MagicStatusService.castBlocker(player) == null && !TowerGuard.forbidsMagic(player);
    }

    /** Sneak and tap: the hands come out, or go. */
    public static void toggle(ServerPlayer player) {
        if (out(player)) {
            dismiss(player);
        } else {
            call(player);
        }
    }

    public static void call(ServerPlayer player) {
        HandStance stance = stance(player);
        if (stance == null || out(player) || !mayStand(player)) {
            return;
        }
        OUT.put(player.getUUID(), new ReadyHands(player));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), MagicalSounds.KINESIS_GRAB.get(), SoundSource.PLAYERS, 0.6F, 1.5F);
        player.displayClientMessage(Component.translatable("message.magical.kinesis.hands_out",
                Component.translatable("hud.magical.kinesis.stance." + stance.key())), true);
        tell(player);
        if (stance == HandStance.SWORDHAND) {
            SwordhandService.entered(player);
        }
    }

    public static void dismiss(ServerPlayer player) {
        if (out(player)) {
            away(player.getUUID());
            player.displayClientMessage(Component.translatable("message.magical.kinesis.hands_away"), true);
        }
    }

    /** The Stance wheel: the stance from now on, and the hands come out in it. */
    public static void choose(ServerPlayer player, HandStance stance) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (stance == null || !stance.isKnown(KinesisService.bonds(state))) {
            return;
        }
        state.setKinesisStance(stance.name());
        KinesisHand.gestured(player);
        ReadyHands hands = OUT.get(player.getUUID());
        if (hands == null) {
            call(player);
        } else {
            // Told with the tick, so a client that keeps choosing is not repeated to everyone near.
            hands.untold = true;
            if (stance == HandStance.SWORDHAND) {
                SwordhandService.entered(player);
            }
        }
    }

    private static boolean mayStand(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasDisconnected() && stance(player) != null
                && !TowerGuard.forbidsMagic(player);
    }

    /** Death: the hands start over. */
    public static void forget(UUID id) {
        PAIRS.remove(id);
        BrawlService.forget(id);
        CrackService.forget(id);
        ReapService.forget(id);
        com.efkrdnz.magical.magic.skill.kinesis.soul.SiphonService.forget(id);
        ResoundService.forget(id);
        SwordhandService.forget(id);
        StringService.letGo(id);
        away(id);
    }

    /** Not out any more; the clocks run on. */
    public static void away(UUID id) {
        ReadyHands hands = OUT.remove(id);
        BrawlService.forget(id);
        ReapService.letGo(id);
        ResoundService.letGo(id);
        SwordhandService.letGo(id);
        StringService.letGo(id);
        if (hands != null) {
            hands.end();
        }
    }

    public static void clear() {
        List.copyOf(OUT.keySet()).forEach(ReadyHands::away);
        PAIRS.clear();
        BrawlService.clear();
        CrackService.clear();
        ReapService.clear();
        ResoundService.clear();
        SwordhandService.clear();
        StringService.clear();
        FinishService.clear();
    }

    // ---- what a palm holds ----

    /** A projectile, in one palm; one that is in the middle of {@code landing} is set down there a tick later. */
    static void grip(ServerPlayer player, int side, Projectile projectile, int ticks, boolean landing) {
        ReadyHands hands = OUT.get(player.getUUID());
        if (hands == null) {
            return;
        }
        letFall(player, side);
        CaughtThing thing = CaughtThing.take(player, projectile, now(player) + ticks);
        hands.caught.put(side, thing);
        if (!landing) {
            thing.carry(hands.palm(side));
        }
        tell(player);
    }

    /** Whether one of the wielder's palms holds this. */
    static boolean holds(ServerPlayer player, Entity entity) {
        ReadyHands hands = OUT.get(player.getUUID());
        return hands != null && entity != null && hands.caught.values().stream().anyMatch(thing -> thing.is(entity));
    }

    /** These hands are wanted for something else, or are gone. */
    static void letFall(ServerPlayer player, int sides) {
        ReadyHands hands = OUT.get(player.getUUID());
        if (hands == null) {
            return;
        }
        for (int side : new int[] {HandPair.LEFT, HandPair.RIGHT}) {
            CaughtThing thing = (sides & side) == 0 ? null : hands.caught.remove(side);
            if (thing != null) {
                thing.letFall();
            }
        }
    }

    /** A button with nothing in the main hand: the palm on that side throws back what it caught, else the hand strikes. */
    public static void gesture(ServerPlayer player, KinesisGesture gesture) {
        if (gesture == KinesisGesture.MODE_NEXT || gesture == KinesisGesture.MODE_PREV) {
            cycleMode(player, gesture == KinesisGesture.MODE_NEXT ? 1 : -1);
            return;
        }
        if (TearService.gesture(player, gesture) || com.efkrdnz.magical.magic.skill.kinesis.soul.SiphonService.gesture(player, gesture)
                || ReapService.gesture(player, gesture) || ResoundService.gesture(player, gesture)
                || SwordhandService.gesture(player, gesture) || StringService.gesture(player, gesture)) {
            return;
        }
        if (gesture == KinesisGesture.CHOP) {
            if (in(player, com.efkrdnz.magical.magic.kinesis.StanceMode.CRACK) && player.getMainHandItem().isEmpty()) {
                CrackService.chop(player);
            }
            return;
        }
        boolean isNotch = gesture == KinesisGesture.FARTHER || gesture == KinesisGesture.NEARER;
        if (isNotch && in(player, com.efkrdnz.magical.magic.kinesis.StanceMode.SQUEEZE)) {
            SqueezeService.notch(player, gesture == KinesisGesture.FARTHER ? 1 : -1);
            return;
        }
        ReadyHands hands = OUT.get(player.getUUID());
        if (hands == null || gesture != KinesisGesture.LEFT && gesture != KinesisGesture.RIGHT || !player.getMainHandItem().isEmpty()) {
            return;
        }
        int side = gesture == KinesisGesture.LEFT ? HandPair.LEFT : HandPair.RIGHT;
        if (FinishService.hurry(player, side)) {
            return;
        }
        CaughtThing thing = hands.caught.remove(side);
        if (thing == null) {
            if (BrawlService.emptyFor(player, side == HandPair.RIGHT)) {
                strike(player, side);
            }
            return;
        }
        thing.throwBack(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), MagicalSounds.KINESIS_THROW.get(), SoundSource.PLAYERS, 0.7F, 1.5F);
        tell(player);
    }

    private static void strike(ServerPlayer player, int side) {
        if (standing(player, HandStance.BRAWL)) {
            BrawlService.press(player, side);
        } else if (standing(player, HandStance.REND)) {
            rend(player, side);
        } else if (standing(player, HandStance.REAP)) {
            reap(player, side);
        } else if (standing(player, HandStance.RESOUND)) {
            ResoundService.press(player, side);
        } else if (standing(player, HandStance.SWORDHAND)) {
            SwordhandService.press(player, side);
        } else if (standing(player, HandStance.PUPPETEER)) {
            StringService.press(player, side);
        }
    }

    /** A button of the hands of Space, by the mode they are in. */
    private static void rend(ServerPlayer player, int side) {
        com.efkrdnz.magical.magic.kinesis.StanceMode mode = mode(player);
        switch (mode == null ? com.efkrdnz.magical.magic.kinesis.StanceMode.CRACK : mode) {
            case STORAGE -> TearService.press(player, com.efkrdnz.magical.magic.kinesis.rend.TearSize.Kind.SLIT, side == HandPair.LEFT);
            case POCKET -> TearService.press(player, com.efkrdnz.magical.magic.kinesis.rend.TearSize.Kind.DOOR);
            case GATE -> TearService.press(player, com.efkrdnz.magical.magic.kinesis.rend.TearSize.Kind.GATE);
            case RIFT -> com.efkrdnz.magical.magic.skill.kinesis.rend.RiftService.press(player, side);
            case SQUEEZE -> SqueezeService.notch(player, side == HandPair.RIGHT ? 1 : -1);
            default -> CrackService.press(player, side);
        }
    }

    /** A button of the hands of Soul, by the mode they are in. */
    private static void reap(ServerPlayer player, int side) {
        com.efkrdnz.magical.magic.kinesis.StanceMode mode = mode(player);
        switch (mode == null ? com.efkrdnz.magical.magic.kinesis.StanceMode.PULL : mode) {
            case SPIRIT -> com.efkrdnz.magical.magic.skill.kinesis.soul.SpiritService.both(player);
            case SIPHON -> com.efkrdnz.magical.magic.skill.kinesis.soul.SiphonService.press(player, side);
            default -> ReapService.press(player, side);
        }
    }

    private Vec3 palm(int side) {
        return ReadyPose.palm(wielder.position(), wielder.getBbHeight(), wielder.getYRot(), side == HandPair.RIGHT);
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, ReadyHands> entry : List.copyOf(OUT.entrySet())) {
            ServerPlayer live = server.getPlayerList().getPlayer(entry.getKey());
            ReadyHands hands = entry.getValue();
            if (live != null) {
                hands.wielder = live;
            }
            if (hands.tick()) {
                away(entry.getKey());
            }
        }
        long now = server.overworld().getGameTime();
        if (now % SYNC_INTERVAL == 0) {
            PAIRS.values().removeIf(pair -> pair.whole(now));
        }
    }

    private boolean tick() {
        if (!mayStand(wielder)) {
            return true;
        }
        long now = now(wielder);
        boolean opened = caught.entrySet().removeIf(entry -> {
            CaughtThing thing = entry.getValue();
            if (!thing.live(wielder)) {
                // Left behind in another dimension, it would hang there for good.
                thing.letFall();
                return true;
            }
            if (thing.over(now)) {
                thing.letFall();
                return true;
            }
            thing.carry(palm(entry.getKey()));
            return false;
        });
        if (guarding(wielder)) {
            GuardService.watch(wielder);
        }
        BrawlService.tick(wielder);
        if (++age % SYNC_INTERVAL == 0 || opened || untold) {
            untold = false;
            tell(wielder);
        }
        return false;
    }

    private void end() {
        caught.values().forEach(CaughtThing::letFall);
        caught.clear();
        if (!wielder.hasDisconnected()) {
            tell(wielder);
        }
    }

    private int held(int side) {
        CaughtThing thing = caught.get(side);
        return thing == null ? -1 : thing.id();
    }

    /** Everyone who can see the wielder hears how the hands stand. */
    public static void tell(ServerPlayer player) {
        ReadyHands hands = OUT.get(player.getUUID());
        HandPair pair = pair(player);
        HandStance stance = stance(player);
        com.efkrdnz.magical.magic.kinesis.StanceMode mode = mode(player);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new ReadyHandsPayload(player.getId(), hands != null,
                stance == null ? 0 : stance.ordinal(), mode == null ? -1 : mode.ordinal(), pair.left(), pair.right(),
                hands == null ? -1 : hands.held(HandPair.LEFT), hands == null ? -1 : hands.held(HandPair.RIGHT)));
    }
}

package com.efkrdnz.magical.magic.skill.kinesis.puppet;

import com.efkrdnz.magical.magic.ClassXpService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.puppet.PuppetAct;
import com.efkrdnz.magical.magic.kinesis.puppet.Strand;
import com.efkrdnz.magical.magic.physics.SpaceMagic;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisModes;
import com.efkrdnz.magical.network.PuppetActPayload;
import com.efkrdnz.magical.network.StrandShowPayload;
import com.efkrdnz.magical.network.StrandsPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * The Puppeteer stance: ten strings, one to a finger. A button tapped throws the next finger's, kept down with none on
 * that hand all five of them, and the scroll lets them out and draws them in. What they do to what they are in is {@link
 * StringHold}, what is done to them {@link StringCuts}, and what a tight one does {@link WireCuts}.
 */
public final class StringService {
    /** A button down this long is no tap. */
    static final int HELD = 10;
    /** Both buttons this close together are one gesture of both hands. */
    static final int TOGETHER = 3;
    private static final int XP_EVERY = 20;
    private static final int TELL_EVERY = 20;

    private static final Map<UUID, StringService> WIELDERS = new HashMap<>();

    private static final class Hand {
        final int side;
        boolean down;
        int downFor;
        /** It has been something else than a throw already. */
        boolean isSpent;
        long next;
        /** When it can take up a puppet again. */
        long work;
        long pressedAt;

        Hand(int side) {
            this.side = side;
        }
    }

    private final Hand left = new Hand(HandPair.LEFT);
    private final Hand right = new Hand(HandPair.RIGHT);
    final List<Line> lines = new ArrayList<>();
    final WireCuts wires = new WireCuts();
    private ServerLevel level;
    private ServerPlayer player;
    private int nextId;
    private int age;
    private boolean isTold = true;
    private long nextXp;
    /** Both buttons went down together, and are not yet a tap or a hold. */
    private boolean isPaired;
    private int pairedFor;
    private long cradleNext;

    private StringService() {}

    public static void register() {
        new TelekinesisModes.ModeModule(MagicContent.PUPPET_STRING, (ctx, player, rung) -> TelekinesisModes.says(player, "message.magical.kinesis.puppet")).register();
    }

    // ---- what others ask ----

    /** Every string of this wielder's that is in something. */
    static List<Line> lines(ServerPlayer player) {
        StringService strings = WIELDERS.get(player.getUUID());
        return strings == null ? List.of() : strings.lines;
    }

    static List<StringService> all() {
        return List.copyOf(WIELDERS.values());
    }

    /** How many strings of theirs are in something, for the tests and the debug command. */
    public static int hooked(ServerPlayer player) {
        return (int) lines(player).stream().filter(Line::isHooked).count();
    }

    /** Each of them as words, for the tests and the debug command. */
    public static String describe(ServerPlayer player) {
        return lines(player).stream().map(line -> line.state + " " + line.near(player) + " to " + line.far() + " of " + line.length + (line.isTaut(player) ? " tight" : "")).toList().toString();
    }

    /** They are all let go of: the hands are put away, or whoever had them is gone. */
    public static void letGo(UUID id) {
        PuppetWork.endAll(id);
        StringService strings = WIELDERS.remove(id);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        GreatPuppetService.end(id, server);
        if (strings == null) {
            return;
        }
        boolean hadAny = !strings.lines.isEmpty();
        strings.lines.clear();
        StringHold.settle();
        ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(id);
        if (player != null && hadAny && !player.hasDisconnected()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new StrandsPayload(player.getId(), List.of()));
        }
    }

    public static void clear() {
        GreatPuppetService.clear();
        PuppetWork.clear();
        Ties.clear();
        WIELDERS.clear();
        StringHold.settle();
    }

    /** Every string of theirs that is in this body comes out of it. */
    static void dropIn(ServerPlayer player, Entity body) {
        StringService strings = WIELDERS.get(player.getUUID());
        if (strings != null) {
            strings.drop(line -> line.isIn(body));
        }
    }

    private static StringService of(ServerPlayer player) {
        return WIELDERS.computeIfAbsent(player.getUUID(), id -> new StringService());
    }

    private Hand hand(int side) {
        return side == HandPair.LEFT ? left : right;
    }

    private static long now(ServerPlayer player) {
        return player.serverLevel().getGameTime();
    }

    /** Whose they are, if they are in this level. */
    ServerPlayer wielder(ServerLevel in) {
        return level == in && player != null && player.isAlive() ? player : null;
    }

    // ---- the buttons ----

    public static void press(ServerPlayer player, int side) {
        StringService strings = of(player);
        Hand hand = strings.hand(side);
        hand.down = true;
        hand.downFor = 0;
        hand.isSpent = false;
        hand.pressedAt = now(player);
        if (GreatPuppetService.has(player)) {
            // The hands are in the sky: the buttons are the puppet's.
            hand.isSpent = true;
            GreatPuppetService.press(player, side);
            return;
        }
        if (player.isShiftKeyDown()) {
            hand.isSpent = true;
            strings.release(player, side);
            return;
        }
        Hand other = strings.hand(side == HandPair.LEFT ? HandPair.RIGHT : HandPair.LEFT);
        if (other.down && !other.isSpent && hand.pressedAt - other.pressedAt <= TOGETHER) {
            strings.isPaired = true;
            strings.pairedFor = 0;
            hand.isSpent = true;
            other.isSpent = true;
        }
    }

    /** True for a notch that was a string's. */
    public static boolean gesture(ServerPlayer player, KinesisGesture gesture) {
        if (gesture == KinesisGesture.LEFT_UP || gesture == KinesisGesture.RIGHT_UP) {
            released(player, gesture);
            return false;
        }
        int out = gesture == KinesisGesture.FARTHER ? 1 : gesture == KinesisGesture.NEARER ? -1 : 0;
        if (out == 0 || !ReadyHands.puppeteering(player)) {
            return false;
        }
        StringService strings = of(player);
        int hands = (strings.left.down ? HandPair.LEFT : 0) | (strings.right.down ? HandPair.RIGHT : 0);
        strings.reel(player, hands == 0 ? HandPair.BOTH : hands, out);
        return true;
    }

    /** A button is up, whatever else its wielder is at: one that was only tapped throws. */
    public static void released(ServerPlayer player, KinesisGesture gesture) {
        StringService strings = WIELDERS.get(player.getUUID());
        if (strings == null || gesture != KinesisGesture.LEFT_UP && gesture != KinesisGesture.RIGHT_UP) {
            return;
        }
        Hand hand = strings.hand(gesture == KinesisGesture.LEFT_UP ? HandPair.LEFT : HandPair.RIGHT);
        boolean isThrow = hand.down && !hand.isSpent && hand.downFor < HELD;
        hand.down = false;
        if (GreatPuppetService.has(player)) {
            GreatPuppetService.released(player, hand.side);
            return;
        }
        if (strings.isPaired) {
            // Both were tapped: a web between them.
            strings.isPaired = false;
            if (ReadyHands.puppeteering(player)) {
                strings.cradle(player);
            }
            return;
        }
        PuppetWork.released(player, hand.side, player.isShiftKeyDown());
        if (isThrow && ReadyHands.puppeteering(player)) {
            strings.flick(player, hand);
        }
    }

    private boolean mayThrow(ServerPlayer player, Hand hand) {
        return now(player) >= hand.next && (ReadyHands.free(player) & hand.side) != 0
                && !SpaceMagic.refusesCast(player, player.getData(MagicalAttachments.MAGIC_STATE), MagicContent.PUPPET_STRING);
    }

    private void flick(ServerPlayer player, Hand hand) {
        MagicSkillResolvedStats stats = stats(player);
        if (!mayThrow(player, hand) || !pay(player, stats.manaCost())) {
            return;
        }
        hand.next = now(player) + stats.cooldownTicks();
        int finger = Strand.finger(since(hand.side));
        cast(player, hand, finger, player.getLookAngle(), stats);
        act(player, hand.side, PuppetAct.FLICK, finger);
        sound(player, MagicalSounds.PUPPET_FLICK.get(), 0.7F, 0.95F + 0.05F * finger);
    }

    /** All five, as many of them as there is mana for. */
    private void fan(ServerPlayer player, Hand hand) {
        MagicSkillResolvedStats stats = stats(player);
        if (!mayThrow(player, hand)) {
            return;
        }
        int thrown = 0;
        while (thrown < Strand.FINGERS && pay(player, stats.manaCost())) {
            cast(player, hand, thrown, Strand.fanned(player.getLookAngle(), ReadyPose.right(player.getYRot()), thrown, hand.side == HandPair.RIGHT), stats);
            thrown++;
        }
        if (thrown > 0) {
            hand.next = now(player) + stats.cooldownTicks();
            act(player, hand.side, PuppetAct.FAN, 0);
            sound(player, MagicalSounds.PUPPET_FLICK.get(), 1.0F, 0.75F);
        }
    }

    private long[] since(int side) {
        long[] since = new long[Strand.FINGERS];
        Arrays.fill(since, -1L);
        lines.stream().filter(line -> line.side == side).forEach(line -> since[line.finger] = line.since);
        return since;
    }

    private void cast(ServerPlayer player, Hand hand, int finger, Vec3 way, MagicSkillResolvedStats stats) {
        // The one that finger had is taken back.
        lines.removeIf(line -> line.side == hand.side && line.finger == finger);
        Vec3 eye = player.getEyePosition();
        Vec3 to = TowerGuard.clip(player.level(), eye, eye.add(way.scale(Strand.REACH * Math.sqrt(stats.size()))));
        lines.add(new Line(nextId++, hand.side, finger, now(player), eye, to));
        isTold = false;
    }

    /** For the debug command and the tests: a web now, whatever its clock says. */
    public static void debugCradle(ServerPlayer player) {
        StringService strings = of(player);
        strings.cradleNext = 0L;
        strings.cradle(player);
    }

    /** Cat's Cradle: the strings on the fingers are let go of, and a web goes from between the hands. */
    private void cradle(ServerPlayer player) {
        MagicSkillResolvedStats stats = MagicContent.PUPPET_CRADLE.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.PUPPET_CRADLE.id()));
        if (now(player) < cradleNext || ReadyHands.free(player) != HandPair.BOTH
                || SpaceMagic.refusesCast(player, player.getData(MagicalAttachments.MAGIC_STATE), MagicContent.PUPPET_CRADLE) || !pay(player, stats.manaCost())) {
            return;
        }
        cradleNext = now(player) + stats.cooldownTicks();
        if (!lines.isEmpty()) {
            drop(line -> true);
        }
        com.efkrdnz.magical.entity.puppet.CradleEntity.cast(player, stats);
        act(player, HandPair.BOTH, PuppetAct.CRADLE, 0);
        sound(player, MagicalSounds.PUPPET_WIRE.get(), 1.2F, 0.6F);
        learn(player);
    }

    private void reel(ServerPlayer player, int hands, int out) {
        int moved = 0;
        for (Hand hand : List.of(left, right)) {
            hand.isSpent |= hand.down && (hands & hand.side) != 0;
        }
        for (Line line : lines) {
            if ((hands & line.side) != 0 && line.isHooked()) {
                line.length = Strand.reeled(line.length, out);
                moved |= line.side;
            }
        }
        if (moved != 0) {
            isTold = false;
            act(player, moved, out > 0 ? PuppetAct.PAY_OUT : PuppetAct.REEL, 0);
            sound(player, MagicalSounds.PUPPET_REEL.get(), 0.6F, out > 0 ? 0.8F : 1.1F);
        }
    }

    private void release(ServerPlayer player, int side) {
        if (lines.removeIf(line -> line.side == side)) {
            isTold = false;
            act(player, side, PuppetAct.LET_GO, 0);
            sound(player, MagicalSounds.PUPPET_FLICK.get(), 0.5F, 1.5F);
        }
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, StringService> entry : List.copyOf(WIELDERS.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive() || KinesisService.authority(player.getData(MagicalAttachments.MAGIC_STATE)) != HandBond.MIND
                    || !ReadyHands.puppeteering(player)) {
                letGo(entry.getKey());
            } else {
                entry.getValue().tick(player);
            }
        }
        StringHold.settle();
    }

    private void tick(ServerPlayer player) {
        this.player = player;
        age++;
        if (level != player.serverLevel()) {
            // Nothing it was in has come with it.
            if (level != null) {
                drop(line -> true);
            }
            level = player.serverLevel();
        }
        if (isPaired && left.down && right.down && ++pairedFor == HELD) {
            // Both were held: the ground stands up.
            isPaired = false;
            if (GreatPuppetService.raise(player)) {
                drop(line -> true);
                act(player, HandPair.BOTH, PuppetAct.RAISE, 0);
            }
        }
        for (Hand hand : List.of(left, right)) {
            if (hand.down && ++hand.downFor == HELD && !hand.isSpent) {
                hand.isSpent = true;
                if (lines.stream().noneMatch(line -> line.side == hand.side)) {
                    fan(player, hand);
                } else if (now(player) >= hand.work && PuppetWork.start(this, player, hand.side)) {
                    hand.work = now(player) + PuppetWork.stats(player).cooldownTicks();
                }
            }
        }
        for (Line line : List.copyOf(lines)) {
            line.age++;
            switch (line.state) {
                case FLYING -> StringHold.fly(this, player, line);
                case MISSED -> drop(one -> one == line && line.age >= Strand.HANGS);
                case HOOKED -> drop(one -> one == line && !line.isWhole(player));
            }
        }
        StringCuts.tick(this, player, age);
        StringHold.tick(this, player);
        wires.tick(this, player);
        if (!isTold || age % TELL_EVERY == 0 && !lines.isEmpty()) {
            isTold = true;
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new StrandsPayload(player.getId(), lines.stream().map(Line::row).toList()));
        }
    }

    void drop(Predicate<Line> which) {
        isTold &= !lines.removeIf(which);
    }

    /** One of them is in something now, or in nothing. */
    void changed() {
        isTold = false;
    }

    /** Cut through, so far along it. */
    void cut(ServerPlayer player, Line line, double share) {
        if (lines.remove(line)) {
            isTold = false;
            Vec3 at = line.near(player).lerp(line.far(), share);
            show(player, line, StrandShowPayload.Kind.CUT, share);
            act(player, line.side, PuppetAct.SNAP, line.finger);
            soundAt(player.serverLevel(), at, MagicalSounds.PUPPET_SNAP.get(), 1.0F, 0.9F + 0.2F * player.getRandom().nextFloat());
        }
    }

    // ---- told, and billed ----

    static void act(ServerPlayer player, int hands, PuppetAct act, int finger) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new PuppetActPayload(player.getId(), hands, act.ordinal(), finger));
    }

    static void show(ServerPlayer player, Line line, StrandShowPayload.Kind kind, double share) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new StrandShowPayload(player.getId(), line.id, kind, (float) share));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        soundAt(player.serverLevel(), player.getEyePosition(), sound, volume, pitch);
    }

    static void soundAt(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static MagicSkillResolvedStats stats(ServerPlayer player) {
        return MagicContent.PUPPET_STRING.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.PUPPET_STRING.id()));
    }

    /** Something was cut. */
    void learn(ServerPlayer player) {
        if (now(player) >= nextXp) {
            nextXp = now(player) + XP_EVERY;
            ClassXpService.onSpellCast(player);
        }
    }

    static boolean pay(ServerPlayer player, int mana) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (!MagicSinService.spendManaForSkill(player, state, mana)) {
            com.efkrdnz.magical.magic.MagicCastingService.refuseForMana(player, state, mana);
            return false;
        }
        state.sync(player);
        return true;
    }
}

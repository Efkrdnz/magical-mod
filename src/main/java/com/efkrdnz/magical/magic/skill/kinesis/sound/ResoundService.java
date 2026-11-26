package com.efkrdnz.magical.magic.skill.kinesis.sound;

import com.efkrdnz.magical.entity.resound.ThunderclapEntity;
import com.efkrdnz.magical.magic.ClassXpService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.sound.Barrage;
import com.efkrdnz.magical.magic.kinesis.sound.Crossing;
import com.efkrdnz.magical.magic.kinesis.sound.Cup;
import com.efkrdnz.magical.magic.kinesis.sound.Feedback;
import com.efkrdnz.magical.magic.kinesis.sound.SoundGesture;
import com.efkrdnz.magical.magic.kinesis.sound.ThunderFront;
import com.efkrdnz.magical.magic.physics.SpaceMagic;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisModes;
import com.efkrdnz.magical.magic.sound.Instrument;
import com.efkrdnz.magical.magic.sound.Riff;
import com.efkrdnz.magical.magic.sound.RiffNote;
import com.efkrdnz.magical.network.ResoundHandPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * The Resound stance: the hands make sounds. A button tapped is a snap, kept down it plays the wielder's Riff, and both
 * together are a clap - with, when they are kept down, a sound between the palms that grows until it is let go of.
 */
public final class ResoundService {
    static final double REACH = 48.0D;
    /** With nothing to be aimed at a snap is this far off. */
    private static final double OPEN = 20.0D;
    private static final double SNAP_REACH = 3.5D;
    private static final double OFF_WALL = 0.3D;
    /** Each hand snaps to its own side of what is looked at, so that two of them cross in it. */
    private static final double ASIDE = 0.9D;
    /** The second button within this many ticks of the first is both at once, if the first has snapped by then or not. */
    private static final int TOGETHER = 3;
    /** A button down this long plays. */
    static final int PERFORMS = 10;
    private static final int RGB = 0xF4E6C0;
    private static final int XP_EVERY = 20;
    private static final int REST = 70;
    private static final int BROKEN = 800;
    private static final double BREAK_REACH = 12.0D;
    private static final float BREAK_SHARE = 0.6F;
    private static final float BREAK_OWN = 0.25F;

    private static final Map<UUID, ResoundService> WIELDERS = new HashMap<>();

    /** What leaves a hand when its gesture lands. */
    private interface Left {
        void by(ServerPlayer player);
    }

    private static final class Hand {
        final int side;
        boolean down;
        int downFor;
        boolean plays;
        SoundGesture gesture = SoundGesture.NONE;
        Left left;
        int age;
        int total;
        int price;

        Hand(int side) {
            this.side = side;
        }

        void begin(SoundGesture next, int ticks, int paid, Left what) {
            gesture = next;
            total = ticks;
            price = paid;
            left = what;
            age = 0;
        }

        /** Has not sounded yet. */
        boolean isBegun() {
            return gesture == SoundGesture.SNAP && !plays && left != null;
        }

        void rest() {
            gesture = SoundGesture.NONE;
            left = null;
            plays = false;
        }

        boolean isBusy() {
            return gesture != SoundGesture.NONE || plays;
        }
    }

    private final Hand leftHand = new Hand(HandPair.LEFT);
    private final Hand rightHand = new Hand(HandPair.RIGHT);
    private Barrage barrage = Barrage.NONE;
    private Cup cup = Cup.VOICE;
    private SoundGesture both = SoundGesture.NONE;
    private int bothAge;
    private boolean letGo;
    private double charge;
    private long nextFeedback;
    private long nextBeat;
    private long beat;
    private float owed;
    private long nextXp;
    private long nextSaid;

    private ResoundService() {}

    public static void register() {
        for (MagicSkillDefinition skill : List.of(MagicContent.RESOUND_SNAP, MagicContent.RESOUND_PERFORM, MagicContent.RESOUND_CLAP,
                MagicContent.RESOUND_FEEDBACK, MagicContent.RESOUND_FORK, MagicContent.RESOUND_SHATTER)) {
            new TelekinesisModes.ModeModule(skill, (ctx, player, rung) -> TelekinesisModes.says(player, "message.magical.kinesis.resound")).register();
        }
    }

    // ---- what others ask ----

    /** The hands that are making a sound. */
    public static int hands(ServerPlayer player) {
        ResoundService sound = WIELDERS.get(player.getUUID());
        if (sound == null) {
            return 0;
        }
        return sound.both != SoundGesture.NONE ? HandPair.BOTH
                : (sound.leftHand.isBusy() ? HandPair.LEFT : 0) | (sound.rightHand.isBusy() ? HandPair.RIGHT : 0);
    }

    public static Cup cup(ServerPlayer player) {
        ResoundService sound = WIELDERS.get(player.getUUID());
        return sound == null ? Cup.VOICE : sound.cup;
    }

    public static void forget(UUID id) {
        letGo(id);
        WIELDERS.remove(id);
        BurstService.forget(id);
    }

    public static void clear() {
        WIELDERS.clear();
        BurstService.clear();
    }

    /** The hands are put away. */
    public static void letGo(UUID id) {
        ResoundService sound = WIELDERS.get(id);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(id);
        if (sound == null) {
            return;
        }
        if (player != null) {
            sound.stopped(player);
        }
        sound.stop();
    }

    private void stopped(ServerPlayer player) {
        if (leftHand.isBusy() || rightHand.isBusy() || both != SoundGesture.NONE) {
            stop();
            tell(player, HandPair.BOTH, SoundGesture.NONE, 0.0F);
        }
    }

    private static ResoundService of(ServerPlayer player) {
        return WIELDERS.computeIfAbsent(player.getUUID(), id -> new ResoundService());
    }

    private Hand hand(int side) {
        return side == HandPair.LEFT ? leftHand : rightHand;
    }

    private static long now(ServerPlayer player) {
        return player.serverLevel().getGameTime();
    }

    // ---- the buttons ----

    public static void press(ServerPlayer player, int side) {
        ResoundService sound = of(player);
        Hand hand = sound.hand(side);
        Hand other = sound.hand(HandPair.BOTH & ~side);
        hand.down = true;
        hand.downFor = 0;
        if (sound.both != SoundGesture.NONE || (ReadyHands.free(player) & side) == 0) {
            return;
        }
        if (other.down && other.downFor <= TOGETHER && other.gesture == SoundGesture.SNAP && !other.plays) {
            sound.draw(player, other);
        } else if (other.plays) {
            hand.plays = true;
        } else {
            sound.snap(player, hand);
        }
    }

    /** True for a notch that was a cup's. */
    public static boolean gesture(ServerPlayer player, KinesisGesture gesture) {
        if (gesture == KinesisGesture.LEFT_UP || gesture == KinesisGesture.RIGHT_UP) {
            released(player, gesture);
            return false;
        }
        int notch = gesture == KinesisGesture.FARTHER ? 1 : gesture == KinesisGesture.NEARER ? -1 : 0;
        if (notch == 0 || !ReadyHands.resounding(player)) {
            return false;
        }
        ResoundService sound = of(player);
        sound.cup = sound.cup.step(notch);
        player.displayClientMessage(Component.translatable("message.magical.kinesis.resound.cup." + sound.cup.key()), true);
        return true;
    }

    /** A button is up, whatever else its wielder is at. */
    public static void released(ServerPlayer player, KinesisGesture gesture) {
        ResoundService sound = WIELDERS.get(player.getUUID());
        if (sound != null && (gesture == KinesisGesture.LEFT_UP || gesture == KinesisGesture.RIGHT_UP)) {
            sound.hand(gesture == KinesisGesture.LEFT_UP ? HandPair.LEFT : HandPair.RIGHT).down = false;
        }
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, ResoundService> entry : List.copyOf(WIELDERS.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || KinesisService.authority(player.getData(MagicalAttachments.MAGIC_STATE)) != HandBond.SOUND) {
                forget(entry.getKey());
            } else {
                entry.getValue().tick(player);
            }
        }
        BurstService.tick(server);
    }

    private void tick(ServerPlayer player) {
        if (!ReadyHands.resounding(player)) {
            stopped(player);
            return;
        }
        if (both != SoundGesture.NONE) {
            tickBoth(player);
            return;
        }
        tickHand(player, leftHand);
        tickHand(player, rightHand);
        if ((leftHand.plays || rightHand.plays) && now(player) >= nextBeat) {
            nextBeat = now(player) + Riff.STEP_TICKS;
            play(player);
        }
    }

    private void stop() {
        for (Hand hand : List.of(leftHand, rightHand)) {
            hand.rest();
            hand.down = false;
        }
        both = SoundGesture.NONE;
    }

    private void tickHand(ServerPlayer player, Hand hand) {
        if (hand.gesture != SoundGesture.NONE) {
            hand.age++;
            if (hand.left != null && hand.age >= hand.gesture.lands()) {
                Left what = hand.left;
                hand.left = null;
                what.by(player);
            }
            if (hand.age >= hand.total) {
                hand.gesture = SoundGesture.NONE;
            }
        }
        if (hand.down) {
            hand.downFor++;
            if (!hand.plays && hand.downFor >= PERFORMS && hand.gesture == SoundGesture.NONE && (ReadyHands.free(player) & hand.side) != 0) {
                hand.plays = true;
            }
        } else if (hand.plays) {
            hand.plays = false;
            if (hand.gesture == SoundGesture.NONE) {
                tell(player, hand.side, SoundGesture.NONE, 0.0F);
            }
        }
    }

    // ---- the snap ----

    private void snap(ServerPlayer player, Hand hand) {
        MagicSkillResolvedStats stats = stats(player, MagicContent.RESOUND_SNAP);
        if (refused(player, MagicContent.RESOUND_SNAP) || !pay(player, stats.manaCost())) {
            return;
        }
        barrage = barrage.snap(hand.side, now(player));
        Barrage made = barrage;
        hand.begin(SoundGesture.SNAP, Math.max(SoundGesture.SNAP.lands() + 3, stats.cooldownTicks()), stats.manaCost(), wielder -> snapped(wielder, hand.side, made, stats));
        tell(player, hand.side, SoundGesture.SNAP, 0.0F);
    }

    private void snapped(ServerPlayer player, int side, Barrage made, MagicSkillResolvedStats stats) {
        ServerLevel level = player.serverLevel();
        sound(level, player.getEyePosition(), MagicalSounds.RESOUND_SNAP.get(), 1.0F, made.pitch());
        if (Parry.made(player, side, stats)) {
            return;
        }
        Vec3 at = beside(player, aim(player, REACH * cup.range()), side == HandPair.RIGHT ? ASIDE : -ASIDE);
        double reach = SNAP_REACH * Math.sqrt(stats.size()) * cup.spread() * made.reach();
        BurstService.loose(player, new BurstService.Sound(side, at, reach, stats.damage() * made.share() * cup.share(), made.isAccent() ? 0.7D : 0.0D,
                Crossing.TIMES, made.note(), made.isAccent() ? 0xFFD98A : RGB, MagicContent.RESOUND_SNAP));
        sound(level, at, MagicalSounds.RESOUND_BURST.get(), made.isAccent() ? 2.0F : 1.2F, made.isAccent() ? 0.8F : made.pitch());
        if (made.isAccent()) {
            ApexQuake.shake(level, at, 0.2D, 20.0D, 6);
        }
    }

    /** What is looked at: the middle of a body, a hand's breadth off a wall, or somewhere in the open. */
    static Vec3 aim(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Entity body = KinesisService.entityAt(player, range, entity -> entity instanceof LivingEntity && entity.isAlive());
        Vec3 at;
        if (body != null) {
            at = body.getBoundingBox().getCenter();
        } else {
            BlockHitResult wall = KinesisService.blockRay(player, range);
            at = wall.getType() == HitResult.Type.MISS ? eye.add(look.scale(Math.min(range, OPEN)))
                    : wall.getLocation().add(Vec3.atLowerCornerOf(wall.getDirection().getUnitVec3i()).scale(OFF_WALL));
        }
        return TowerGuard.clip(player.level(), eye, at);
    }

    /** So far to the right of there, or as far as there is room. */
    static Vec3 beside(ServerPlayer player, Vec3 at, double right) {
        Vec3 to = at.add(ReadyPose.right(player.getYRot()).scale(right));
        BlockHitResult wall = player.level().clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return wall.getType() == HitResult.Type.MISS ? to : at.lerp(wall.getLocation(), 0.7D);
    }

    // ---- the riff ----

    private void play(ServerPlayer player) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (refused(player, MagicContent.RESOUND_PERFORM)) {
            leftHand.down = false;
            rightHand.down = false;
            return;
        }
        MagicSkillResolvedStats stats = stats(player, MagicContent.RESOUND_PERFORM);
        Riff riff = state.sound().riff();
        int slot = riff.slotAt(beat++);
        Instrument instrument = riff.instrument(slot);
        if (instrument == null) {
            return;
        }
        boolean chord = leftHand.plays && rightHand.plays;
        for (Hand hand : List.of(leftHand, rightHand)) {
            if (!hand.plays) {
                continue;
            }
            int pitch = chord && hand.side == HandPair.RIGHT ? Performance.above(riff.pitch(slot)) : riff.pitch(slot);
            RiffNote written = RiffNote.resolve(instrument, pitch, riff.amplitude());
            owed += written.mana() * Performance.PRICE * stats.costScale();
            int whole = (int) Math.floor(owed);
            owed -= whole;
            if (whole > 0 && !billed(player, state, whole)) {
                continue;
            }
            RiffNote note = Performance.note(written, stats.damage() / MagicContent.RESOUND_PERFORM.baseDamage(), cup);
            SoundGesture gesture = SoundGesture.of(instrument.family());
            hand.begin(gesture, Riff.STEP_TICKS, 0, wielder -> {
                Performance.heard(wielder, note);
                Performance.leaves(wielder, hand.side, note, cup, chord);
            });
            tell(player, hand.side, gesture, 0.0F);
        }
    }

    private boolean billed(ServerPlayer player, PlayerMagicState state, int mana) {
        if (MagicSinService.spendManaForSkill(player, state, mana)) {
            state.sync(player);
            return true;
        }
        if (now(player) >= nextSaid) {
            nextSaid = now(player) + 20;
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
        }
        return false;
    }

    // ---- the clap ----

    private void enter(ServerPlayer player, SoundGesture next) {
        both = next;
        bothAge = 0;
        tell(player, HandPair.BOTH, next, (float) charge);
    }

    /** What the first hand has already paid for a snap that has not sounded is taken off the price of it. */
    private void draw(ServerPlayer player, Hand first) {
        int paid = first.isBegun() ? first.price : 0;
        if (!pay(player, Math.max(0, stats(player, MagicContent.RESOUND_CLAP).manaCost() - paid))) {
            return;
        }
        first.rest();
        letGo = false;
        charge = 0.0D;
        barrage = Barrage.NONE;
        enter(player, SoundGesture.DRAW);
    }

    private void tickBoth(ServerPlayer player) {
        bothAge++;
        letGo |= !leftHand.down || !rightHand.down;
        switch (both) {
            case DRAW -> {
                if (bothAge >= Feedback.APART) {
                    if (letGo || now(player) < nextFeedback) {
                        enter(player, SoundGesture.CLAP);
                    } else {
                        enter(player, SoundGesture.RING);
                    }
                }
            }
            case RING -> ring(player);
            default -> {
                if (bothAge == SoundGesture.CLAP.lands()) {
                    clapped(player);
                }
                if (bothAge >= SoundGesture.CLAP.total()) {
                    both = SoundGesture.NONE;
                }
            }
        }
    }

    private void ring(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (Feedback.strikes(bothAge)) {
            float strain = Feedback.strain(bothAge);
            sound(level, player.getEyePosition(), MagicalSounds.RESOUND_BOUNCE.get(), 0.5F + Feedback.charge(bothAge) + strain, Feedback.pitch(bothAge));
            if (Feedback.charge(bothAge) > 0.5F) {
                ApexQuake.shake(level, player.position(), 0.04D + 0.12D * strain, 10.0D, 3);
            }
        }
        boolean isDry = bothAge % 20 == 0 && !pay(player, stats(player, MagicContent.RESOUND_FEEDBACK).manaCost());
        if (bothAge >= Feedback.BREAKS) {
            broke(player);
        } else if (letGo || isDry) {
            charge = Feedback.charge(bothAge);
            enter(player, SoundGesture.CLAP);
        }
    }

    private void clapped(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        MagicSkillResolvedStats clap = stats(player, MagicContent.RESOUND_CLAP);
        MagicSkillResolvedStats thunder = stats(player, MagicContent.RESOUND_FEEDBACK);
        float damage = ThunderFront.damage(clap.damage(), thunder.damage(), charge) * cup.share();
        ThunderclapEntity.loose(player, charge, cup, charge > 0.0D ? thunder : clap, damage);
        if (charge > ThunderFront.WARNS) {
            nextFeedback = now(player) + thunder.cooldownTicks();
            ReadyHands.spend(player, HandPair.BOTH, (int) (SoundGesture.CLAP.total() + REST * charge), false);
        }
        sound(level, player.getEyePosition(), MagicalSounds.RESOUND_CLAP.get(), 1.6F + (float) charge, 1.1F - 0.35F * (float) charge);
    }

    /** It was held too long: it breaks in the hands. */
    private void broke(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        MagicSkillResolvedStats stats = stats(player, MagicContent.RESOUND_FEEDBACK);
        stop();
        nextFeedback = now(player) + stats.cooldownTicks();
        Vec3 at = player.getEyePosition().add(player.getLookAngle());
        ReadyHands.spend(player, HandPair.BOTH, BROKEN, true);
        BurstService.loose(player, new BurstService.Sound(0, at, BREAK_REACH, stats.damage() * BREAK_SHARE, 1.8D, 1.0F, 2, 0xFFB35A, MagicContent.RESOUND_FEEDBACK));
        sound(level, at, MagicalSounds.RESOUND_BREAK.get(), 3.0F, 1.0F);
        ApexQuake.shake(level, at, 0.6D, 32.0D, 14);
        player.displayClientMessage(Component.translatable("message.magical.kinesis.resound.broke"), true);
        float own = Math.min(stats.damage() * BREAK_OWN, player.getHealth() + player.getAbsorptionAmount() - 1.0F);
        if (own > 0.0F) {
            player.hurtServer(level, level.damageSources().magic(), own);
        }
        KinesisService.impel(player, player.getLookAngle().scale(-0.9D).add(0.0D, 0.45D, 0.0D));
        tell(player, HandPair.BOTH, SoundGesture.NONE, 0.0F);
    }

    // ---- told, and billed ----

    private void tell(ServerPlayer player, int hands, SoundGesture gesture, float charge) {
        boolean plays = hands != HandPair.BOTH && hand(hands).plays;
        int total = hands != HandPair.BOTH && gesture != SoundGesture.NONE ? hand(hands).total : gesture.total();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new ResoundHandPayload(player.getId(), hands, gesture.ordinal(), total, plays, charge));
    }

    static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static MagicSkillResolvedStats stats(ServerPlayer player, MagicSkillDefinition skill) {
        return skill.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(skill.id()));
    }

    /** Something was struck. */
    public static void learn(ServerPlayer player) {
        ResoundService sound = of(player);
        if (now(player) >= sound.nextXp) {
            sound.nextXp = now(player) + XP_EVERY;
            ClassXpService.onSpellCast(player);
        }
    }

    /** There is no air for it to be heard in. */
    private static boolean refused(ServerPlayer player, MagicSkillDefinition skill) {
        return SpaceMagic.refusesCast(player, player.getData(MagicalAttachments.MAGIC_STATE), skill);
    }

    static boolean pay(ServerPlayer player, int mana) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (!MagicSinService.spendManaForSkill(player, state, mana)) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return false;
        }
        state.sync(player);
        return true;
    }

    // ---- for a capture ----

    /** A clap with this much in it, as if it had been held that long. */
    public static void debugClap(ServerPlayer player, double charge) {
        ResoundService sound = of(player);
        sound.charge = Math.max(0.0D, Math.min(1.0D, charge));
        sound.enter(player, SoundGesture.CLAP);
    }
}

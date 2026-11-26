package com.efkrdnz.magical.magic.skill.kinesis.steel;

import com.efkrdnz.magical.entity.steel.HurledWeaponEntity;
import com.efkrdnz.magical.magic.ClassXpService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.Brawl;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandCombo;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.Strike;
import com.efkrdnz.magical.magic.kinesis.steel.Cut;
import com.efkrdnz.magical.magic.kinesis.steel.LongCut;
import com.efkrdnz.magical.magic.kinesis.steel.Swordhand;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.skill.kinesis.BrawlService;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisModes;
import com.efkrdnz.magical.magic.sword.SwordService;
import com.efkrdnz.magical.magic.sword.rack.SwordArms;
import com.efkrdnz.magical.network.SwordhandArmsPayload;
import com.efkrdnz.magical.network.SwordhandCutPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * The Swordhand stance: each hand has a racked weapon in it, lent by the formation ({@code SwordService.lend}), and a
 * button swings it as its kind is swung ({@link Cut}). With no weapon in a hand its button is Brawl's.
 */
public final class SwordhandService {
    private static final int XP_EVERY = 20;
    private static final int TELL_EVERY = 40;
    private static final double LUNGE_SPEED = 1.25D;
    /** Both buttons within so many ticks are one thing, held up no shorter and no longer than this. */
    private static final int TOGETHER = 3;
    private static final int HAILED = 4;
    private static final int HAILS = 10;
    private static final String SAID = "message.magical.kinesis.swordhand";

    private static final Map<UUID, SwordhandService> WIELDERS = new HashMap<>();

    private static final class Hand {
        final int side;
        int sword = -1;
        ItemStack arm = ItemStack.EMPTY;
        WeaponKind kind = WeaponKind.SWORD;
        HurledWeaponEntity hurled;
        boolean down;
        int downFor;
        Cut cut = Cut.NONE;
        int age;
        int total;

        Hand(int side) {
            this.side = side;
        }

        boolean isArmed() {
            return sword >= 0 && !arm.isEmpty();
        }

        boolean isBusy() {
            return cut != Cut.NONE && cut != Cut.TAKE;
        }

        void rest() {
            cut = Cut.NONE;
            age = 0;
        }
    }

    private final Hand leftHand = new Hand(HandPair.LEFT);
    private final Hand rightHand = new Hand(HandPair.RIGHT);
    private HandCombo combo = HandCombo.NOTHING;
    private SwordHost host;
    private SwordLongCut grown;
    private GroundSword ground;
    /** The number of a sword made of ground: in both hands, the right before the left. */
    private static final int GROUND = 30;
    private boolean untold = true;
    private boolean isShown;
    private int age;
    private long nextLunge;
    private long nextXp;

    private SwordhandService() {}

    public static void register() {
        for (MagicSkillDefinition skill : List.of(MagicContent.SWORDHAND_CUT, MagicContent.SWORDHAND_CATCH, MagicContent.SWORDHAND_HOST,
                MagicContent.SWORDHAND_LONG_CUT, MagicContent.SWORDHAND_DRAW, MagicContent.SWORDHAND_PINCUSHION)) {
            new TelekinesisModes.ModeModule(skill, (ctx, player, rung) -> TelekinesisModes.says(player, SAID)).register();
        }
    }

    // ---- what others ask ----

    /** The hands in the middle of a swing. */
    public static int hands(ServerPlayer player) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        return wielder == null ? 0 : wielder.busy();
    }

    private int busy() {
        return (leftHand.isBusy() ? HandPair.LEFT : 0) | (rightHand.isBusy() ? HandPair.RIGHT : 0);
    }

    /** The weapon in that hand, or empty. */
    public static ItemStack arm(ServerPlayer player, int side) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        return wielder == null || wielder.hand(side).sword < 0 ? ItemStack.EMPTY : wielder.hand(side).arm;
    }

    public static void forget(UUID id) {
        letGo(id);
        Guests.forget(id);
        DrawnTraits.forget(id);
        WIELDERS.remove(id);
    }

    public static void clear() {
        List.copyOf(WIELDERS.keySet()).forEach(SwordhandService::forget);
        Guests.clear();
        BladeCatch.clear();
        SwordDraws.clear();
        SwordPins.clear();
    }

    /** The hands are put away: what they hold goes back into the formation. */
    public static void letGo(UUID id) {
        SwordhandService wielder = WIELDERS.get(id);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(id);
        if (wielder != null) {
            wielder.stopped(player);
        }
    }

    /** The stance has been chosen, or the hands called out in it: the swords with them. */
    public static void entered(ServerPlayer player) {
        WIELDERS.computeIfAbsent(player.getUUID(), id -> new SwordhandService());
        calls(player);
    }

    private static boolean calls(ServerPlayer player) {
        if (wields(player)) {
            return false;
        }
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (state.swordArray().drawn()) {
            return false;
        }
        SwordService.refreshRack(player, state);
        if (SwordService.swords(state) <= 0) {
            player.displayClientMessage(Component.translatable("message.magical.sword_rack_empty"), true);
            return false;
        }
        return SwordService.payFor(player, state, MagicContent.CALL_THE_BLADE, -1) && SwordService.draw(player, state);
    }

    // ---- a sword of ground ----

    /** Whether both hands are on a sword of ground. */
    public static boolean wields(ServerPlayer player) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        return wielder != null && wielder.ground != null;
    }

    /** Ground has been made a sword of, and both hands take it up; {@code theirs} are the blocks that are this wielder's for good. */
    public static boolean wield(ServerPlayer player, List<BlockState> states, BitSet theirs) {
        if (wields(player) || states.isEmpty()) {
            return false;
        }
        SwordhandService wielder = WIELDERS.computeIfAbsent(player.getUUID(), id -> new SwordhandService());
        wielder.stopped(player);
        wielder.ground = new GroundSword(player, states, theirs);
        ReadyHands.choose(player, HandStance.SWORDHAND);
        player.displayClientMessage(Component.translatable(SAID + ".ground", wielder.ground.stack.getHoverName()), true);
        return true;
    }

    private boolean holdsGround(ServerPlayer player) {
        return ground.isHere(player) && (ground.isNew(player) || isAble(player, rightHand) && isAble(player, leftHand));
    }

    private void groundBreaks(ServerPlayer player) {
        GroundSword broken = ground;
        ground = null;
        for (Hand hand : List.of(rightHand, leftHand)) {
            if (hand.sword == GROUND) {
                drop(hand);
            }
            ends(player, hand);
        }
        broken.breaks(player);
    }

    /** It is in the right hand, and the left has its share of it. */
    private void keepGround(ServerPlayer player) {
        if (rightHand.sword != GROUND) {
            rightHand.sword = GROUND;
            rightHand.arm = ground.stack;
            rightHand.kind = WeaponKind.GROUND;
            tellArms(player);
            begin(player, rightHand, Cut.TAKE, Cut.TAKE.total(WeaponKind.SWORD, 1.0D));
        }
    }

    // ---- the swords there are: the formation's, and the guests after them ----

    /** Those that are with the wielder and in nobody's hand. */
    static int present(ServerPlayer player) {
        return SwordService.presentMask(player, player.getData(MagicalAttachments.MAGIC_STATE)) | Guests.presentMask(player);
    }

    static boolean lend(ServerPlayer player, int sword) {
        return Guests.isGuest(sword) ? Guests.lend(player, sword) : SwordService.lend(player, player.getData(MagicalAttachments.MAGIC_STATE), sword);
    }

    static void takeBack(ServerPlayer player, int sword) {
        if (Guests.isGuest(sword)) {
            Guests.takeBack(player, sword);
        } else {
            SwordService.takeBack(player, sword);
        }
    }

    static boolean isLent(ServerPlayer player, int sword) {
        return Guests.isGuest(sword) ? Guests.isLent(player, sword) : SwordService.isLent(player, player.getData(MagicalAttachments.MAGIC_STATE), sword);
    }

    /** One that has been spent: a guest is gone, another on its clock. */
    static void sendAway(ServerPlayer player, int sword) {
        if (Guests.isGuest(sword)) {
            Guests.end(player, sword);
        } else {
            SwordService.sendAway(player, player.getData(MagicalAttachments.MAGIC_STATE), sword);
        }
    }

    static ItemStack armOf(ServerPlayer player, int sword) {
        return Guests.isGuest(sword) ? Guests.arm(player, sword) : SwordArms.arm(player, player.getData(MagicalAttachments.MAGIC_STATE), sword);
    }

    private Hand hand(int side) {
        return side == HandPair.LEFT ? leftHand : rightHand;
    }

    private static long now(ServerPlayer player) {
        return player.serverLevel().getGameTime();
    }

    // ---- the buttons ----

    public static void press(ServerPlayer player, int side) {
        SwordhandService wielder = WIELDERS.computeIfAbsent(player.getUUID(), id -> new SwordhandService());
        Hand hand = wielder.hand(side);
        hand.down = true;
        hand.downFor = 0;
        if (wielder.ground != null) {
            if ((ReadyHands.free(player) & HandPair.BOTH) == HandPair.BOTH && wielder.rightHand.sword == GROUND) {
                wielder.swing(player, wielder.rightHand, side);
                wielder.begin(player, wielder.leftHand, Cut.FOLLOW, wielder.rightHand.total);
            }
            return;
        }
        if (wielder.together(player, hand)) {
            return;
        }
        if ((ReadyHands.free(player) & side) == 0) {
            return;
        }
        if (hand.hurled != null) {
            hand.hurled.recall();
        } else if (!hand.isArmed()) {
            PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
            boolean isSheathed = !state.swordArray().drawn() && SwordArms.rackedMask(player, state) != 0;
            if (!isSheathed) {
                BrawlService.press(player, side);
            } else {
                calls(player);
            }
        } else if (hand.kind.isDrawn()) {
            wielder.aim(player, hand);
        } else {
            wielder.swing(player, hand, side);
        }
    }

    /** True for a notch that was this stance's. */
    public static boolean gesture(ServerPlayer player, KinesisGesture gesture) {
        released(player, gesture);
        int notch = gesture == KinesisGesture.FARTHER ? 1 : gesture == KinesisGesture.NEARER ? -1 : 0;
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        if (notch == 0 || wielder == null || !ReadyHands.swordhanding(player)) {
            return false;
        }
        if (wielder.ground != null) {
            return true;
        }
        boolean both = !wielder.rightHand.down && !wielder.leftHand.down;
        for (Hand hand : List.of(wielder.rightHand, wielder.leftHand)) {
            if (both || hand.down) {
                wielder.next(player, hand, notch);
            }
        }
        return true;
    }

    /** A button is up, whatever else its wielder is at. */
    public static void released(ServerPlayer player, KinesisGesture gesture) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        if (wielder != null && (gesture == KinesisGesture.LEFT_UP || gesture == KinesisGesture.RIGHT_UP)) {
            wielder.hand(gesture == KinesisGesture.LEFT_UP ? HandPair.LEFT : HandPair.RIGHT).down = false;
        }
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        Guests.tick(server);
        SwordPins.tick();
        BladeCatch.tick();
        for (Map.Entry<UUID, SwordhandService> entry : List.copyOf(WIELDERS.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !KinesisService.bonds(player.getData(MagicalAttachments.MAGIC_STATE)).has(HandBond.STEEL)) {
                forget(entry.getKey());
            } else if (ReadyHands.swordhanding(player)) {
                entry.getValue().tick(player);
            } else {
                entry.getValue().stopped(player);
                WIELDERS.remove(entry.getKey());
            }
        }
    }

    private void tick(ServerPlayer player) {
        // Before the hands take anything: what a formation that was renumbered makes of it is nobody's.
        if (host != null && !host.tick()) {
            dismissed();
        }
        if (grown != null) {
            growing(player);
        }
        if (ground != null && !holdsGround(player)) {
            groundBreaks(player);
        }
        // Both give back before either takes: a formation that was renumbered would hand one sword to the two of them.
        for (Hand hand : List.of(rightHand, leftHand)) {
            gives(player, hand);
        }
        for (Hand hand : List.of(rightHand, leftHand)) {
            keep(player, hand);
        }
        for (Hand hand : List.of(rightHand, leftHand)) {
            tickHand(player, hand);
        }
        if (untold || ++age % TELL_EVERY == 0) {
            tellArms(player);
        }
    }

    private void dismissed() {
        if (host != null) {
            host.end();
            host = null;
        }
    }

    /** Everything back where it was. */
    private void stopped(ServerPlayer player) {
        dismissed();
        if (grown != null) {
            grown.end();
            grown = null;
        }
        if (ground != null) {
            GroundSword broken = ground;
            ground = null;
            rightHand.sword = -1;
            if (player != null) {
                broken.breaks(player);
            }
        }
        for (Hand hand : List.of(rightHand, leftHand)) {
            hand.rest();
            hand.down = false;
            if (player != null) {
                takeBack(player, hand.sword);
            }
            drop(hand);
        }
        combo = HandCombo.NOTHING;
        if (isShown && player != null && !player.hasDisconnected()) {
            tellArms(player);
        }
    }

    private void drop(Hand hand) {
        hand.sword = -1;
        hand.arm = ItemStack.EMPTY;
        if (hand.hurled != null) {
            hand.hurled.discard();
            hand.hurled = null;
        }
        untold = true;
    }

    private boolean isAble(ServerPlayer player, Hand hand) {
        return (ReadyHands.wellBut(player, busy()) & hand.side) != 0;
    }

    private void gives(ServerPlayer player, Hand hand) {
        if (hand.sword >= 0 && hand.sword != GROUND && (!isAble(player, hand) || !isLent(player, hand.sword))) {
            takeBack(player, hand.sword);
            drop(hand);
            ends(player, hand);
        }
    }

    /** A hand that may have a sword has one, and what it has is what is in the rack. */
    private void keep(ServerPlayer player, Hand hand) {
        if (ground != null) {
            keepGround(player);
            return;
        }
        if (hand.sword < 0 && !hand.isBusy() && isAble(player, hand)) {
            int present = present(player);
            if (present != 0) {
                takes(player, hand, Integer.numberOfTrailingZeros(present));
            }
        }
        if (hand.sword >= 0) {
            ItemStack arm = armOf(player, hand.sword);
            if (!ItemStack.matches(arm, hand.arm)) {
                hand.arm = arm.copy();
                hand.kind = SwordWeapons.kind(arm);
                untold = true;
            }
        }
        if (hand.hurled != null && hand.hurled.isRemoved()) {
            hand.hurled = null;
            untold = true;
            sound(player, MagicalSounds.SWORDHAND_DRAW.get(), 0.7F, 1.3F);
        }
    }

    private boolean takes(ServerPlayer player, Hand hand, int sword) {
        if (hand(HandPair.BOTH & ~hand.side).sword == sword || !lend(player, sword)) {
            return false;
        }
        hand.sword = sword;
        hand.arm = armOf(player, sword).copy();
        hand.kind = SwordWeapons.kind(hand.arm);
        untold = true;
        tellArms(player);
        begin(player, hand, Cut.TAKE, Cut.TAKE.total(hand.kind, 1.0D));
        sound(player, MagicalSounds.SWORDHAND_DRAW.get(), 0.6F, 0.95F + 0.1F * player.getRandom().nextFloat());
        return true;
    }

    /** The next weapon of those that are with the wielder. */
    private void next(ServerPlayer player, Hand hand, int notch) {
        int present = present(player);
        if (hand.sword < 0 || hand.isBusy() || hand.hurled != null || present == 0) {
            return;
        }
        int sword = hand.sword;
        do {
            sword = Math.floorMod(sword + notch, Integer.SIZE);
        } while ((present & 1 << sword) == 0);
        int old = hand.sword;
        if (takes(player, hand, sword)) {
            takeBack(player, old);
            player.displayClientMessage(Component.translatable(SAID + (hand.side == HandPair.LEFT ? ".left" : ".right"), hand.arm.getHoverName()), true);
        }
    }

    private void tickHand(ServerPlayer player, Hand hand) {
        if (hand.down) {
            hand.downFor++;
        }
        if (hand.cut == Cut.NONE) {
            if (hand.down && hand.downFor >= Swordhand.RAISES && hand.kind == WeaponKind.POLE && hand.isArmed() && hand.hurled == null
                    && (ReadyHands.free(player) & hand.side) != 0) {
                begin(player, hand, Cut.RAISE, Cut.RAISE.total(hand.kind, 1.0D));
            }
            return;
        }
        hand.age++;
        switch (hand.cut) {
            case RAISE -> {
                if (!hand.down && hand.age >= Swordhand.RAISED) {
                    if (pay(player, Cut.HURL.price() * stats(player).manaCost())) {
                        begin(player, hand, Cut.HURL, Cut.HURL.total(hand.kind, 1.0D));
                        follows(Cut.HURL.lands());
                        return;
                    }
                    hand.age = hand.total;
                }
            }
            case HURL -> {
                if (hand.age == Cut.HURL.lands()) {
                    hand.hurled = HurledWeaponEntity.hurl(player, hand.side, hand.arm, stats(player), rung(player));
                    untold = true;
                    sound(player, MagicalSounds.SWORDHAND_THRUST.get(), 1.0F, 0.8F);
                }
            }
            case AIM -> {
                if (!hand.down || hand.age >= hand.total) {
                    loose(player, hand);
                    return;
                }
            }
            case HAIL -> {
                if (hand(HandPair.BOTH & ~hand.side).cut != Cut.HAIL) {
                    ends(player, hand);
                    return;
                }
                if (hand.age >= HAILS && leftHand.down && rightHand.down && grows(player)) {
                    return;
                }
                if (hand.age >= HAILED && (!leftHand.down && !rightHand.down || hand.age >= HAILS)) {
                    for (Hand each : List.of(rightHand, leftHand)) {
                        begin(player, each, Cut.COMMAND, Cut.COMMAND.total(each.kind, 1.0D));
                    }
                    return;
                }
            }
            case GROW, FALL, FOLLOW -> {
            }
            case FINISH -> {
                if ((FinishService.hands(player) & hand.side) == 0) {
                    ends(player, hand);
                    return;
                }
            }
            case COMMAND -> {
                // One of the two says it for both.
                if (hand == rightHand && hand.age == Cut.COMMAND.lands()) {
                    orders(player);
                }
            }
            default -> {
                if (hand.cut.isOpen(hand.age)) {
                    SwordCuts.clear(swingOf(player, hand));
                }
                if (hand.cut.strikes(hand.age)) {
                    lands(player, hand);
                    if (hand.cut == Cut.NONE) {
                        return;
                    }
                }
            }
        }
        if (hand.age >= hand.total) {
            ends(player, hand);
        }
    }

    private void ends(ServerPlayer player, Hand hand) {
        Cut with = hand.cut == Cut.AIM ? Cut.STRING : hand.cut == Cut.HAIL || hand.cut == Cut.GROW ? hand.cut : null;
        boolean isTold = hand.cut.isHeld();
        hand.rest();
        if (isTold) {
            tellCut(player, hand.side, Cut.NONE, 0, 0.0F);
        }
        Hand other = hand(HandPair.BOTH & ~hand.side);
        if (with != null && other.cut == with) {
            ends(player, other);
        }
    }

    // ---- the swing ----

    private void swing(ServerPlayer player, Hand hand, int side) {
        boolean isLunging = player.isSprinting() && now(player) >= nextLunge;
        HandCombo.Read read = combo.press(side, now(player), isLunging);
        Cut cut = Cut.of(read.strike(), hand.kind);
        MagicSkillResolvedStats stats = stats(player);
        if (!pay(player, cut.price() * stats.manaCost())) {
            return;
        }
        combo = read.next();
        follows(cut.lands());
        begin(player, hand, cut, cut.total(hand.kind, stats.cooldownTicks() / (double) Math.max(1, MagicContent.SWORDHAND_CUT.baseCooldownTicks())));
        if (read.strike() == Strike.LUNGE) {
            nextLunge = now(player) + Swordhand.LUNGE_EVERY;
            Vec3 ahead = BrawlService.flat(player.getLookAngle());
            if (!player.isPassenger()) {
                KinesisService.impel(player, ahead.scale(LUNGE_SPEED).add(0.0D, 0.12D, 0.0D));
            }
        }
        boolean isHeavy = hand.kind.pace() > 1.1D || cut == Cut.SWEEP || cut == Cut.RISING;
        SoundEvent sound = cut.isStraight() ? MagicalSounds.SWORDHAND_THRUST.get() : isHeavy ? MagicalSounds.SWORDHAND_HEAVY.get() : MagicalSounds.SWORDHAND_LIGHT.get();
        sound(player, sound, 0.8F + 0.08F * rung(player), 1.15F - 0.06F * rung(player) + 0.1F * player.getRandom().nextFloat());
    }

    private SwordCuts.Swing swingOf(ServerPlayer player, Hand hand) {
        return new SwordCuts.Swing(player, hand.side, hand.cut, hand.kind, hand.arm, stats(player), rung(player));
    }

    private void lands(ServerPlayer player, Hand hand) {
        double fallen = hand.cut == Cut.SLAM && !player.onGround() ? player.fallDistance : 0.0D;
        if (SwordCuts.land(swingOf(player, hand), fallen)) {
            learn(player);
            if (hand.sword == GROUND && !ground.struck()) {
                groundBreaks(player);
            }
            if (fallen > Brawl.PLUNGE_FROM) {
                // As a mace does: what it lands on is what the fall was for.
                player.fallDistance = 0.0F;
            }
        }
    }

    // ---- both hands ----

    /** The second of two buttons pressed as one: what the first had begun is not made. */
    private boolean together(ServerPlayer player, Hand hand) {
        Hand other = hand(HandPair.BOTH & ~hand.side);
        boolean isBegun = other.cut == Cut.AIM || other.cut.isSwing() && other.age < other.cut.lands();
        boolean isIdle = !hand.isBusy() || hand.cut == Cut.STRING && other.cut == Cut.AIM;
        if (!other.down || !isBegun || other.age > TOGETHER || !isIdle || !hand.isArmed() || hand.hurled != null || other.hurled != null
                || (ReadyHands.wellBut(player, busy()) & HandPair.BOTH) != HandPair.BOTH
                || !KinesisService.bonds(player.getData(MagicalAttachments.MAGIC_STATE)).has(MagicContent.SWORDHAND_HOST.id().getPath())) {
            return false;
        }
        combo = HandCombo.NOTHING;
        for (Hand each : List.of(rightHand, leftHand)) {
            begin(player, each, Cut.HAIL, Cut.HAIL.total(each.kind, 1.0D));
        }
        sound(player, MagicalSounds.SWORDHAND_DRAW.get(), 0.7F, 1.15F);
        return true;
    }

    /** The Host is called, or told again what to do. */
    private void orders(ServerPlayer player) {
        if (host == null) {
            host = SwordHost.call(player);
            if (host != null) {
                learn(player);
            }
        } else if (!host.again()) {
            dismissed();
        }
    }

    private void follows(int lands) {
        if (host != null) {
            host.follows(lands);
        }
    }

    // ---- all of them in one ----

    private boolean grows(ServerPlayer player) {
        if (!SwordLongCut.mayBegin(player) || !pay(player, SwordLongCut.stats(player).manaCost())) {
            return false;
        }
        // The swords of the Host go into it as well.
        dismissed();
        List<ItemStack> held = new ArrayList<>();
        for (Hand each : List.of(rightHand, leftHand)) {
            if (each.isArmed()) {
                held.add(each.arm.copy());
            }
        }
        grown = SwordLongCut.begin(player, held);
        for (Hand each : List.of(rightHand, leftHand)) {
            begin(player, each, Cut.GROW, Cut.GROW.total(each.kind, 1.0D));
        }
        learn(player);
        return true;
    }

    private void growing(ServerPlayer player) {
        if (rightHand.cut != Cut.GROW || leftHand.cut != Cut.GROW || !isAble(player, rightHand) || !isAble(player, leftHand) || !grown.holds()) {
            grown.end();
            grown = null;
            for (Hand each : List.of(rightHand, leftHand)) {
                if (each.cut == Cut.GROW) {
                    ends(player, each);
                }
            }
        } else if (!rightHand.down || !leftHand.down || !grown.tick()) {
            falls(player);
        }
    }

    private void falls(ServerPlayer player) {
        int total = grown.fall();
        grown = null;
        for (Hand each : List.of(rightHand, leftHand)) {
            if (each.sword >= 0) {
                sendAway(player, each.sword);
            }
            drop(each);
            begin(player, each, Cut.FALL, total);
        }
        ReadyHands.spend(player, HandPair.BOTH, LongCut.RESTS, false);
        learn(player);
    }

    /** Whether one of the Host has met this blow. */
    static boolean interposes(ServerPlayer player, LivingEntity attacker) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        return wielder != null && wielder.host != null && wielder.host.interposes(attacker);
    }

    /** Both palms on an edge. */
    static void claps(ServerPlayer player) {
        SwordhandService wielder = WIELDERS.computeIfAbsent(player.getUUID(), id -> new SwordhandService());
        for (Hand each : List.of(wielder.rightHand, wielder.leftHand)) {
            wielder.begin(player, each, Cut.CATCH, Cut.CATCH.total(each.kind, 1.0D));
        }
    }

    /** Whether what is in that hand has an edge to finish a body with. */
    public static boolean hasEdge(ServerPlayer player, int side) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        Hand hand = wielder == null ? null : wielder.hand(side);
        return hand != null && hand.isArmed() && hand.hurled == null && hand.kind.hasEdge();
    }

    /** How long the blade in this hand is, as its swing has it; a plain sword's for an empty one. */
    public static double blade(ServerPlayer player, int side) {
        ItemStack arm = arm(player, side);
        return SwordWeapons.blade(arm.isEmpty() ? new ItemStack(net.minecraft.world.item.Items.IRON_SWORD) : arm, rung(player), stats(player).size());
    }

    /** These hands are at a body that dies of their swords, until it has. */
    public static void finishes(ServerPlayer player, int hands) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        if (wielder == null) {
            return;
        }
        wielder.combo = HandCombo.NOTHING;
        for (Hand each : List.of(wielder.rightHand, wielder.leftHand)) {
            if ((hands & each.side) != 0 && each.cut != Cut.FINISH) {
                wielder.begin(player, each, Cut.FINISH, Cut.FINISH.total(each.kind, 1.0D));
            }
        }
    }

    /** A swing of the wielder's own has struck that body. */
    static void wounds(ServerPlayer player, LivingEntity body) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        if (wielder != null && wielder.host != null) {
            wielder.host.struck(body);
        }
    }

    /** The same as both buttons, for who has none. */
    public static void tells(ServerPlayer player) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        if (wielder != null) {
            wielder.orders(player);
        }
    }

    // ---- the bow ----

    private void aim(ServerPlayer player, Hand hand) {
        Hand other = hand(HandPair.BOTH & ~hand.side);
        if ((ReadyHands.free(player) & other.side) == 0 || other.hurled != null) {
            return;
        }
        begin(player, hand, Cut.AIM, Cut.AIM.total(hand.kind, 1.0D));
        begin(player, other, Cut.STRING, Cut.STRING.total(hand.kind, 1.0D));
        sound(player, MagicalSounds.SWORDHAND_STRING.get(), 0.8F, hand.kind == WeaponKind.CROSSBOW ? 0.8F : 1.0F);
    }

    private void loose(ServerPlayer player, Hand hand) {
        Hand other = hand(HandPair.BOTH & ~hand.side);
        MagicSkillResolvedStats stats = stats(player);
        double drawn = Swordhand.drawn(hand.kind, hand.age);
        if (!pay(player, Cut.LOOSE.price() * stats.manaCost())) {
            ends(player, hand);
            return;
        }
        HurledWeaponEntity.loose(player, hand.arm, hand.kind, drawn, stats, rung(player));
        follows(2);
        for (Hand done : List.of(hand, other)) {
            done.cut = Cut.LOOSE;
            done.age = 0;
            done.total = Cut.LOOSE.total(hand.kind, 1.0D);
            // The hand that was on the string has nothing drawn.
            tellCut(player, done.side, Cut.LOOSE, done.total, done == hand ? (float) drawn : -1.0F);
        }
        sound(player, MagicalSounds.SWORDHAND_LOOSE.get(), 0.8F + (float) drawn * 0.6F, 1.1F - 0.25F * (float) drawn);
    }

    // ---- told, and billed ----

    private void begin(ServerPlayer player, Hand hand, Cut cut, int total) {
        hand.cut = cut;
        hand.age = 0;
        hand.total = total;
        tellCut(player, hand.side, cut, total, 0.0F);
    }

    private static void tellCut(ServerPlayer player, int side, Cut cut, int total, float drawn) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SwordhandCutPayload(player.getId(), side, cut.ordinal(), total, drawn));
    }

    private void tellArms(ServerPlayer player) {
        untold = false;
        isShown = leftHand.isArmed() || rightHand.isArmed();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SwordhandArmsPayload(player.getId(), leftHand.arm, rightHand.arm,
                (leftHand.hurled != null ? HandPair.LEFT : 0) | (rightHand.hurled != null ? HandPair.RIGHT : 0), rung(player), stats(player).size()));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    static int rung(ServerPlayer player) {
        return Math.max(0, KinesisService.rung(player));
    }

    static MagicSkillResolvedStats stats(ServerPlayer player) {
        return MagicContent.SWORDHAND_CUT.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.SWORDHAND_CUT.id()));
    }

    private void learn(ServerPlayer player) {
        if (now(player) >= nextXp) {
            nextXp = now(player) + XP_EVERY;
            ClassXpService.onSpellCast(player);
        }
    }

    /** Something thrown or loosed has struck. */
    public static void struck(ServerPlayer player) {
        SwordhandService wielder = WIELDERS.get(player.getUUID());
        if (wielder != null) {
            wielder.learn(player);
        }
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
}

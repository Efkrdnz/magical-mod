package com.efkrdnz.magical.magic.skill.kinesis.rend;

import com.efkrdnz.magical.entity.rend.TearEntity;
import com.efkrdnz.magical.entity.rend.TearEntity.State;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpaceArsenalStorage;
import com.efkrdnz.magical.magic.SpacePocketService;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.InstantKill;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.rend.GateMath;
import com.efkrdnz.magical.magic.kinesis.rend.TearSize;
import com.efkrdnz.magical.magic.kinesis.rend.TearSize.Kind;
import com.efkrdnz.magical.magic.menu.SpaceArsenalStorageMenu;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.registry.MagicalParticles;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Both hands of the Rend stance: into the air, and apart. Where they go in is where the opening stands;
 * what it is when a button is let go of ({@link TearSize}) is what opens and what is paid for. One slit,
 * one door, one gate and one seam a wielder, all ended by their logout, their death or losing the hands'
 * Authority. Let go of at once, aimed at one of them, the hands clap it shut instead.
 */
public final class TearService {
    private static final double AHEAD = 3.0D;
    private static final double NEAREST = 1.6D;
    private static final double OFF_WALL = 0.5D;
    /** Where in the view the hands go in. */
    private static final double UNDER_EYE = 0.15D;
    private static final double FARTHEST = 8.0D;
    private static final int LONGEST = 600;
    private static final int SAID_EVERY = 4;
    private static final double SHUT_REACH = 32.0D;
    private static final double SHUT_AIM = 0.6D;
    private static final double CUT_THICK = 0.3D;
    /** How near a shared slit somebody reaching into it must stay. */
    private static final double REACH_INTO = 8.0D;
    /** Both buttons within this many ticks of each other, in Gate or Storage mode, shut every gate. */
    private static final int BOTH_WINDOW = 4;

    private static final Map<UUID, TearService> WIELDERS = new HashMap<>();

    /** Hands on their way to slam an opening; the far end of a gate with it. */
    private record Shut(List<TearEntity> ends, List<GateMath.Face> faces, double wide, double high, long at) {}

    private final Map<Kind, Long> clocks = new EnumMap<>(Kind.class);
    private TearEntity ripping;
    /** What the hands in the air are opening, by the stance's mode: a slit or a door opens itself once torn that far. */
    private Kind goal = Kind.GATE;
    private TearEntity slit;
    /** The slit anybody may reach into, on the wielder's other storage: it stands until both buttons shut it. */
    private TearEntity shared;
    /** Whether the slit being torn is that one. */
    private boolean sharing;
    /** A button aimed at the shared slit opens it this tick, unless the other button comes first and shuts it. */
    private long reachAt = -1L;
    private TearEntity door;
    private long doorUntil;
    private Vec3 room = Vec3.ZERO;
    private final GateService gates = new GateService();
    private Shut shut;
    private long nextCut;
    private long lastPress = Long.MIN_VALUE / 2;

    private TearService() {}

    // ---- what others ask ----

    /** The hands that are in the air. */
    static int hands(ServerPlayer player) {
        TearService tears = WIELDERS.get(player.getUUID());
        return tears != null && (tears.ripping != null || tears.shut != null) ? HandPair.BOTH : 0;
    }

    public static boolean owns(UUID wielder, TearEntity tear) {
        TearService tears = WIELDERS.get(wielder);
        return tears != null && (tear == tears.ripping || tear == tears.slit || tear == tears.shared || tear == tears.door || tears.gates.has(tear));
    }

    /** Nothing is taken out of this place, or into it: a sealed dimension, a dream, the tower. */
    public static boolean isSealed(ServerLevel level, Vec3 at) {
        return GateService.forbidden(level, at);
    }

    /** What is being ripped, or null. */
    public static TearEntity ripping(ServerPlayer player) {
        TearService tears = WIELDERS.get(player.getUUID());
        return tears == null ? null : tears.ripping;
    }

    /** Every opening of this wielder's that stands. */
    public static List<TearEntity> standing(ServerPlayer player) {
        TearService tears = WIELDERS.get(player.getUUID());
        return tears == null ? List.of() : tears.standing();
    }

    private List<TearEntity> standing() {
        List<TearEntity> all = new ArrayList<>(gates.standing());
        if (live(slit)) {
            all.add(slit);
        }
        if (live(door)) {
            all.add(door);
        }
        if (live(shared)) {
            all.add(shared);
        }
        return all;
    }

    static boolean live(TearEntity tear) {
        return tear != null && !tear.isRemoved() && tear.state() != State.CLOSING && tear.state() != State.SHUTTING;
    }

    public static void forget(UUID id) {
        TearService tears = WIELDERS.remove(id);
        if (tears != null) {
            tears.endAll();
        }
    }

    static void clear() {
        List.copyOf(WIELDERS.keySet()).forEach(TearService::forget);
    }

    private void endAll() {
        for (TearEntity tear : new TearEntity[] {ripping, slit, shared, door}) {
            if (tear != null) {
                tear.close();
            }
        }
        gates.close();
        ripping = null;
        slit = null;
        shared = null;
        door = null;
        shut = null;
    }

    private static TearService of(ServerPlayer player) {
        return WIELDERS.computeIfAbsent(player.getUUID(), id -> new TearService());
    }

    // ---- into the air ----

    static void begin(ServerPlayer player) {
        begin(player, Kind.GATE);
    }

    /**
     * A button in Storage, Pocket or Gate: aimed at an opening of the wielder's own, the hands fly to it
     * and clap it shut; otherwise they go into the air to open {@code goal}.
     */
    public static void press(ServerPlayer player, Kind goal) {
        press(player, goal, false);
    }

    /**
     * As {@link #press(ServerPlayer, Kind)}, and in Storage mode {@code sharing} says which storage the
     * slit opens on: the left button's, which anybody may reach into, or the right's, the wielder's alone.
     * Aimed at their own shared slit, either button opens it rather than shutting it.
     */
    public static void press(ServerPlayer player, Kind goal, boolean sharing) {
        TearService tears = WIELDERS.get(player.getUUID());
        if (tears != null && tears.ripping != null) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (bothShut(goal) && tears != null && now - tears.lastPress <= BOTH_WINDOW) {
            // The second of two buttons together, the first having gone to clap one shut: every gate is shut.
            tears.both(player, goal);
            return;
        }
        if (tears != null) {
            tears.lastPress = now;
        }
        TearEntity aimed = tears == null ? null : tears.aimed(player);
        if (aimed != null && aimed == tears.shared) {
            // Not at once: the other button may be on its way, and both together shut it.
            tears.reachAt = now + BOTH_WINDOW + 1;
            return;
        }
        if (aimed != null) {
            shut(player, aimed);
            return;
        }
        begin(player, goal, sharing);
    }

    /** The modes in which both buttons together shut rather than tear. */
    private static boolean bothShut(Kind goal) {
        return goal == Kind.GATE || goal == Kind.SLIT;
    }

    /** Both buttons together: every gate shut, and in Storage mode the shared slit with them. */
    private void both(ServerPlayer player, Kind goal) {
        reachAt = -1L;
        if (goal == Kind.SLIT && live(shared)) {
            TearEntity was = shared;
            shared = null;
            was.become(State.SHUTTING, 0.0F, was.height());
            clapped(player.serverLevel(), was.face().at());
            if (gates.standing().isEmpty()) {
                player.displayClientMessage(Component.translatable("message.magical.kinesis.rend.shared_shut"), true);
                return;
            }
        }
        closeGates(player);
    }

    /** Somebody reaches into a shared slit: the wielder's other storage opens for them. */
    public static void reachInto(TearEntity tear, ServerPlayer reacher) {
        TearService tears = WIELDERS.get(tear.owner());
        if (tears == null || tear != tears.shared || !live(tear) || !(tear.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer wielder = level.getServer().getPlayerList().getPlayer(tear.owner());
        if (wielder == null || reacher.isSpectator() || reacher.distanceToSqr(tear.face().at()) > REACH_INTO * REACH_INTO) {
            return;
        }
        SpaceArsenalStorage storage = SpaceArsenalStorage.shared(wielder);
        reacher.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new SpaceArsenalStorageMenu(id, inventory, storage,
                        who -> tear == tears.shared && live(tear) && who.level() == tear.level() && who.distanceToSqr(tear.face().at()) <= REACH_INTO * REACH_INTO),
                Component.translatable("container.magical.space_rift_shared", wielder.getDisplayName())));
        Vec3 at = tear.face().at();
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_OPEN.get(), SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    /** The shared slit of this wielder's, or null. */
    public static TearEntity shared(ServerPlayer player) {
        TearService tears = WIELDERS.get(player.getUUID());
        return tears == null || !live(tears.shared) ? null : tears.shared;
    }

    /** Every gate of this wielder's, both ends, shut at once. */
    private void closeGates(ServerPlayer player) {
        int standing = gates.standing().size();
        if (standing == 0) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.rend.no_gates"), true);
            return;
        }
        gates.close();
        Vec3 at = player.getEyePosition();
        player.serverLevel().playSound(null, at.x, at.y, at.z, MagicalSounds.REND_SHUT.get(), SoundSource.PLAYERS, 1.2F, 0.8F);
        player.displayClientMessage(Component.translatable("message.magical.kinesis.rend.gates_shut", standing), true);
    }

    static void begin(ServerPlayer player, Kind goal) {
        begin(player, goal, false);
    }

    static void begin(ServerPlayer player, Kind goal, boolean sharing) {
        if (ReadyHands.free(player) != HandPair.BOTH) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.needs_both"), true);
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double open = open(player, eye, look);
        if (open < NEAREST) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.rend.no_room"), true);
            return;
        }
        MagicSkillResolvedStats stats = CrackService.stats(player, MagicContent.REND_TEAR);
        Vec3 at = eye.add(look.scale(Math.min(AHEAD, open))).add(0.0D, -UNDER_EYE, 0.0D);
        TearService tears = of(player);
        tears.goal = goal;
        tears.sharing = sharing && goal == Kind.SLIT;
        tears.lastPress = player.serverLevel().getGameTime();
        tears.ripping = TearEntity.rip(player, at, player.getYRot(), stats.size(), stats.speed());
        player.serverLevel().playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_THROW.get(), SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    private static double open(ServerPlayer player, Vec3 eye, Vec3 look) {
        BlockHitResult wall = player.level().clip(new ClipContext(eye, eye.add(look.scale(AHEAD + OFF_WALL)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return wall.getType() == HitResult.Type.MISS ? AHEAD : wall.getLocation().distanceTo(eye) - OFF_WALL;
    }

    /** True for a button or a notch that was the hands'. */
    public static boolean gesture(ServerPlayer player, KinesisGesture gesture) {
        TearService tears = WIELDERS.get(player.getUUID());
        if (tears == null || tears.ripping == null) {
            return false;
        }
        switch (gesture) {
            case LEFT_UP, RIGHT_UP -> {
                // A slit or a door is torn as far as it needs and opens itself; only a gate waits on the button.
                if (tears.goal == Kind.GATE) {
                    tears.release(player);
                }
            }
            case FARTHER, NEARER -> {
                tears.gates.choose(player, gesture == KinesisGesture.FARTHER ? 1 : -1);
                tears.say(player);
            }
            default -> {
                // The other button at once, in Gate or Storage mode: every gate of the wielder's is shut, and nothing is torn.
                if (bothShut(tears.goal) && tears.ripping.tickCount <= BOTH_WINDOW) {
                    tears.ripping.close();
                    tears.ripping = null;
                    tears.both(player, tears.goal);
                }
            }
        }
        return true;
    }

    // ---- the tick ----

    static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, TearService> entry : List.copyOf(WIELDERS.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            PlayerMagicState state = player == null ? null : player.getData(MagicalAttachments.MAGIC_STATE);
            if (state == null || KinesisService.authority(state) != HandBond.SPACE) {
                forget(entry.getKey());
            } else {
                entry.getValue().tick(player);
            }
        }
    }

    private void tick(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        if (ripping != null) {
            rip(player);
        }
        if (slit != null && (!live(slit) || !(player.containerMenu instanceof SpaceArsenalStorageMenu menu && menu.storage() == SpaceArsenalStorage.of(player)))) {
            slit.close();
            slit = null;
        }
        if (shared != null && !live(shared)) {
            shared = null;
        }
        if (reachAt >= 0L && now >= reachAt) {
            reachAt = -1L;
            if (live(shared)) {
                reachInto(shared, player);
            }
        }
        if (door != null && (!live(door) || now >= doorUntil)) {
            door.close();
            door = null;
        }
        gates.tick(player.server, now);
        if (shut != null && now >= shut.at()) {
            slam(player);
        }
    }

    private void rip(ServerPlayer player) {
        boolean held = ReadyHands.out(player) && ReadyHands.stance(player) == HandStance.REND && player.isAlive()
                && player.level() == ripping.level() && player.distanceToSqr(ripping) <= FARTHEST * FARTHEST && ripping.tickCount < LONGEST;
        if (ripping.isRemoved()) {
            ripping = null;
        } else if (!held) {
            release(player);
        } else if (goal != Kind.GATE && ripping.reached(0.0F).kind().ordinal() >= goal.ordinal()) {
            release(player);
        } else {
            felt(player);
        }
    }

    /** What the hands are doing to the air. */
    private void felt(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int age = (int) ripping.age(0.0F);
        Vec3 at = ripping.face().at();
        if (age == TearSize.BURIED - 2) {
            level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_CRACK.get(), SoundSource.PLAYERS, 1.4F, 0.8F);
            ApexQuake.shake(level, at, 0.2D, 16.0D, 8);
        } else if (age == TearSize.BURIED + 2) {
            level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_TEAR.get(), SoundSource.PLAYERS, 1.6F, 1.0F);
        } else if (age > TearSize.BURIED) {
            TearSize reached = ripping.reached(0.0F);
            if (age % 10 == 0) {
                level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_STRAIN.get(), SoundSource.PLAYERS, 0.9F, 1.25F - (float) reached.width() * 0.045F);
                ApexQuake.shake(level, at, 0.06D + 0.02D * reached.width(), 24.0D, 10);
            }
            if (reached.kind() != ripping.reached(-1.0F).kind()) {
                level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_CRACK.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
            }
        }
        if (age >= TearSize.TAP && age % SAID_EVERY == 0) {
            say(player);
        }
    }

    private void say(ServerPlayer player) {
        TearSize reached = ripping.reached(0.0F);
        if (goal == Kind.GATE && reached.kind() != Kind.GATE) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.rend.pulling.not_yet"), true);
            return;
        }
        Component line = switch (reached.kind()) {
            case NONE -> null;
            case SLIT, DOOR -> Component.translatable("message.magical.kinesis.rend.pulling." + reached.kind().name().toLowerCase(java.util.Locale.ROOT));
            case GATE -> Component.translatable("message.magical.kinesis.rend.pulling.gate", Math.round(reached.width()), gates.where(player));
        };
        if (line != null) {
            player.displayClientMessage(line, true);
        }
    }

    // ---- and apart ----

    private void release(ServerPlayer player) {
        TearEntity tear = ripping;
        TearSize reached = tear.reached(0.0F);
        ripping = null;
        if (goal == Kind.GATE && reached.kind() != Kind.GATE) {
            // Let go of before it was a gate: nothing opens, though an opening aimed at is still clapped shut.
            reached = reached.atMost(Kind.NONE);
        } else if (goal != Kind.GATE && reached.kind().ordinal() > goal.ordinal()) {
            reached = reached.atMost(goal);
        }
        if (reached.kind() == Kind.NONE) {
            tear.close();
            TearEntity aimed = aimed(player);
            if (aimed != null && tear.level() == player.level()) {
                shut(player, aimed);
            }
            return;
        }
        if (tear.level() != player.level()) {
            tear.close();
            return;
        }
        Kind kind = paid(player, tear, reached);
        if (kind == Kind.NONE) {
            tear.close();
            snapped(tear);
            return;
        }
        clocks.put(kind, player.serverLevel().getGameTime() + kind.clock());
        open(player, tear, reached.atMost(kind));
    }

    /**
     * The opening this wielder asked for, if it may stand here and can be paid for; it has been paid for.
     * Nothing smaller is opened in its place: a refused gate is no door, so the modes never stand in for
     * each other.
     */
    private Kind paid(ServerPlayer player, TearEntity tear, TearSize size) {
        Kind kind = size.kind() == goal ? goal : Kind.NONE;
        if (kind == Kind.NONE) {
            return Kind.NONE;
        }
        MagicSkillResolvedStats stats = CrackService.stats(player, MagicContent.REND_TEAR);
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        Component no = kind == Kind.SLIT ? null : gates.refusal(player, tear, size);
        if (no == null && clocks.getOrDefault(kind, 0L) > player.serverLevel().getGameTime()) {
            no = Component.translatable("message.magical.skill_cooling");
        }
        if (no == null && !MagicSinService.spendManaForSkill(player, state, kind.mana(stats.costScale()))) {
            no = Component.translatable("message.magical.not_enough_mana");
        }
        if (no != null) {
            player.displayClientMessage(no, true);
            return Kind.NONE;
        }
        state.sync(player);
        return kind;
    }

    private void open(ServerPlayer player, TearEntity tear, TearSize size) {
        ServerLevel level = player.serverLevel();
        Vec3 at = tear.position();
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_OPEN.get(), SoundSource.PLAYERS, 1.4F + (float) size.width() * 0.15F, 1.15F - (float) size.width() * 0.03F);
        ApexQuake.shake(level, at, 0.15D + 0.04D * size.width(), 20.0D + 2.0D * size.width(), 10);
        long now = level.getGameTime();
        switch (size.kind()) {
            case SLIT -> {
                if (sharing) {
                    if (shared != null) {
                        shared.close();
                    }
                    shared = tear;
                    tear.become(State.SLIT, (float) size.width(), (float) size.height());
                    tear.setShared(true);
                    tear.setFarSky(0x2A1240);
                    reachInto(tear, player);
                    return;
                }
                if (slit != null) {
                    slit.close();
                }
                slit = tear;
                tear.become(State.SLIT, (float) size.width(), (float) size.height());
                player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new SpaceArsenalStorageMenu(id, inventory, SpaceArsenalStorage.of(player)),
                        Component.translatable("container.magical.space_rift")));
            }
            case DOOR -> {
                if (door != null) {
                    door.close();
                }
                door = tear;
                doorUntil = now + size.kind().life();
                tear.become(State.DOOR, (float) size.width(), (float) size.height());
                tear.setFarSky(0x120A2E);
                Vec3 back = at.subtract(tear.way().scale(1.4D));
                room = SpacePocketService.prepare(player, level, new Vec3(back.x, player.getY(), back.z), player.getYRot(), player.getXRot());
            }
            case GATE -> gates.open(player, tear, size, now);
            default -> tear.close();
        }
    }

    /** It was let go of for nothing: the air claps to. */
    private static void snapped(TearEntity tear) {
        Vec3 at = tear.position();
        tear.level().playSound(null, at.x, at.y, at.z, MagicalSounds.REND_SHUT.get(), SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    /** Something has crossed an opening; true if it went. */
    public static boolean through(TearEntity tear, Entity entity, Vec3 at, Vec3 way) {
        TearService tears = WIELDERS.get(tear.owner());
        if (tears == null || !(tear.level() instanceof ServerLevel level)) {
            return false;
        }
        if (tear == tears.door) {
            if (entity instanceof ServerPlayer player) {
                SpacePocketService.teleportThroughPortal(player, SpacePocketService.POCKET_DIMENSION.location(), tears.room.add(0.0D, 1.0D, 0.0D),
                        player.getYRot(), player.getXRot());
                return true;
            }
            return false;
        }
        ServerPlayer wielder = level.getServer().getPlayerList().getPlayer(tear.owner());
        return wielder != null && tears.gates.carry(wielder, tear, entity, at, way);
    }

    // ---- and shut ----

    private TearEntity aimed(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        TearEntity best = null;
        double nearest = SHUT_REACH;
        for (TearEntity tear : standing()) {
            if (tear.level() != player.level()) {
                continue;
            }
            Vec3 at = GateMath.crossing(tear.face(), tear.width() * 0.5D + SHUT_AIM, tear.height() * 0.5D + SHUT_AIM, eye, eye.add(look.scale(SHUT_REACH)));
            if (at != null && at.distanceTo(eye) < nearest) {
                nearest = at.distanceTo(eye);
                best = tear;
            }
        }
        return best;
    }

    /** The hands fly to it and it is shut, and the other end of it. */
    public static void shut(ServerPlayer player, TearEntity tear) {
        of(player).slamOn(player, tear);
    }

    private void slamOn(ServerPlayer player, TearEntity tear) {
        List<TearEntity> ends = new ArrayList<>(List.of(tear));
        TearEntity other = gates.other(tear);
        if (live(other)) {
            ends.add(other);
        }
        shut = new Shut(ends, ends.stream().map(TearEntity::face).toList(), tear.width() * 0.5D, tear.height() * 0.5D,
                player.serverLevel().getGameTime() + TearEntity.SHUT_ON);
        if (tear == door) {
            door = null;
        } else if (tear == slit) {
            slit = null;
            player.closeContainer();
        } else if (tear == shared) {
            shared = null;
        }
        gates.release(tear);
        ends.forEach(end -> end.become(State.SHUTTING, 0.0F, end.height()));
    }

    private void slam(ServerPlayer player) {
        Shut done = shut;
        shut = null;
        for (int i = 0; i < done.ends().size(); i++) {
            TearEntity end = done.ends().get(i);
            GateMath.Face face = done.faces().get(i);
            if (end.level() instanceof ServerLevel level) {
                clapped(level, face.at());
                cut(player, level, face, done.wide(), done.high());
            }
        }
    }

    private static void clapped(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_SHUT.get(), SoundSource.PLAYERS, 2.2F, 1.0F);
        level.sendParticles(MagicalParticles.glass(), at.x, at.y, at.z, 40, 0.1D, 0.8D, 0.1D, 0.3D);
        ApexQuake.shake(level, at, 0.35D, 28.0D, 10);
    }

    /** Whatever was halfway is. Paid for once, by the first end that has something in it. */
    private void cut(ServerPlayer player, ServerLevel level, GateMath.Face face, double wide, double high) {
        double reach = Math.max(wide, high) + 1.0D;
        List<LivingEntity> halfway = Bodies.of(level, LivingEntity.class, new net.minecraft.world.phys.AABB(face.at(), face.at()).inflate(reach),
                body -> body != player && body.isAlive() && !body.isSpectator() && !KinesisService.spared(player, body)
                        && GateMath.halfway(face, wide, high, CUT_THICK, body.getBoundingBox()));
        MagicSkillResolvedStats stats = CrackService.stats(player, MagicContent.REND_SHUT);
        long now = player.serverLevel().getGameTime();
        if (halfway.isEmpty() || now < nextCut && nextCut != now + stats.cooldownTicks()) {
            return;
        }
        if (nextCut != now + stats.cooldownTicks()) {
            if (!CrackService.pay(player, stats.manaCost())) {
                return;
            }
            nextCut = now + stats.cooldownTicks();
        }
        for (LivingEntity body : halfway) {
            Vec3 at = body.getBoundingBox().getCenter();
            if (!InstantKill.kill(player, body, MagicContent.REND_SHUT) && body.isAlive()) {
                body.invulnerableTime = 0;
                SkillTargets.hurt(level, player, body, stats.damage(), MagicContent.REND_SHUT, false);
            }
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 30, 0.2D, 0.5D, 0.2D, 0.4D);
        }
    }

    // ---- for a command ----

    /** An opening of that kind ahead of the wielder, unpaid. */
    public static TearEntity conjure(ServerPlayer player, Kind kind) {
        return conjure(player, kind, false);
    }

    /** As {@link #conjure(ServerPlayer, Kind)}; with {@code sharing}, the slit is the shared one. */
    public static TearEntity conjure(ServerPlayer player, Kind kind, boolean sharing) {
        TearService tears = of(player);
        tears.sharing = sharing && kind == Kind.SLIT;
        Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(AHEAD)).add(0.0D, -UNDER_EYE, 0.0D);
        TearEntity tear = TearEntity.rip(player, at, player.getYRot(), 1.0F, 1.0F);
        double ticks = switch (kind) {
            case GATE -> 60.0D;
            case DOOR -> 20.0D;
            default -> 10.0D;
        };
        tears.open(player, tear, TearSize.of(ticks, 1.0D, 1.0D));
        return tear;
    }
}

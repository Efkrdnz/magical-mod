package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.entity.TrainingDummyEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.finish.FinishPlace;
import com.efkrdnz.magical.magic.kinesis.finish.Finisher;
import com.efkrdnz.magical.magic.kinesis.finish.Grip;
import com.efkrdnz.magical.magic.kinesis.puppet.Wire;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService;
import com.efkrdnz.magical.network.FinisherPayload;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/**
 * Finishers. A Brawl blow that kills is not guessed at: the game says so ({@code LivingDeathEvent}, asked
 * first), and that death is put off while the hands take the body, then dealt for real - the same damage
 * source, loot, experience and credit - at the climax. While it waits the body is out of play: nothing
 * hurts it and it hurts nobody, and it is held beside its wielder ({@link FinishPlace}) and goes where they
 * do. If its wielder dies, leaves or presses again, it dies there and then.
 *
 * <p>One blow that kills several is one finisher of them all: they are fanned out before the wielder first.</p>
 *
 * <p>A player dies at once, and so does what a slam has flattened: for those only the show is sent. Which
 * finisher it is, is the client's to say ({@link Finisher}): a server has no models to measure.</p>
 */
public final class FinishService implements KinesisService.Job {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final double NEAR = 96.0D;
    private static final float SMALL = 0.75F;
    /** A finisher can be cut short once the hands have closed. */
    private static final int HURRY_FROM = 5;
    private static final int HURRIED_TICKS = 9;
    /** Off the ground, with swords in it. */
    private static final double HUNG = 0.35D;
    /** What else one blow kills dies there and then. */
    private static final int MOST = 8;

    private static final Map<UUID, FinishService> BY_WIELDER = new HashMap<>();
    private static final Map<UUID, FinishBody> BY_VICTIM = new HashMap<>();
    private static final Map<UUID, Finisher> ASKED = new HashMap<>();
    /** Ticks after the death of a blow of Mayhem that its hands are free again, for the next. */
    private static final int MAYHEM_FREES = 3;

    /** What a blow is dealt with. */
    public enum Way {
        HANDS(MagicContent.TELEKINESIS_BRAWL),
        /** The ground, struck flat: nobody is taken up. */
        FLAT(MagicContent.TELEKINESIS_BRAWL),
        /** An edge in a hand. */
        EDGE(MagicContent.SWORDHAND_CUT),
        /** The swords of a Host. */
        HOST(MagicContent.SWORDHAND_HOST),
        /** A wire, which waits for nobody either. */
        WIRE(MagicContent.PUPPET_STRING),
        /** A puppet jerked off its strings: dead as it lands, and shown. */
        STRUNG(MagicContent.PUPPET_WORK),
        /** Cat's Cradle: a web went through it, and it is in nine pieces. */
        WEB(MagicContent.PUPPET_CRADLE),
        /** A blow of Mayhem: it is done where it landed, by the hand that dealt it, and at once. */
        MAYHEM(MagicContent.BRAWL_MAYHEM);

        private final MagicSkillDefinition skill;

        Way(MagicSkillDefinition skill) {
            this.skill = skill;
        }

        ResourceLocation skill() {
            return skill.id();
        }
    }

    /** The blow being dealt this moment. */
    private record Blow(ServerPlayer wielder, LivingEntity body, Way way, int hands, Wire.Crossing crossing, Grip grip) {
        Blow(ServerPlayer wielder, LivingEntity body, Way way, int hands, Wire.Crossing crossing) {
            this(wielder, body, way, hands, crossing, null);
        }

        /** Shown, and no more. */
        boolean isShown() {
            return way == Way.FLAT || way == Way.WIRE || way == Way.STRUNG || way == Way.WEB;
        }
    }

    private static Blow blow;

    private final ServerPlayer wielder;
    private final ServerLevel level;
    private final int striking;
    private final Way way;
    /** Of a blow of Mayhem, which one it is; null for any other. */
    private final Grip mayhem;
    private final List<FinishBody> bodies = new ArrayList<>();
    private int hands;
    private Grip grip = Grip.ONE;
    private int total;
    private int age;

    private FinishService(ServerPlayer wielder, int striking, Way way, Grip mayhem) {
        this.wielder = wielder;
        this.level = wielder.serverLevel();
        this.striking = striking;
        this.way = way;
        this.mayhem = mayhem;
        this.hands = striking;
    }

    // ---- what others ask ----

    /** The hands that are at a finisher. */
    public static int hands(ServerPlayer player) {
        FinishService now = BY_WIELDER.get(player.getUUID());
        return now == null ? 0 : now.hands;
    }

    /** Whether a Host of theirs is at one. */
    public static boolean isHosting(ServerPlayer player) {
        FinishService now = BY_WIELDER.get(player.getUUID());
        return now != null && now.way == Way.HOST;
    }

    /** Whether this body is in somebody's hands to die: nothing else may touch it. */
    public static boolean has(Entity entity) {
        return entity != null && BY_VICTIM.containsKey(entity.getUUID());
    }

    /** A blow that is refused because one side of it is in a finisher. */
    public static boolean refuses(LivingEntity target, DamageSource source) {
        if (has(source.getEntity()) && source.getEntity() != target) {
            return true;
        }
        return has(target) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** The next finishers of this wielder are to be this one where it suits; null for any. */
    public static void ask(ServerPlayer player, Finisher finisher) {
        if (finisher == null) {
            ASKED.remove(player.getUUID());
        } else {
            ASKED.put(player.getUUID(), finisher);
        }
    }

    static void clear() {
        BY_WIELDER.clear();
        BY_VICTIM.clear();
        ASKED.clear();
        blow = null;
    }

    static void forget(FinishBody body) {
        BY_VICTIM.remove(body.victim.getUUID(), body);
    }

    // ---- the kill ----

    /** Deal a blow of these hands; if it kills, it is a finisher's. */
    public static void dealing(ServerPlayer wielder, LivingEntity body, Way way, int hands, Runnable deal) {
        dealing(new Blow(wielder, body, way, hands, null), deal);
    }

    /** Deal a blow of Mayhem: if it kills, it is this finisher's, there and then. */
    public static void raging(ServerPlayer wielder, LivingEntity body, Grip grip, int hands, Runnable deal) {
        dealing(new Blow(wielder, body, Way.MAYHEM, hands, null, grip), deal);
    }

    /** Whether a blow is being dealt to this body this moment, by this wielder. */
    public static boolean isDealing(ServerPlayer wielder, LivingEntity body) {
        return blow != null && blow.wielder() == wielder && blow.body() == body;
    }

    /** Deal what a wire does that has gone through something here. */
    public static void severing(ServerPlayer wielder, LivingEntity body, Wire.Crossing crossing, Runnable deal) {
        dealing(new Blow(wielder, body, Way.WIRE, 0, crossing), deal);
    }

    /** Deal what a web does that has gone through something here; the crossing's normal is the way it went. */
    public static void dicing(ServerPlayer wielder, LivingEntity body, Wire.Crossing crossing, Runnable deal) {
        dealing(new Blow(wielder, body, Way.WEB, 0, crossing), deal);
    }

    /** Deal what a jerk on its strings does to a puppet. */
    public static void jerking(ServerPlayer wielder, LivingEntity body, Runnable deal) {
        dealing(new Blow(wielder, body, Way.STRUNG, 0, null), deal);
    }

    private static void dealing(Blow now, Runnable deal) {
        Blow before = blow;
        blow = now;
        try {
            deal.run();
        } finally {
            blow = before;
        }
    }

    /** Asked before anyone else hears of a death: true to put it off. */
    public static boolean dying(LivingEntity body, DamageSource source) {
        FinishBody held = BY_VICTIM.get(body.getUUID());
        if (held != null) {
            if (!held.isKilling()) {
                // Something nothing survives got to it first.
                held.close(false);
            }
            return false;
        }
        Blow now = blow;
        if (now == null || now.body() != body || now.isShown() || body instanceof Player || !mayFinish(body)) {
            return false;
        }
        return begin(now.wielder(), body, source, now.way(), now.hands(), now.grip(), false);
    }

    /** Told once a death has stood: a player's, one under a slam and one a wire cut is shown and no more. */
    public static void died(LivingEntity body, DamageSource source) {
        Blow now = blow;
        if (now == null || now.body() != body || !mayFinish(body)) {
            return;
        }
        if (now.way() == Way.FLAT) {
            send(now.wielder().serverLevel(), body.position(), new FinisherPayload(now.wielder().getId(), 0, Grip.FLAT.ordinal(), 0,
                    List.of(new FinisherPayload.Body(body.getId(), 0.0F, 0.0F, true))));
        } else if (now.way() == Way.WIRE) {
            send(now.wielder().serverLevel(), body.position(), new FinisherPayload(now.wielder().getId(), 0, Grip.WIRE.ordinal(), 0,
                    List.of(new FinisherPayload.Body(body.getId(), 0.0F, 0.0F, true, Optional.of(new FinisherPayload.Plane(now.crossing().point().subtract(body.position()), now.crossing().normal()))))));
        } else if (now.way() == Way.WEB) {
            send(now.wielder().serverLevel(), body.position(), new FinisherPayload(now.wielder().getId(), 0, Grip.WEB.ordinal(), 0,
                    List.of(new FinisherPayload.Body(body.getId(), 0.0F, 0.0F, true, Optional.of(new FinisherPayload.Plane(now.crossing().point().subtract(body.position()), now.crossing().normal()))))));
        } else if (now.way() == Way.STRUNG) {
            send(now.wielder().serverLevel(), body.position(), new FinisherPayload(now.wielder().getId(), 0, Grip.STRUNG.ordinal(), 0,
                    List.of(new FinisherPayload.Body(body.getId(), 0.0F, 0.0F, true))));
        } else if (body instanceof Player) {
            begin(now.wielder(), body, source, now.way(), now.hands(), now.grip(), true);
        }
    }

    /** Whether this body may die in a finisher at all: no boss, dragon, dummy, Ascendant or Unwaking does. */
    public static boolean mayFinish(LivingEntity body) {
        return MagicalConfig.TELEKINESIS_FINISHERS.get() && !body.getType().is(Tags.EntityTypes.BOSSES) && !(body instanceof EnderDragon)
                && !(body instanceof TrainingDummyEntity) && !(body instanceof MagicOpponentEntity) && !UnwakingCapabilities.controlled(body);
    }

    /** For the debug command: these bodies, now, as if one blow had killed them all. How many it took. */
    public static int stage(ServerPlayer wielder, List<? extends LivingEntity> bodies, Way way) {
        return stage(wielder, bodies, way, null);
    }

    /** The same, as a blow of Mayhem of this kind when {@code grip} is one. */
    public static int stage(ServerPlayer wielder, List<? extends LivingEntity> bodies, Way way, Grip grip) {
        if (BY_WIELDER.containsKey(wielder.getUUID())) {
            return 0;
        }
        int taken = 0;
        for (LivingEntity body : bodies) {
            if (mayFinish(body) && !(body instanceof Player) && !has(body)
                    && begin(wielder, body, wielder.damageSources().indirectMagic(wielder, wielder), way,
                    way == Way.HOST ? 0 : grip == Grip.CLAP || grip == Grip.CRUSH ? HandPair.BOTH : HandPair.RIGHT, grip, false)) {
                taken++;
            }
        }
        return taken;
    }

    /** A finisher of this body, or this body into the one the same blow has just begun; false when there is no room in it. */
    private static boolean begin(ServerPlayer wielder, LivingEntity body, DamageSource source, Way way, int striking, Grip grip, boolean isDead) {
        FinishService finish = BY_WIELDER.get(wielder.getUUID());
        if (finish != null && way == Way.MAYHEM && finish.age > 0) {
            // Mayhem waits for nothing: what the last blow is still doing goes on without the hands, and this one has them.
            finish.letGoOfIt();
            finish = null;
        }
        if (finish == null) {
            finish = new FinishService(wielder, striking, way, way == Way.MAYHEM ? grip : null);
            BY_WIELDER.put(wielder.getUUID(), finish);
            KinesisService.start(finish);
        } else if (finish.age > 0 || finish.striking != striking || finish.way != way || finish.mayhem != (way == Way.MAYHEM ? grip : null)
                || finish.bodies.size() >= MOST) {
            return false;
        }
        FinishBody held = new FinishBody(wielder, body, source, isDead, way);
        finish.bodies.add(held);
        if (!isDead) {
            BY_VICTIM.put(body.getUUID(), held);
        }
        finish.take();
        return true;
    }

    /** Two hands for anything but one small body, if the other is free. */
    private void take() {
        if (way == Way.HOST) {
            grip = Grip.HOST;
            total = grip.total();
            return;
        }
        if (way == Way.MAYHEM) {
            grip = mayhem == null ? Grip.FIST : mayhem;
            total = grip.total();
            BrawlService.interrupt(wielder, hands);
            ReadyHands.letFall(wielder, hands);
            return;
        }
        LivingEntity first = bodies.getFirst().victim;
        boolean isSmall = bodies.size() == 1 && Math.max(first.getBbWidth(), first.getBbHeight()) < SMALL;
        int other = HandPair.BOTH & ~striking;
        if ((!isSmall || way == Way.EDGE) && hands != HandPair.BOTH
                && (ReadyHands.pair(wielder).free(ReadyHands.busyBut(wielder, striking), ReadyHands.now(wielder)) & other) != 0) {
            hands = HandPair.BOTH;
        }
        if (way == Way.EDGE) {
            grip = hands == HandPair.BOTH && SwordhandService.hasEdge(wielder, HandPair.LEFT) && SwordhandService.hasEdge(wielder, HandPair.RIGHT) ? Grip.EDGES : Grip.EDGE;
        } else {
            grip = hands == HandPair.BOTH ? Grip.BOTH : Grip.ONE;
        }
        total = grip.total();
        BrawlService.interrupt(wielder, hands);
        ReadyHands.letFall(wielder, hands);
        if (way == Way.EDGE) {
            SwordhandService.finishes(wielder, hands);
        }
    }

    /** All there are to be: say so, each with its place. */
    private void show() {
        Finisher asked = ASKED.get(wielder.getUUID());
        int seed = asked != null ? asked.asking() : wielder.getRandom().nextInt() & Integer.MAX_VALUE;
        if (grip.standsThere()) {
            bodies.forEach(body -> body.stand(there(body.victim)));
        } else if (bodies.size() > 1) {
            fan();
        } else {
            LivingEntity only = bodies.getFirst().victim;
            bodies.getFirst().stand(FinishPlace.Spot.beside(only.getBbWidth(), only.getBbHeight(), (striking & HandPair.RIGHT) != 0 ? 1 : -1));
        }
        send(level, bodies.getFirst().victim.position(), new FinisherPayload(wielder.getId(), hands, grip.ordinal(), seed,
                bodies.stream().map(body -> new FinisherPayload.Body(body.victim.getId(), body.spot().angle(), body.spot().distance(), body.isDead)).toList()));
    }

    /** Where it was struck: a sword needs nothing held up to it. */
    private FinishPlace.Spot there(LivingEntity body) {
        Vec3 to = body.position().subtract(wielder.position());
        return FinishPlace.Spot.there((float) Math.toDegrees(Math.atan2(-to.x, to.z)), way == Way.HOST ? HUNG : 0.0D);
    }

    /** Each keeps the place in the row it had, so that none crosses another. */
    private void fan() {
        Vec3 right = ReadyPose.right(wielder.getYRot());
        bodies.sort(Comparator.comparingDouble(body -> body.victim.position().subtract(wielder.position()).dot(right)));
        List<FinishPlace.Spot> spots = FinishPlace.Spot.fanned(bodies.stream().mapToDouble(body -> body.victim.getBbWidth()).toArray(),
                bodies.stream().mapToDouble(body -> body.victim.getBbHeight()).toArray());
        for (int i = 0; i < bodies.size(); i++) {
            bodies.get(i).stand(spots.get(i));
        }
    }

    /** Another blow of Mayhem is here: this one ends on its own, with no hands at it, and is no longer what they are at. */
    private void letGoOfIt() {
        BY_WIELDER.remove(wielder.getUUID(), this);
        hands = 0;
    }

    /** The wielder's button again: no more waiting. */
    static boolean hurry(ServerPlayer player, int side) {
        FinishService now = BY_WIELDER.get(player.getUUID());
        if (now == null || (now.hands & side) == 0 || now.way == Way.MAYHEM) {
            // Mayhem is not hurried: the press is the next blow.
            return false;
        }
        if (now.age >= HURRY_FROM && now.isWaiting()) {
            List.copyOf(now.bodies).forEach(FinishBody::end);
            now.total = Math.min(now.total, now.age + HURRIED_TICKS);
        }
        return true;
    }

    private boolean isWaiting() {
        return bodies.stream().anyMatch(body -> !body.isOver());
    }

    // ---- the job ----

    @Override
    public ServerLevel level() {
        return level;
    }

    @Override
    public boolean tick() {
        if (age++ == 0) {
            show();
        }
        boolean isGone = !wielder.isAlive() || wielder.hasDisconnected();
        boolean isTime = age >= grip.climax() || isGone || wielder.serverLevel() != level;
        boolean isLive = bodies.stream().anyMatch(body -> !body.isDead);
        if (way == Way.MAYHEM && age >= grip.climax() + MAYHEM_FREES) {
            hands = 0;
        }
        for (FinishBody body : List.copyOf(bodies)) {
            body.tick(age, isTime);
        }
        return age >= total || isLive && isGone && !isWaiting();
    }

    @Override
    public void end() {
        try {
            List.copyOf(bodies).forEach(FinishService::endOne);
        } finally {
            BY_WIELDER.remove(wielder.getUUID(), this);
        }
    }

    /** What one throws does not leave the rest held. */
    private static void endOne(FinishBody body) {
        try {
            body.end();
        } catch (RuntimeException failed) {
            LOGGER.error("A finisher could not end on {}", body.victim, failed);
        }
    }

    static void send(ServerLevel level, Vec3 at, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, NEAR, payload);
    }

    /** Every finisher there is, for the tests. */
    static List<FinishService> all() {
        return List.copyOf(BY_WIELDER.values());
    }
}

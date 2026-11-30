package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.SovereignAegisEntity;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.cast.HoldService;
import com.efkrdnz.magical.magic.kinesis.HandMath;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisHold;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.network.KinesisHandPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Telekinesis as it is held: one hand per wielder, from the press to the release.
 *
 * <p>HOLD keeps things on the gaze and lets them go as a throw or a drop. The two mouse buttons are the
 * two powers of the {@link KinesisHold} chosen on the wheel ({@link HoldPower}); one at a time, and
 * while one is at work it moves what is held. AIR is the hand with nothing in it (sneak and hold), where
 * the stances are, and from Tier 3 the buttons are Repulse and Stillness and three notches up is Ascension. The hand itself is
 * {@code selfManaged}: the press is billed on the rung, each power on its own hidden sub-skill, and
 * holding on costs mana by the second. Empty hands cost nothing until they do something.</p>
 *
 * <p>It is made of the wielder's two hands ({@link HandPair}), which guard as well: it takes the ones it
 * needs, and with only one to be had it carries half as much and does nothing that takes two. Sneak and
 * a tap, rather than a hold, calls the {@link ReadyHands} out or puts them away.</p>
 */
public final class KinesisHand implements KinesisService.Job {
    /** What the hand is doing, as the client draws it. Sent by ordinal: add at the end. */
    public enum Phase { END, HOLD, CLENCH, CLAP, AIR, WHIRL, SHAKE, DRINK_LIFE, DRINK_MANA, KNOCK, BATTER, STOW, FOLD, ANIMATE, EXCHANGE, FORK, RESONATE, DRAW, PINCUSHION, HANG, KNOT }

    /** A power that lasts while its button is down lasts no longer than this. */
    private static final int HELD_LIMIT = 200;
    /** Scrolling up this many notches with empty hands is Ascension. */
    private static final int ASCEND_NOTCHES = 3;
    private static final double MASS_ROOM = 2.0D;
    private static final double MASS_CLEARANCE = 2.2D;
    /** Notches further apart than this are not one gesture. */
    private static final int NOTCH_TICKS = 20;
    private static final double ITEM_SWEEP = 12.0D;
    private static final int ITEM_SWEEP_CAP = 64;
    /** A key let go of this soon, with nothing done, was a tap. */
    private static final int TAP_TICKS = TelekinesisExtras.HOLD_GRACE;
    private static final int SYNC_INTERVAL = 5;
    private static final double FALL_SHARE = 0.3D;

    private static final Map<UUID, KinesisHand> ACTIVE = new HashMap<>();

    private final ServerLevel level;
    private final ServerPlayer caster;
    private final MagicSkillDefinition skill;
    private final MagicSkillResolvedStats stats;
    private final int rung;
    private final List<HeldThing> things = new ArrayList<>();
    private final ArrayDeque<float[]> aims = new ArrayDeque<>();
    private HandMass mass;
    private HoldPower active;
    private MagicSkillDefinition activeSkill;
    private boolean activeRight;
    private boolean buttonDown;
    private Phase phase;
    private int phaseAge;
    private int age;
    private double distance;
    private float[] grabAim;
    private boolean wasSneaking;
    private boolean uprootPaid;
    private boolean uprootRefused;
    private boolean growing;
    private int notches;
    private int lastNotch;
    private boolean over;
    private int hands;
    private boolean gestured;
    private boolean heardHeld;

    private KinesisHand(ServerPlayer caster, MagicSkillDefinition skill, MagicSkillResolvedStats stats, int rung, Phase phase) {
        this.level = caster.serverLevel();
        this.caster = caster;
        this.skill = skill;
        this.stats = stats;
        this.rung = rung;
        this.phase = phase;
        this.grabAim = aim();
        this.wasSneaking = caster.isShiftKeyDown();
    }

    // ---- the press ----

    /** The press of a Telekinesis key: take hold of what is aimed at, or say why not. */
    static void begin(ServerPlayer caster, PlayerMagicState state, MagicSkillDefinition skill, MagicSkillResolvedStats stats, boolean sneak) {
        if (ACTIVE.containsKey(caster.getUUID())) {
            return;
        }
        int rung = KinesisLadder.rungOf(skill.id().getPath());
        if (rung < 0) {
            return;
        }
        int free = ReadyHands.free(caster);
        if (sneak) {
            KinesisHand empty = new KinesisHand(caster, skill, stats, rung, Phase.AIR);
            empty.hands = free;
            start(empty);
            return;
        }
        KinesisHand hand = new KinesisHand(caster, skill, stats, rung, Phase.HOLD);
        hand.hands = HandPair.grab(free, rung);
        if (hand.hands == 0) {
            caster.displayClientMessage(Component.translatable("message.magical.kinesis.no_hand"), true);
            return;
        }
        Entity lifted = BrawlService.takeLifted(caster);
        Entity aimed = lifted != null && hand.mayHold(lifted) ? lifted : hand.aimed();
        if (aimed != null) {
            if (hand.mayHold(aimed) && TelekinesisExtras.payFor(caster, state, skill)) {
                hand.take(aimed);
                start(hand);
            }
            return;
        }
        BlockHitResult block = KinesisService.blockRay(caster, KinesisLadder.range(rung));
        if (!KinesisLadder.movesBlocks(rung) || block.getType() != HitResult.Type.BLOCK) {
            TelekinesisModes.nothing(caster);
            return;
        }
        HandMass mass = HandMass.reach(caster, rung, block.getBlockPos());
        if (mass != null && TelekinesisExtras.payFor(caster, state, skill)) {
            hand.mass = mass;
            hand.reachTo(mass.centre(), 1.0D);
            start(hand);
        }
    }

    private static void start(KinesisHand hand) {
        ACTIVE.put(hand.caster.getUUID(), hand);
        KinesisService.start(hand);
        if (hand.phase != Phase.AIR) {
            ReadyHands.letFall(hand.caster, hand.hands);
        }
        hand.sound(MagicalSounds.KINESIS_GRAB.get(), hand.middle(), 0.9F, 1.15F - hand.rung * 0.08F);
        hand.sync();
    }

    /** A gesture from a client; a wielder with no hand up, or a gesture that is not one, is nothing. */
    public static void gesture(ServerPlayer caster, KinesisGesture gesture) {
        KinesisHand hand = ACTIVE.get(caster.getUUID());
        if (gesture == null) {
            return;
        }
        if (hand == null || gesture == KinesisGesture.MODE_NEXT || gesture == KinesisGesture.MODE_PREV) {
            ReadyHands.gesture(caster, gesture);
            return;
        }
        if (com.efkrdnz.magical.magic.skill.kinesis.rend.TearService.gesture(caster, gesture)) {
            return;
        }
        com.efkrdnz.magical.magic.skill.kinesis.soul.ReapService.released(caster, gesture);
        com.efkrdnz.magical.magic.skill.kinesis.sound.ResoundService.released(caster, gesture);
        com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService.released(caster, gesture);
        com.efkrdnz.magical.magic.skill.kinesis.puppet.StringService.released(caster, gesture);
        hand.gestured = true;
        hand.gesture(gesture);
    }

    /** Something was done with the key down, so letting go of it is no tap. */
    static void gestured(ServerPlayer caster) {
        KinesisHand hand = ACTIVE.get(caster.getUUID());
        if (hand != null) {
            hand.gestured = true;
        }
    }

    /** This one thing is let go of where it is; true if it was held. */
    public static boolean letGoOf(ServerPlayer caster, Entity entity) {
        KinesisHand hand = ACTIVE.get(caster.getUUID());
        return hand != null && hand.things.removeIf(held -> held.entity == entity && hand.let(held));
    }

    /** Takes this as well, wherever it is, for a capture; true if it is held. */
    public static boolean takeAlso(ServerPlayer caster, Entity entity) {
        KinesisHand hand = ACTIVE.get(caster.getUUID());
        if (hand == null || hand.phase != Phase.HOLD || !hand.mayHold(entity)) {
            return false;
        }
        hand.take(entity);
        hand.sync();
        return true;
    }

    /** Which of the wielder's hands this is, as a {@link HandPair} mask. */
    int hands() {
        return hands;
    }

    /** Takes the other hand as well, or says that it cannot. */
    private boolean takesBoth() {
        if ((hands | ReadyHands.free(caster)) != HandPair.BOTH) {
            caster.displayClientMessage(Component.translatable("message.magical.kinesis.needs_both"), true);
            return false;
        }
        if (hands != HandPair.BOTH) {
            ReadyHands.letFall(caster, HandPair.BOTH & ~hands);
            hands = HandPair.BOTH;
        }
        return true;
    }

    /** How many things may be held: half with a hand out of service. */
    private int capacity() {
        return HandPair.carried(KinesisLadder.bodies(rung), (hands | ReadyHands.free(caster)) != HandPair.BOTH);
    }

    /** The key is down with nothing in the hand: where the Stance wheel is. */
    public static boolean empty(ServerPlayer caster) {
        KinesisHand hand = ACTIVE.get(caster.getUUID());
        return hand != null && hand.phase == Phase.AIR;
    }

    public static KinesisHand of(ServerPlayer caster) {
        return ACTIVE.get(caster.getUUID());
    }

    /** The wheel: what the buttons do from now on. A Hold the wielder has not reached is nothing. */
    public static void choose(ServerPlayer caster, KinesisHold hold) {
        int rung = KinesisService.rung(caster);
        if (hold == null || rung < 0 || !hold.isKnown(KinesisService.bonds(caster.getData(MagicalAttachments.MAGIC_STATE)))) {
            return;
        }
        PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
        if (hold.name().equals(state.kinesisHold())) {
            return;
        }
        // Nothing is sent back: the client that chose it has written it down, and the hand tells of itself soon enough.
        state.setKinesisHold(hold.name());
    }

    private KinesisHold hold() {
        PlayerMagicState state = caster.getData(MagicalAttachments.MAGIC_STATE);
        return KinesisHold.pick(state.kinesisHold(), KinesisService.bonds(state));
    }

    private Entity aimed() {
        return KinesisService.entityAt(caster, KinesisLadder.range(rung), this::loose);
    }

    /** Not in the hand already. */
    private boolean loose(Entity entity) {
        if (entity instanceof Player player && player.isCreative() || entity.isMultipartEntity()) {
            return false;
        }
        if (mass != null && mass.holds(entity)) {
            return false;
        }
        return things.stream().noneMatch(held -> held.entity == entity);
    }

    private boolean mayHold(Entity entity) {
        if (Math.max(entity.getBbWidth(), entity.getBbHeight()) > HandMath.maxSize(rung)) {
            caster.displayClientMessage(Component.translatable("message.magical.kinesis.too_big"), true);
            return false;
        }
        return !KinesisService.refuses(caster, entity);
    }

    private void take(Entity entity) {
        HeldThing held = HeldThing.take(caster, entity, rung);
        if (things.isEmpty() && mass == null) {
            reachTo(held.centre(), held.size);
        }
        things.add(held);
        KinesisService.motes(level, entity, 12);
        if (rung >= 1 && entity instanceof ItemEntity) {
            sweepItems(entity);
        }
    }

    /** An item taken from Far Hand on brings the loose ones round it too. */
    private void sweepItems(Entity taken) {
        int swept = 0;
        for (Entity entity : Bodies.around(level, caster, taken.getBoundingBox().inflate(ITEM_SWEEP),
                entity -> entity != taken && entity.isAlive() && (entity instanceof ItemEntity || entity instanceof ExperienceOrb))) {
            if (swept++ >= ITEM_SWEEP_CAP) {
                return;
            }
            KinesisService.start(new TelekinesisModes.Steer(level, caster, entity, 0.9D * KinesisLadder.force(rung), 40));
        }
    }

    private void reachTo(Vec3 centre, double size) {
        distance = clampDistance(caster.getEyePosition().distanceTo(centre), size);
    }

    private double clampDistance(double wanted, double size) {
        return Mth.clamp(wanted, 1.5D + size * 0.5D, KinesisLadder.range(rung));
    }

    // ---- the tick ----

    @Override
    public ServerLevel level() {
        return level;
    }

    @Override
    public boolean tick() {
        age++;
        phaseAge++;
        if (over || !caster.isAlive() || caster.level() != level || caster.isSpectator() || caster.hasDisconnected()) {
            return true;
        }
        if (!binding() && interrupted()) {
            return true;
        }
        if (phase == Phase.AIR) {
            return tickAir();
        }
        sample();
        things.removeIf(held -> !held.live(level) && let(held));
        if (mass != null && !mass.live()) {
            mass.drop(skill);
            mass = null;
        }
        if (things.isEmpty() && mass == null && !(active != null && active.lingers())) {
            return true;
        }
        boolean released = released();
        boolean worked = active != null;
        if (worked && work(released)) {
            return true;
        }
        if (active != null && (released || binding())) {
            // What was paid for is seen through, and then the hand opens.
            return false;
        }
        if (released) {
            letGo();
            return true;
        }
        if (age % TelekinesisExtras.UPKEEP_INTERVAL == 0 && !TelekinesisExtras.upkeep(caster, upkeep() + powerUpkeep())) {
            return true;
        }
        if (!worked) {
            takeMore();
            grow();
            carry(1.0D);
        }
        if (age % 4 == 0) {
            things.forEach(held -> KinesisService.motes(level, held.entity, 1));
        }
        if (age % SYNC_INTERVAL == 0 || mass != null && age % 2 == 0) {
            sync();
        }
        return false;
    }

    private boolean binding() {
        return active != null && active.binding();
    }

    /** One tick of the power at work; true when it has opened the hand. */
    private boolean work(boolean released) {
        boolean letGo = active.held() && (released || !buttonDown || phaseAge >= HELD_LIMIT);
        HoldPower.Step step = active.tick(this, phaseAge, letGo);
        if (step == HoldPower.Step.OVER) {
            over = true;
            return true;
        }
        if (step == HoldPower.Step.DONE) {
            finishPower();
        } else if (phaseAge % 2 == 0) {
            sync();
        }
        return false;
    }

    private void finishPower() {
        active = null;
        activeSkill = null;
        enter(Phase.HOLD);
    }

    private int powerUpkeep() {
        return active != null && active.costly() ? stats(activeSkill).manaCost() / 2 : 0;
    }

    private boolean released() {
        return age > TelekinesisExtras.HOLD_GRACE && !HoldService.isHeldSkill(caster, skill.id());
    }

    /** Anything that stops a cast opens the hand. */
    private boolean interrupted() {
        return SovereignAegisEntity.isSealed(caster) || MagicStatusService.castBlocker(caster) != null
                || com.efkrdnz.magical.tower.site.TowerGuard.forbidsMagic(caster);
    }

    private int upkeep() {
        return Math.max(1, stats.manaCost() / 2);
    }

    private float[] aim() {
        return new float[] {caster.getYRot(), caster.getXRot()};
    }

    private void sample() {
        aims.addLast(aim());
        while (aims.size() > HandMath.AIM_TICKS) {
            aims.removeFirst();
        }
    }

    /** Where the hand wants its middle. */
    private Vec3 reach() {
        return caster.getEyePosition().add(caster.getLookAngle().scale(distance));
    }

    /** Everything held, one tick toward the gaze, {@code spread} times as far apart as usual. */
    void carry(double spread) {
        Vec3 look = caster.getLookAngle();
        Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        right = right.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 up = right.cross(look);
        if (mass != null) {
            // A mass that grows is held farther off, or the wielder would be inside it.
            distance = Math.max(distance, Math.min(KinesisLadder.range(rung), MASS_ROOM + mass.radius() * MASS_CLEARANCE));
        }
        Vec3 middle = reach();
        boolean ringed = mass != null;
        double room = ringed ? spread * (1.0D + mass.radius() * 0.6D) : spread;
        int n = ringed ? Math.max(2, things.size()) : things.size();
        for (int i = 0; i < things.size(); i++) {
            double[] slot = HandMath.slot(i, n, room);
            things.get(i).carry(middle.add(right.scale(slot[0])).add(up.scale(slot[1])));
        }
        if (mass != null) {
            mass.tick(middle, growing, uprootPaid);
            growing = false;
        }
    }

    /** Ground keeps coming while the aim is still; past a clump it is an Uproot and that is paid for. */
    private void grow() {
        if (mass == null) {
            return;
        }
        growing = HandMath.angle(grabAim, aim()) <= HandMath.GROWTH_STILL_DEGREES;
        if (growing && mass.wantsUproot() && !uprootPaid && !uprootRefused) {
            uprootPaid = takesBoth() && pay(MagicContent.TELEKINESIS_UPROOT);
            uprootRefused = !uprootPaid;
        }
    }

    /** Sneaking while holding takes one more of what is aimed at, from Hundred Hands on. */
    private void takeMore() {
        boolean sneaking = caster.isShiftKeyDown();
        boolean pressed = sneaking && !wasSneaking;
        wasSneaking = sneaking;
        if (!pressed || rung < 2 || phase != Phase.HOLD || things.size() >= capacity()) {
            return;
        }
        Entity more = aimed();
        if (more == null || !mayHold(more) || !TelekinesisExtras.upkeep(caster, upkeep())) {
            return;
        }
        take(more);
        sound(MagicalSounds.KINESIS_GRAB.get(), more.position(), 0.8F, 1.3F);
        sync();
    }

    private boolean pay(MagicSkillDefinition gesture) {
        return TelekinesisExtras.payFor(caster, caster.getData(MagicalAttachments.MAGIC_STATE), gesture);
    }

    // ---- what a power may ask of the hand ----

    ServerPlayer caster() {
        return caster;
    }

    int rung() {
        return rung;
    }

    List<HeldThing> things() {
        return things;
    }

    /** The ground held, or null. */
    HandMass mass() {
        return mass;
    }

    void forgetThings() {
        things.clear();
    }

    void forgetMass() {
        mass = null;
    }

    List<LivingEntity> bodies() {
        List<LivingEntity> bodies = new ArrayList<>();
        for (HeldThing held : things) {
            if (held.entity instanceof LivingEntity body && body.isAlive()) {
                bodies.add(body);
            }
        }
        return bodies;
    }

    MagicSkillResolvedStats stats(MagicSkillDefinition power) {
        return power.resolve(caster.getData(MagicalAttachments.MAGIC_STATE).tuningFor(power.id()));
    }

    float damage(MagicSkillDefinition power) {
        return stats(power).damage() * KinesisLadder.force(rung);
    }

    /** What a unit of collision is worth, off the rung itself. */
    float impactScale() {
        return stats.damage();
    }

    /** Hurt a body, unless it is one telekinesis spares. */
    void hurt(LivingEntity body, MagicSkillDefinition power, float amount) {
        if (amount > 0.0F && body.isAlive() && !KinesisService.spared(caster, body)) {
            body.invulnerableTime = 0;
            SkillTargets.hurt(level, caster, body, amount, power, false);
        }
    }

    /** Who a swung thing strikes: hostile, not spared, and not in the hand. */
    List<LivingEntity> enemies(AABB box) {
        return Bodies.of(level, LivingEntity.class, box, other -> other != caster && loose(other)
                && SkillTargets.isHostile(caster, other) && !KinesisService.spared(caster, other));
    }

    /** What the wielder looks at: a body not in the hand, else the block, else as far as the hand reaches. */
    Vec3 aimPoint() {
        double range = KinesisLadder.range(rung);
        Entity aimed = aimed();
        if (aimed != null) {
            return aimed.getBoundingBox().getCenter();
        }
        BlockHitResult block = KinesisService.blockRay(caster, range);
        return block.getType() == HitResult.Type.BLOCK ? block.getLocation()
                : caster.getEyePosition().add(caster.getLookAngle().scale(range));
    }

    /** Open the hand: each thing leaves at the velocity {@code way} gives for where it is. */
    void loose(MagicSkillDefinition power, float scale, UnaryOperator<Vec3> way) {
        for (HeldThing held : things) {
            held.release();
            fling(held.entity, way.apply(held.centre()), power, scale);
        }
        things.clear();
        if (mass != null) {
            mass.hurl(way.apply(mass.centre()), power, scale);
            mass = null;
        }
    }

    /** This one leaves at that. */
    void fling(Entity entity, Vec3 velocity, MagicSkillDefinition power, float scale) {
        if (entity instanceof LivingEntity body) {
            Thrown.launch(caster, body, velocity, power, scale, null);
            return;
        }
        if (entity instanceof Projectile projectile) {
            projectile.setOwner(caster);
        }
        KinesisService.impel(entity, velocity);
    }

    /** Whether letting go now would be a throw. */
    boolean isFlicked() {
        return HandMath.turn(aims) >= HandMath.FLICK_DEGREES;
    }

    /** What something moving like this would leave the hand with. */
    Vec3 parting(Vec3 velocity) {
        return isFlicked() ? HandMath.thrown(velocity, caster.getLookAngle(), rung, stats.speed()) : velocity.scale(FALL_SHARE);
    }

    // ---- letting go ----

    /** The release: a moving aim throws, a still one drops. */
    private void letGo() {
        boolean flick = isFlicked();
        Vec3 look = caster.getLookAngle();
        for (HeldThing held : things) {
            held.release();
            Vec3 velocity = flick ? HandMath.thrown(held.velocity(), look, rung, stats.speed()) : held.velocity().scale(FALL_SHARE);
            if (flick) {
                fling(held.entity, velocity, skill, stats.damage());
            } else {
                KinesisService.impel(held.entity, velocity);
            }
        }
        things.clear();
        if (mass != null) {
            mass.hurl(flick ? HandMath.thrown(mass.velocity(), look, rung, stats.speed()) : Vec3.ZERO, skill, stats.damage());
            mass = null;
        }
        if (flick) {
            sound(MagicalSounds.KINESIS_THROW.get(), caster.position(), 1.0F, 1.1F - rung * 0.06F);
        }
        over = true;
    }

    private boolean let(HeldThing held) {
        held.release();
        return true;
    }

    // ---- the gestures ----

    /** A gesture from the wielder; whatever is not theirs yet, or does not fit, is ignored. */
    private void gesture(KinesisGesture gesture) {
        if (over || interrupted()) {
            return;
        }
        if (phase == Phase.AIR) {
            airGesture(gesture);
            return;
        }
        switch (gesture) {
            case NEARER, FARTHER -> {
                int way = gesture == KinesisGesture.FARTHER ? 1 : -1;
                if (active == null || !active.notch(way)) {
                    scroll(way);
                }
            }
            case LEFT -> press(false);
            case RIGHT -> press(true);
            case LEFT_UP -> lift(false);
            case RIGHT_UP -> lift(true);
        }
    }

    /** A button of the Hold. Refusing is free; one power works at a time. */
    private void press(boolean right) {
        KinesisHold hold = hold();
        if (active != null || phase != Phase.HOLD || !hold.has(right, KinesisService.bonds(caster.getData(MagicalAttachments.MAGIC_STATE)))) {
            return;
        }
        MagicSkillDefinition power = MagicContent.get(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, hold.power(right)));
        HoldPower maker = HoldPowers.make(power);
        if (maker == null) {
            return;
        }
        String refusal = hold.worksOn(right, bodies().size(), mass != null) ? maker.refusal(this)
                : hold == KinesisHold.RAM ? "message.magical.kinesis.needs_two" : "message.magical.kinesis.needs_body";
        if (refusal != null) {
            caster.displayClientMessage(Component.translatable(refusal), true);
            return;
        }
        if (maker.twoHanded() && !takesBoth() || !pay(power)) {
            return;
        }
        active = maker;
        activeSkill = power;
        activeRight = right;
        buttonDown = true;
        enter(maker.phase());
    }

    private void lift(boolean right) {
        if (right == activeRight) {
            buttonDown = false;
        }
    }

    private void scroll(int way) {
        double size = mass != null ? mass.radius() * 2.0D : things.isEmpty() ? 1.0D : things.get(0).size;
        distance = clampDistance(distance + way * Math.max(1.0D, distance * 0.08D), size);
    }

    private void enter(Phase next) {
        phase = next;
        phaseAge = 0;
        sync();
    }

    // ---- empty hands ----

    private boolean tickAir() {
        boolean held = HoldService.isHeldSkill(caster, skill.id());
        boolean letGo = heardHeld && !held;
        heardHeld |= held;
        if (!gestured && age <= TAP_TICKS + 1 && (letGo || age > TAP_TICKS && !heardHeld)) {
            ReadyHands.toggle(caster);
            return true;
        }
        if (age % SYNC_INTERVAL == 0) {
            sync();
        }
        return letGo || released();
    }

    private void airGesture(KinesisGesture gesture) {
        boolean clap = gesture == KinesisGesture.RIGHT;
        if ((clap || gesture == KinesisGesture.LEFT)
                && KinesisService.secondPress(caster, MagicContent.TELEKINESIS_ASCENSION.id(), clap)) {
            sound(MagicalSounds.KINESIS_CLAP.get(), caster.position(), 1.6F, 0.6F);
            return;
        }
        switch (gesture) {
            case RIGHT -> cast(2, MagicContent.TELEKINESIS_REPULSE);
            case LEFT -> cast(3, MagicContent.TELEKINESIS_STILLNESS);
            case FARTHER -> {
                notches = age - lastNotch > NOTCH_TICKS ? 1 : notches + 1;
                lastNotch = age;
                if (rung >= 4 && notches >= ASCEND_NOTCHES) {
                    notches = 0;
                    cast(4, MagicContent.TELEKINESIS_ASCENSION);
                }
            }
            case NEARER -> notches = 0;
            case LEFT_UP, RIGHT_UP -> { }
        }
    }

    private void cast(int from, MagicSkillDefinition gesture) {
        if (rung >= from && takesBoth()) {
            MagicCastingService.castById(caster, gesture.id(), false);
        }
    }

    // ---- the end ----

    @Override
    public void end() {
        ACTIVE.remove(caster.getUUID(), this);
        for (HeldThing held : things) {
            held.release();
        }
        things.clear();
        if (mass != null) {
            mass.drop(skill);
            mass = null;
        }
        phase = Phase.END;
        sync();
    }

    /** Where what is held has its middle. */
    Vec3 middle() {
        if (mass != null) {
            return mass.centre();
        }
        if (things.isEmpty()) {
            return caster.getEyePosition().add(caster.getLookAngle().scale(2.0D));
        }
        Vec3 sum = Vec3.ZERO;
        for (HeldThing held : things) {
            sum = sum.add(held.centre());
        }
        return sum.scale(1.0D / things.size());
    }

    void sound(SoundEvent event, Vec3 at, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, volume, pitch);
    }

    private void sync() {
        List<Integer> ids = new ArrayList<>(things.size());
        for (HeldThing held : things) {
            ids.add(held.entity.getId());
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(caster, new KinesisHandPayload(caster.getId(), phase.ordinal(), rung,
                hold().ordinal(), active == null ? phaseAge : active.shown(phaseAge), hands, ids, mass == null ? 0.0F : (float) mass.radius(), mass == null ? Vec3.ZERO : mass.centre()));
    }

    // ---- for tests ----

    public Phase phase() {
        return phase;
    }

    public int heldThings() {
        return things.size();
    }

    public int heldBlocks() {
        return mass == null ? 0 : mass.size();
    }
}

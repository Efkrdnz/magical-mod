package com.efkrdnz.magical.magic.skill.kinesis.puppet;

import com.efkrdnz.magical.magic.service.Bodies;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.puppet.PuppetAct;
import com.efkrdnz.magical.magic.kinesis.puppet.Puppetry;
import com.efkrdnz.magical.magic.kinesis.puppet.Strand;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.network.PuppetWorkPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A body worked on its strings. A button kept down on a hand whose strings are in a body takes its mind from it: it
 * walks where its wielder looks and fights what is nearest there ({@link PuppetFight}). Let go of, it hangs a second;
 * let go of sneaking, it is jerked up and thrown down, and what that kills comes off its strings ({@code
 * Finisher.UNSTRUNG}). A player is worked on their own client, because a server cannot move one.
 */
public final class PuppetWork {
    /** On a mob whose mind this took, so one saved while it was worked has it back when it is loaded. */
    private static final String TOOK = "magical:puppeted";
    private static final double FALL = 0.08D;
    private static final double HOP = 0.42D;
    /** How near what it walks to is near enough. */
    private static final double THERE = 0.8D;
    /** How far a blow reaches past the two bodies' edges. */
    private static final double REACH = 1.2D;
    private static final double SIGHT = 32.0D;
    private static final int UPKEEP_EVERY = 20;
    private static final int TELL_EVERY = 5;

    /** By the body's id. */
    private static final Map<UUID, PuppetWork> WORKED = new HashMap<>();
    /** A player who has been worked, until when they cannot be again. */
    private static final Map<UUID, Long> RESTED = new HashMap<>();

    enum State { WORK, HANG, JERK }

    final ServerPlayer wielder;
    final LivingEntity body;
    final int side;
    State state = State.WORK;
    private int age;
    private int stateAge;
    private long nextBlow;
    private double jerkFrom;
    private Vec3 to;

    private PuppetWork(ServerPlayer wielder, LivingEntity body, int side) {
        this.wielder = wielder;
        this.body = body;
        this.side = side;
        this.to = body.position();
    }

    // ---- what others ask ----

    /** Whether somebody works this body now: nothing else moves it. */
    public static boolean isWorked(Entity body) {
        return body != null && WORKED.containsKey(body.getUUID());
    }

    /** Whether this wielder works it: it is on their side. */
    static boolean isWorkedBy(ServerPlayer wielder, Entity body) {
        PuppetWork work = body == null ? null : WORKED.get(body.getUUID());
        return work != null && work.wielder == wielder;
    }

    /** Whether a hand of theirs is at one. */
    static boolean works(ServerPlayer wielder, int side) {
        return WORKED.values().stream().anyMatch(work -> work.wielder == wielder && (work.side & side) != 0);
    }

    // ---- begun ----

    /** The button has been down long enough on a hand with strings in a body: true if it took one. */
    static boolean start(StringService strings, ServerPlayer player, int side) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (Line line : strings.lines) {
            if (line.side != side || !line.isHooked() || line.draws || !(line.body instanceof LivingEntity living) || !mayWork(player, living)) {
                continue;
            }
            Vec3 off = living.getBoundingBox().getCenter().subtract(eye);
            double aside = off.subtract(look.scale(Math.max(0.0D, off.dot(look)))).length();
            if (aside < nearest) {
                nearest = aside;
                best = living;
            }
        }
        if (best == null) {
            return false;
        }
        MagicSkillResolvedStats stats = stats(player);
        if (!StringService.pay(player, stats.manaCost())) {
            return false;
        }
        PuppetWork work = new PuppetWork(player, best, side);
        WORKED.put(best.getUUID(), work);
        if (best instanceof Player) {
            RESTED.put(best.getUUID(), player.serverLevel().getGameTime() + Puppetry.PLAYER_TICKS + Puppetry.PLAYER_AGAIN);
        }
        take(best);
        work.tell();
        StringService.act(player, side, PuppetAct.WORK, 0);
        StringService.soundAt(player.serverLevel(), best.position(), MagicalSounds.PUPPET_STRAIN.get(), 0.8F, 1.2F);
        return true;
    }

    /** Whether this wielder may work it now. */
    static boolean mayWork(ServerPlayer player, LivingEntity body) {
        if (!body.isAlive() || isWorked(body) || Ties.isTied(body) || FinishService.has(body) || KinesisService.spared(player, body)
                || !Puppetry.workable(body.getMaxHealth(), false)) {
            return false;
        }
        if (body instanceof Player other) {
            Long rested = RESTED.get(other.getUUID());
            return player.canHarmPlayer(other) && !other.isCreative() && !other.isSpectator()
                    && (rested == null || player.serverLevel().getGameTime() >= rested);
        }
        return true;
    }

    private static void take(LivingEntity body) {
        if (body instanceof Mob mob) {
            if (!mob.isNoAi()) {
                mob.setNoAi(true);
                mob.getPersistentData().putBoolean(TOOK, true);
            }
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }

    private static void giveBack(LivingEntity body) {
        if (body instanceof Mob mob && mob.getPersistentData().getBoolean(TOOK)) {
            mob.getPersistentData().remove(TOOK);
            mob.setNoAi(false);
        }
    }

    /** Joined the world: one that was a puppet when it was saved is its own again. */
    public static void joined(LivingEntity body) {
        if (body.getPersistentData().contains(TOOK) && !isWorked(body)) {
            giveBack(body);
        }
    }

    // ---- let go ----

    /** That hand's button is up. */
    static void released(ServerPlayer player, int side, boolean isSneaking) {
        for (PuppetWork work : List.copyOf(WORKED.values())) {
            if (work.wielder == player && work.side == side && work.state == State.WORK) {
                work.become(isSneaking ? State.JERK : State.HANG);
                StringService.act(player, side, isSneaking ? PuppetAct.JERK : PuppetAct.SLACKEN, 0);
                if (isSneaking) {
                    StringService.soundAt(player.serverLevel(), work.body.position(), MagicalSounds.PUPPET_SNAP.get(), 1.0F, 0.6F);
                }
            }
        }
    }

    /** Everything this wielder works is its own again. */
    static void endAll(UUID wielder) {
        for (PuppetWork work : List.copyOf(WORKED.values())) {
            if (work.wielder.getUUID().equals(wielder)) {
                work.end();
            }
        }
    }

    public static void clear() {
        for (PuppetWork work : List.copyOf(WORKED.values())) {
            giveBack(work.body);
        }
        WORKED.clear();
        RESTED.clear();
    }

    private void become(State next) {
        state = next;
        stateAge = 0;
        jerkFrom = body.getY();
        tell();
    }

    private void end() {
        if (WORKED.remove(body.getUUID(), this)) {
            giveBack(body);
            // Whoever is watching the body is told, whether its wielder is still here or not: a player puppet's own
            // client walks them until it hears.
            if (!(body instanceof ServerPlayer gone && gone.hasDisconnected())) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(body, PuppetWorkPayload.ended(wielder.getId(), body.getId()));
            }
        }
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        RESTED.values().removeIf(until -> until < now);
        for (PuppetWork work : List.copyOf(WORKED.values())) {
            work.tick();
        }
    }

    private void tick() {
        age++;
        stateAge++;
        if (!body.isAlive() || body.level() != wielder.level() || !wielder.isAlive() || wielder.hasDisconnected() || !hasStrings()
                || FinishService.has(body) || !KinesisService.within(wielder.serverLevel(), body.position())) {
            end();
            return;
        }
        switch (state) {
            case WORK -> work();
            case HANG -> {
                fall();
                if (stateAge >= Puppetry.HANGS) {
                    end();
                }
            }
            case JERK -> jerk();
        }
    }

    private boolean hasStrings() {
        if (state == State.JERK) {
            return true;
        }
        for (Line line : StringService.lines(wielder)) {
            if (line.side == side && line.isHooked() && line.isIn(body)) {
                return true;
            }
        }
        return false;
    }

    private void work() {
        if (body instanceof Player && stateAge > Puppetry.PLAYER_TICKS) {
            become(State.HANG);
            return;
        }
        if (age % UPKEEP_EVERY == 0 && !StringService.pay(wielder, Math.max(1, stats(wielder).manaCost() * 2 / 3))) {
            become(State.HANG);
            return;
        }
        Vec3 aim = aim();
        LivingEntity target = PuppetFight.target(wielder, body, aim);
        Vec3 goal = aim;
        if (target != null) {
            double reach = (body.getBbWidth() + target.getBbWidth()) * 0.5D + REACH;
            if (PuppetFight.isRanged(body) || body.distanceTo(target) <= reach) {
                goal = body.position();
                face(target.position());
                long now = wielder.serverLevel().getGameTime();
                if (now >= nextBlow) {
                    nextBlow = now + Puppetry.BLOWS_EVERY;
                    PuppetFight.strike(wielder, body, target);
                    StringService.act(wielder, side, PuppetAct.TUG, 0);
                }
            } else {
                goal = target.position();
            }
        }
        // Never further than its strings let it.
        Vec3 hand = Line.held(wielder, 1.0F);
        Vec3 off = goal.subtract(hand);
        if (off.length() > Strand.LONGEST - 1.0D) {
            goal = hand.add(off.normalize().scale(Strand.LONGEST - 1.0D));
        }
        to = goal;
        walk(goal);
        for (Line line : StringService.lines(wielder)) {
            if (line.isIn(body)) {
                line.length = Strand.length(Math.max(line.length, hand.distanceTo(line.far())));
            }
        }
        if (age % TELL_EVERY == 0) {
            tell();
        }
    }

    /** Where its wielder looks, as far as they can see. */
    private Vec3 aim() {
        Vec3 eye = wielder.getEyePosition();
        Vec3 end = TowerGuard.clip(wielder.level(), eye, eye.add(wielder.getLookAngle().scale(SIGHT)));
        var hit = wielder.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder));
        Vec3 far = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
        // A body looked at is where it is sent, not the ground behind it.
        var looked = ProjectileUtil.getEntityHitResult(wielder.level(), wielder, eye, far,
                new AABB(eye, far).inflate(1.0D),
                other -> other != body && other instanceof LivingEntity && other.isPickable() && Bodies.isBody(other),
                0.3F);
        return looked == null ? far : looked.getEntity().getBoundingBox().getCenter();
    }

    private void walk(Vec3 goal) {
        if (body instanceof Player) {
            // Their own client walks them, toward what it is told.
            return;
        }
        Vec3 step = body.position().distanceTo(goal) < THERE ? Vec3.ZERO : Puppetry.walk(body.position(), goal, pace());
        Vec3 was = body.getDeltaMovement();
        double y = body.onGround() ? 0.0D : (was.y - FALL) * 0.98D;
        if (body.horizontalCollision && body.onGround() && step.lengthSqr() > 0.0D) {
            y = HOP;
        }
        move(new Vec3(step.x, y, step.z));
        if (step.lengthSqr() > 1.0E-4D) {
            face(body.position().add(step));
        }
    }

    private void fall() {
        if (body instanceof Player) {
            return;
        }
        Vec3 was = body.getDeltaMovement();
        move(new Vec3(was.x * 0.5D, body.onGround() ? 0.0D : (was.y - FALL) * 0.98D, was.z * 0.5D));
    }

    private void move(Vec3 by) {
        body.setDeltaMovement(by);
        body.move(MoverType.SELF, by);
        if (body.onGround() && by.y < 0.0D) {
            body.setDeltaMovement(by.x, 0.0D, by.z);
        }
        body.hurtMarked = true;
    }

    private void face(Vec3 at) {
        Vec3 d = at.subtract(body.position());
        if (d.horizontalDistanceSqr() < 1.0E-4D) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        body.setYRot(yaw);
        body.setYHeadRot(yaw);
        body.setYBodyRot(yaw);
    }

    /** Blocks a tick it would walk on its own. */
    private double pace() {
        var speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed == null ? Puppetry.LEAST_PACE : speed.getBaseValue() * 0.5D;
    }

    private void jerk() {
        if (body instanceof Player) {
            if (stateAge == 1) {
                KinesisService.impel(body, new Vec3(0.0D, 0.9D, 0.0D));
            } else if (stateAge == Puppetry.JERK_DOWN) {
                KinesisService.impel(body, new Vec3(0.0D, -1.6D, 0.0D));
            }
        } else {
            double high = jerkFrom + Puppetry.jerked(stateAge);
            move(new Vec3(0.0D, high - body.getY(), 0.0D));
        }
        if (stateAge >= Puppetry.JERK_TICKS) {
            thrownDown();
        }
    }

    private void thrownDown() {
        ServerLevel level = wielder.serverLevel();
        // The strings come out of it, whatever happens to it.
        StringService.dropIn(wielder, body);
        end();
        if (body instanceof Creeper creeper) {
            level.explode(creeper, creeper.getX(), creeper.getY(), creeper.getZ(), creeper.isPowered() ? 6.0F : 3.0F, Level.ExplosionInteraction.MOB);
            creeper.discard();
            return;
        }
        float damage = stats(wielder).damage() > 0.0F ? stats(wielder).damage() : Puppetry.JERK_DAMAGE;
        FinishService.jerking(wielder, body, () -> MagicDamageService.hurt(body, level.damageSources().indirectMagic(wielder, wielder), damage, MagicContent.PUPPET_WORK.id()));
        StringService.soundAt(level, body.position(), MagicalSounds.KINESIS_IMPACT.get(), 1.0F, 0.8F);
    }

    // ---- told ----

    private void tell() {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(body, new PuppetWorkPayload(wielder.getId(), body.getId(), side, state.ordinal() + 1,
                (float) to.x, (float) to.y, (float) to.z));
    }

    static MagicSkillResolvedStats stats(ServerPlayer player) {
        return MagicContent.PUPPET_WORK.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.PUPPET_WORK.id()));
    }

    /** For the tests and the debug command. */
    public static String describe(ServerPlayer player) {
        return WORKED.values().stream().filter(work -> work.wielder == player)
                .map(work -> work.body.getName().getString() + " " + work.state + " " + (work.side == HandPair.LEFT ? "left" : "right")).toList().toString();
    }
}

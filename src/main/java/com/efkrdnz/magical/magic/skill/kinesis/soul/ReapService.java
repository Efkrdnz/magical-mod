package com.efkrdnz.magical.magic.skill.kinesis.soul;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity.State;
import com.efkrdnz.magical.magic.ClassXpService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandMath;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.InstantKill;
import com.efkrdnz.magical.magic.kinesis.KinesisGesture;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.Strike;
import com.efkrdnz.magical.magic.kinesis.soul.Cord;
import com.efkrdnz.magical.magic.kinesis.soul.PullPose;
import com.efkrdnz.magical.magic.kinesis.soul.SoulMath;
import com.efkrdnz.magical.magic.kinesis.soul.SpareHands;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisModes;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.network.HandStrikePayload;
import com.efkrdnz.magical.network.SpareClawPayload;
import com.efkrdnz.magical.network.SpareHandsPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Reap stance: a button is a hand that goes into a body and holds its soul until the button is up. The body stands
 * empty meanwhile, what strikes the soul wounds the body, and the cord between them ({@link Cord}) hurts when it is
 * drawn out and kills when it snaps. A body killed so leaves its soul with the wielder: a spare hand.
 */
public final class ReapService {
    private static final int RUNG = HandBond.RUNG;
    private static final double REACH = 14.0D;
    /** With nothing in its way a hand that takes nothing goes this far. */
    private static final double NOTHING = 4.0D;
    /** The button of the other hand this soon is both hands together. */
    private static final int TOGETHER = Strike.PUNCH.lands();
    private static final int PLAYER_TICKS = 60;
    private static final int PLAYER_IMMUNE = 200;
    /** What a snap does to a body it may not kill, at the damage the skill starts with. */
    private static final float SNAP_DAMAGE = 24.0F;
    private static final double THROW_SPEED = 1.5D;
    private static final int FLIGHT = 14;
    private static final int HOMING = 24;
    /** Ticks a hand takes home after it has let go. */
    private static final int HAND_HOME = 10;
    private static final int MISS_TICKS = 13;
    private static final int XP_EVERY = 20;

    private static final double CLAWS_WITHIN = 10.0D;
    private static final int CLAW_EVERY = 30;
    private static final int CLAW_LANDS = 4;
    private static final int CLAW_AT = 100;
    private static final float CLAW_SHARE = 0.5F;
    private static final double SPARE_WITHIN = 24.0D;
    private static final int SPARE_SYNC = 40;

    private static final Map<UUID, ReapService> WIELDERS = new HashMap<>();
    private static final Map<UUID, Long> IMMUNE = new HashMap<>();

    /** One hand at it, from the press until it is home. */
    private static final class Pull {
        final int hand;
        final int price;
        final LivingEntity body;
        final PulledSoulEntity soul;
        final ArrayDeque<float[]> aims = new ArrayDeque<>();
        boolean held = true;
        boolean taken;
        double distance = SoulMath.HELD;
        Vec3 velocity = Vec3.ZERO;
        int age;
        int since;
        int letGo = -1;

        Pull(int hand, int price, LivingEntity body, PulledSoulEntity soul) {
            this.hand = hand;
            this.price = price;
            this.body = body;
            this.soul = soul;
        }

        void become(State state) {
            soul.become(state);
            since = 0;
        }

        boolean isOver() {
            return soul.isRemoved() && (letGo < 0 || letGo >= HAND_HOME);
        }
    }

    /** The other hand, at a soul. */
    private static final class Blow {
        final int hand;
        final int total;
        int age;

        Blow(int hand, int total) {
            this.hand = hand;
            this.total = total;
        }
    }

    private record Claw(UUID target, int lands) {}

    private final List<Pull> pulls = new ArrayList<>();
    private final List<Blow> blows = new ArrayList<>();
    private final List<Claw> claws = new ArrayList<>();
    private SpareHands spares = SpareHands.NONE;
    private int told = -1;
    private int nextHand;
    private long nextClaw;
    private long nextXp;

    private ReapService() {}

    public static void register() {
        for (MagicSkillDefinition skill : List.of(MagicContent.REAP_PULL, MagicContent.REAP_LEAVE, MagicContent.REAP_ANIMATE, MagicContent.REAP_EXCHANGE)) {
            new TelekinesisModes.ModeModule(skill, (ctx, player, rung) -> TelekinesisModes.says(player, "message.magical.kinesis.reap")).register();
        }
    }

    // ---- what others ask ----

    /** The hands that are in somebody, or on their way there or back. */
    public static int hands(ServerPlayer player) {
        ReapService reaper = WIELDERS.get(player.getUUID());
        int mask = SpiritService.drawing(player) ? HandPair.BOTH : 0;
        if (reaper != null) {
            for (Pull pull : reaper.pulls) {
                mask |= pull.isOver() ? 0 : pull.hand;
            }
            for (Blow blow : reaper.blows) {
                mask |= blow.hand;
            }
        }
        return mask;
    }

    public static boolean owns(UUID wielder, PulledSoulEntity soul) {
        ReapService reaper = WIELDERS.get(wielder);
        return reaper != null && reaper.pulls.stream().anyMatch(pull -> pull.soul == soul);
    }

    /** Every soul of this wielder's that is out, or on its way out. */
    public static List<PulledSoulEntity> souls(ServerPlayer player) {
        ReapService reaper = WIELDERS.get(player.getUUID());
        return reaper == null ? List.of() : reaper.pulls.stream().map(pull -> pull.soul).filter(soul -> !soul.isRemoved() && soul.body() != null).toList();
    }

    public static int spares(ServerPlayer player) {
        ReapService reaper = WIELDERS.get(player.getUUID());
        return reaper == null ? 0 : reaper.spares.live(now(player)).count();
    }

    /** One more, as after a kill. */
    public static void give(ServerPlayer player) {
        ReapService reaper = of(player);
        reaper.spares = reaper.spares.live(now(player)).take(now(player));
        player.displayClientMessage(Component.translatable("message.magical.kinesis.reap.spare", reaper.spares.count()), true);
        reaper.tell(player);
    }

    /** One fewer; false where there is none. */
    public static boolean spend(ServerPlayer player) {
        ReapService reaper = WIELDERS.get(player.getUUID());
        if (reaper == null || spares(player) == 0) {
            return false;
        }
        reaper.spares = reaper.spares.live(now(player)).spend();
        reaper.tell(player);
        return true;
    }

    public static void forget(UUID id) {
        ReapService reaper = WIELDERS.remove(id);
        if (reaper != null) {
            reaper.pulls.forEach(ReapService::end);
        }
    }

    public static void clear() {
        List.copyOf(WIELDERS.keySet()).forEach(ReapService::forget);
        IMMUNE.clear();
    }

    /** The hands are put away: what they hold is let go of. */
    public static void letGo(UUID id) {
        ReapService reaper = WIELDERS.get(id);
        if (reaper != null) {
            reaper.pulls.forEach(pull -> pull.held = false);
            reaper.blows.clear();
        }
    }

    private static ReapService of(ServerPlayer player) {
        return WIELDERS.computeIfAbsent(player.getUUID(), id -> new ReapService());
    }

    private static long now(ServerPlayer player) {
        return player.serverLevel().getGameTime();
    }

    // ---- the press ----

    public static void press(ServerPlayer player, int side) {
        ReapService reaper = of(player);
        if (SpiritService.isOut(player)) {
            // Out of the body, a button brings the spirit home.
            SpiritService.both(player);
            return;
        }
        // The other hand's pull only just begun: both buttons together, and the wielder leaves their own body.
        Pull begun = reaper.begun(HandPair.BOTH & ~side);
        if (begun != null && (ReadyHands.free(player) & side) != 0) {
            reaper.pulls.remove(begun);
            end(begun);
            refund(player, begun.price);
            SpiritService.both(player);
            return;
        }
        if ((ReadyHands.free(player) & side) == 0) {
            return;
        }
        MagicSkillResolvedStats stats = stats(player);
        if (aimed(player, REACH * stats.size()) != null) {
            reaper.strike(player, side, stats);
        } else {
            reaper.pull(player, side, stats);
        }
    }

    private Pull begun(int side) {
        for (Pull pull : pulls) {
            if (pull.hand == side && pull.age < TOGETHER && pull.held) {
                return pull;
            }
        }
        return null;
    }

    private void pull(ServerPlayer player, int side, MagicSkillResolvedStats stats) {
        Entity aimed = KinesisService.entityAt(player, REACH * stats.size(), entity -> entity instanceof LivingEntity);
        LivingEntity body = aimed instanceof LivingEntity living ? living : null;
        if (body != null && refuses(player, body)) {
            body = null;
        }
        if (body != null && !pay(player, stats.manaCost())) {
            return;
        }
        PulledSoulEntity soul = body != null ? PulledSoulEntity.reach(player, side, body)
                : PulledSoulEntity.miss(player, side, aimed != null ? chest(aimed) : ahead(player));
        pulls.add(new Pull(side, body == null ? 0 : stats.manaCost(), body, soul));
        sound(player.serverLevel(), player.getEyePosition(), MagicalSounds.REAP_REACH.get(), 0.7F, body == null ? 0.85F : 1.0F);
    }

    private static boolean refuses(ServerPlayer player, LivingEntity body) {
        if (KinesisService.refuses(player, body)) {
            return true;
        }
        if (!SoulRules.mayTake(player, body)) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.reap.no_soul"), true);
            return true;
        }
        if (IMMUNE.getOrDefault(body.getUUID(), 0L) > now(player)) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.reap.clings"), true);
            return true;
        }
        return false;
    }

    private static Vec3 ahead(ServerPlayer player) {
        BlockHitResult wall = KinesisService.blockRay(player, NOTHING);
        double far = wall.getType() == HitResult.Type.MISS ? NOTHING : Math.max(1.0D, wall.getLocation().distanceTo(player.getEyePosition()) - 0.4D);
        return player.getEyePosition().add(player.getLookAngle().scale(far));
    }

    /** The soul in the crosshair, of anybody's. */
    private static PulledSoulEntity aimed(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockHitResult wall = KinesisService.blockRay(player, range);
        Vec3 end = wall.getType() == HitResult.Type.MISS ? eye.add(look.scale(range)) : wall.getLocation();
        return player.level().getEntitiesOfClass(PulledSoulEntity.class, new AABB(eye, end).inflate(1.0D),
                        soul -> soul.state().isOut() && soul.getBoundingBox().inflate(0.35D).clip(eye, end).isPresent())
                .stream().min(Comparator.comparingDouble(soul -> soul.distanceToSqr(eye))).orElse(null);
    }

    private void strike(ServerPlayer player, int side, MagicSkillResolvedStats stats) {
        if (!pay(player, Math.max(1, stats.manaCost() / 2))) {
            return;
        }
        int ticks = Math.max(Strike.PUNCH.lands() + 3, stats.cooldownTicks());
        blows.add(new Blow(side, ticks));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new HandStrikePayload(player.getId(), side, Strike.PUNCH.ordinal(), RUNG, stats.size(), ticks));
        sound(player.serverLevel(), player.getEyePosition(), MagicalSounds.KINESIS_THROW.get(), 0.45F, 1.1F);
    }

    /** True for a button or a notch that was the hand's of a soul. */
    public static boolean gesture(ServerPlayer player, KinesisGesture gesture) {
        if (SpiritService.gesture(player, gesture)) {
            return true;
        }
        ReapService reaper = WIELDERS.get(player.getUUID());
        if (reaper == null) {
            return false;
        }
        return switch (gesture) {
            case LEFT_UP -> reaper.release(HandPair.LEFT);
            case RIGHT_UP -> reaper.release(HandPair.RIGHT);
            case FARTHER -> reaper.scroll(1);
            case NEARER -> reaper.scroll(-1);
            default -> false;
        };
    }

    /** A button is up, whatever else its wielder is at. */
    public static void released(ServerPlayer player, KinesisGesture gesture) {
        if (gesture == KinesisGesture.LEFT_UP || gesture == KinesisGesture.RIGHT_UP) {
            gesture(player, gesture);
        }
    }

    private boolean release(int hand) {
        boolean ours = false;
        for (Pull pull : pulls) {
            if (pull.hand == hand && pull.held) {
                pull.held = false;
                ours = true;
            }
        }
        return ours;
    }

    private boolean scroll(int notch) {
        boolean ours = false;
        for (Pull pull : pulls) {
            if (pull.held && pull.soul.state() == State.OUT) {
                pull.distance = SoulMath.reach(pull.distance, notch);
                ours = true;
            }
        }
        return ours;
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, ReapService> entry : List.copyOf(WIELDERS.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || KinesisService.authority(player.getData(MagicalAttachments.MAGIC_STATE)) != HandBond.SOUL) {
                forget(entry.getKey());
            } else {
                entry.getValue().tick(player);
            }
        }
        long now = server.overworld().getGameTime();
        if (now % 100 == 0) {
            IMMUNE.values().removeIf(until -> until <= now);
        }
    }

    private void tick(ServerPlayer player) {
        for (Pull pull : List.copyOf(pulls)) {
            pull.age++;
            pull.since++;
            if (pull.letGo >= 0) {
                pull.letGo++;
            }
            if (!pull.soul.isRemoved()) {
                move(player, pull);
            }
            if (pull.isOver()) {
                pulls.remove(pull);
            }
        }
        for (Blow blow : List.copyOf(blows)) {
            if (++blow.age == Strike.PUNCH.lands()) {
                land(player);
            }
            if (blow.age >= blow.total) {
                blows.remove(blow);
            }
        }
        claw(player);
        int count = spares.count();
        spares = spares.live(now(player));
        if (count != spares.count() || told != spares.count() || count > 0 && player.tickCount % SPARE_SYNC == 0) {
            tell(player);
        }
    }

    private void tell(ServerPlayer player) {
        told = spares.count();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SpareHandsPayload(player.getId(), told));
    }

    private void move(ServerPlayer player, Pull pull) {
        ServerLevel level = player.serverLevel();
        boolean gone = !player.isAlive() || player.level() != pull.soul.level();
        if (pull.body == null) {
            if (gone || pull.age >= MISS_TICKS) {
                pull.soul.discard();
            }
            return;
        }
        if (gone || pull.body.isRemoved() || pull.body.level() != pull.soul.level() || !pull.body.isAlive()) {
            end(pull);
            return;
        }
        switch (pull.soul.state()) {
            case REACHING -> reach(player, pull, level);
            case OUT -> hold(player, pull, level);
            case THROWN -> fly(player, pull, level);
            case RETURNING -> goHome(pull, level);
            case MISSED -> pull.soul.discard();
        }
    }

    private void reach(ServerPlayer player, Pull pull, ServerLevel level) {
        pull.soul.moveTo(pull.body.getX(), pull.body.getY(), pull.body.getZ(), pull.body.getYRot(), 0.0F);
        double range = REACH * stats(player).size() + 6.0D;
        if (player.distanceToSqr(pull.body) > range * range) {
            letGo(pull);
            pull.soul.discard();
            return;
        }
        Vec3 chest = chest(pull.body);
        if (pull.age == (int) PullPose.IN) {
            sound(level, chest, MagicalSounds.REAP_PULL.get(), 1.0F, 1.0F);
            level.sendParticles(ParticleTypes.SCULK_SOUL, chest.x, chest.y, chest.z, 6, 0.15D, 0.2D, 0.15D, 0.02D);
        }
        if (pull.age >= (int) PullPose.CLOSED) {
            takeOut(player, pull, level, chest);
        }
    }

    private void takeOut(ServerPlayer player, Pull pull, ServerLevel level, Vec3 chest) {
        MagicSkillResolvedStats stats = stats(player);
        SoulWound.hurt(player, pull.body, stats.damage(), MagicContent.REAP_PULL);
        learn(player);
        if (!pull.body.isAlive()) {
            // Its death has ended this.
            return;
        }
        int ticks = stays(player, pull);
        MagicStatusService.apply(pull.body, MagicStatus.SOULLESS, ticks + HOMING + FLIGHT, MagicContent.REAP_PULL.id(), player);
        if (!MagicStatusService.has(pull.body, MagicStatus.SOULLESS)) {
            letGo(pull);
            pull.soul.discard();
            return;
        }
        pull.taken = true;
        if (pull.body instanceof ServerPlayer victim) {
            IMMUNE.put(victim.getUUID(), now(player) + ticks + PLAYER_IMMUNE);
        }
        pull.become(State.OUT);
        level.sendParticles(ParticleTypes.SOUL, chest.x, chest.y, chest.z, 12, 0.2D, 0.3D, 0.2D, 0.05D);
        ApexQuake.shake(level, chest, 0.12D, 14.0D, 6);
    }

    private static int stays(ServerPlayer player, Pull pull) {
        return pull.body instanceof ServerPlayer ? PLAYER_TICKS : stats(player).durationTicks();
    }

    private void hold(ServerPlayer player, Pull pull, ServerLevel level) {
        if (pull.since > stays(player, pull)) {
            letGo(pull);
            pull.become(State.RETURNING);
            return;
        }
        pull.aims.addLast(new float[] {player.getYRot(), player.getXRot()});
        while (pull.aims.size() > HandMath.AIM_TICKS) {
            pull.aims.removeFirst();
        }
        if (!pull.held && pull.since > (int) PullPose.COMES / 2) {
            boolean flicked = HandMath.turn(pull.aims) >= HandMath.FLICK_DEGREES;
            letGo(pull);
            pull.velocity = flicked ? pull.velocity.add(player.getLookAngle().scale(THROW_SPEED)) : Vec3.ZERO;
            pull.become(flicked ? State.THROWN : State.RETURNING);
            if (flicked) {
                sound(level, pull.soul.position(), MagicalSounds.KINESIS_THROW.get(), 0.9F, 1.3F);
            }
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        right = right.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 wanted = SoulMath.held(player.getEyePosition(), look, right, pull.hand == HandPair.RIGHT, pull.distance)
                .subtract(0.0D, pull.soul.getBbHeight() * SoulMath.CHEST, 0.0D);
        double pace = 0.1D + 0.22D * Math.min(1.0D, pull.since / (double) PullPose.COMES);
        pull.velocity = pull.velocity.scale(0.5D).add(wanted.subtract(pull.soul.position()).scale(pace));
        float yaw = (float) Math.toDegrees(Mth.atan2(player.getZ() - pull.soul.getZ(), player.getX() - pull.soul.getX())) - 90.0F;
        pull.soul.setYRot(Mth.approachDegrees(pull.soul.getYRot(), yaw, 12.0F));
        advance(player, pull, level);
    }

    private void fly(ServerPlayer player, Pull pull, ServerLevel level) {
        pull.velocity = pull.velocity.scale(0.96D);
        if (advance(player, pull, level) && pull.since > FLIGHT) {
            pull.become(State.RETURNING);
        }
    }

    /** One tick along its way, and what the cord has to say about it; false when there is no soul any more. */
    private boolean advance(ServerPlayer player, Pull pull, ServerLevel level) {
        Vec3 next = pull.soul.position().add(pull.velocity);
        if (KinesisService.within(level, next)) {
            pull.soul.setPos(next);
        }
        double apart = pull.soul.chest(0.0F).distanceTo(chest(pull.body));
        if (Cord.snaps(apart)) {
            snap(player, pull, level);
            return false;
        }
        double strain = Cord.strain(apart);
        if (strain > 0.0D && pull.age % Cord.BITES == 0) {
            float damage = stats(player).damage() * (float) Cord.pain(apart);
            sound(level, pull.soul.position(), MagicalSounds.REAP_STRAIN.get(), 0.8F, 0.8F + 0.7F * (float) strain);
            SoulWound.hurt(player, pull.body, spared(pull.body, damage), MagicContent.REAP_PULL);
        }
        return !pull.soul.isRemoved();
    }

    private void snap(ServerPlayer player, Pull pull, ServerLevel level) {
        Vec3 from = chest(pull.body);
        Vec3 to = pull.soul.chest(0.0F);
        for (int i = 0; i <= 24; i++) {
            Vec3 at = from.lerp(to, i / 24.0D);
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 1, 0.08D, 0.08D, 0.08D, 0.04D);
        }
        sound(level, from, MagicalSounds.REAP_SNAP.get(), 1.6F, 1.0F);
        ApexQuake.shake(level, from, 0.3D, 24.0D, 10);
        letGo(pull);
        if (InstantKill.kill(player, pull.body, MagicContent.REAP_PULL)) {
            return;
        }
        float damage = SNAP_DAMAGE * stats(player).damage() / MagicContent.REAP_PULL.baseDamage();
        SoulWound.hurt(player, pull.body, spared(pull.body, damage), MagicContent.REAP_PULL);
        if (pull.body.isAlive()) {
            pull.become(State.RETURNING);
        }
    }

    /** A cord is no fight: while players are not to be killed outright it leaves one of them the last of their life. */
    private static float spared(LivingEntity body, float damage) {
        return body instanceof Player && !MagicalConfig.TELEKINESIS_KILL_PLAYERS.get()
                ? SoulMath.sparing(damage, body.getHealth() + body.getAbsorptionAmount()) : damage;
    }

    private static void goHome(Pull pull, ServerLevel level) {
        Vec3 home = pull.body.position();
        Vec3 way = home.subtract(pull.soul.position());
        double step = Math.max(0.35D, way.length() * 0.22D);
        if (way.length() <= step || pull.since > HOMING) {
            Vec3 chest = chest(pull.body);
            sound(level, chest, MagicalSounds.REAP_HOME.get(), 0.9F, 1.0F);
            level.sendParticles(ParticleTypes.SOUL, chest.x, chest.y, chest.z, 8, 0.2D, 0.3D, 0.2D, 0.02D);
            end(pull);
            return;
        }
        pull.soul.setPos(pull.soul.position().add(way.normalize().scale(step)));
        pull.soul.setYRot(Mth.approachDegrees(pull.soul.getYRot(), pull.body.getYRot(), 20.0F));
    }

    private static void letGo(Pull pull) {
        pull.held = false;
        if (pull.letGo < 0) {
            pull.letGo = 0;
        }
    }

    /** The soul is in its body again, or nowhere. */
    private static void end(Pull pull) {
        letGo(pull);
        if (!pull.soul.isRemoved()) {
            pull.soul.discard();
        }
        if (pull.taken) {
            pull.taken = false;
            MagicStatusService.clear(pull.body, MagicStatus.SOULLESS);
        }
    }

    // ---- what is done to a soul ----

    /** Something hit a soul that is out: its body is hit. */
    public static boolean struck(PulledSoulEntity soul, DamageSource source, float amount) {
        LivingEntity body = soul.body();
        if (body == null || source.getEntity() == body || amount <= 0.0F) {
            return false;
        }
        Entity causing = source.getEntity() != null ? source.getEntity() : soul.level().getPlayerByUUID(soul.owner());
        if (causing instanceof ServerPlayer player && KinesisService.spared(player, body)) {
            return false;
        }
        felt(soul);
        if (body.level() instanceof ServerLevel level) {
            body.hurtServer(level, SoulWound.source(level, source.getDirectEntity(), causing), amount);
        }
        return true;
    }

    private void land(ServerPlayer player) {
        MagicSkillResolvedStats stats = stats(player);
        PulledSoulEntity soul = aimed(player, REACH * stats.size());
        LivingEntity body = soul == null ? null : soul.body();
        if (body == null || KinesisService.spared(player, body)) {
            return;
        }
        felt(soul);
        Vec3 chest = soul.chest(0.0F);
        sound(player.serverLevel(), chest, MagicalSounds.KINESIS_IMPACT.get(), 0.9F, 1.35F);
        SoulWound.hurt(player, body, stats.damage(), MagicContent.REAP_PULL);
        learn(player);
    }

    private static void felt(PulledSoulEntity soul) {
        soul.struck();
        Vec3 chest = soul.chest(0.0F);
        if (soul.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, chest.x, chest.y, chest.z, 5, 0.15D, 0.2D, 0.15D, 0.06D);
        }
    }

    // ---- a death ----

    /** A body has died: whose hand its soul was in has it, or who killed it near enough. */
    public static void died(LivingEntity body, DamageSource source) {
        if (WIELDERS.isEmpty() && !(source.getEntity() instanceof ServerPlayer) || !(body.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer taker = null;
        for (Map.Entry<UUID, ReapService> entry : WIELDERS.entrySet()) {
            for (Pull pull : entry.getValue().pulls) {
                if (pull.body == body && !pull.soul.isRemoved()) {
                    taker = level.getServer().getPlayerList().getPlayer(entry.getKey());
                    end(pull);
                }
            }
        }
        if (taker == null && source.getEntity() instanceof ServerPlayer killer && killer.level() == level && killer != body
                && killer.distanceToSqr(body) <= SPARE_WITHIN * SPARE_WITHIN && ReadyHands.reaping(killer) && couldHaveBeenTaken(killer, body)) {
            taker = killer;
        }
        if (taker == null) {
            return;
        }
        Vec3 chest = chest(body);
        level.sendParticles(ParticleTypes.SOUL, chest.x, chest.y, chest.z, 16, 0.25D, 0.4D, 0.25D, 0.06D);
        sound(level, chest, MagicalSounds.REAP_SPARE.get(), 1.0F, 1.0F);
        give(taker);
    }

    /** What has just died had a soul this wielder could have pulled out. */
    private static boolean couldHaveBeenTaken(ServerPlayer killer, LivingEntity body) {
        return SoulRules.isSouled(body) && !KinesisService.spared(killer, body);
    }

    // ---- the spare hands ----

    private void claw(ServerPlayer player) {
        for (Claw claw : List.copyOf(claws)) {
            if (player.tickCount >= claw.lands()) {
                claws.remove(claw);
                if (player.serverLevel().getEntity(claw.target()) instanceof LivingEntity body && body.isAlive() && !KinesisService.spared(player, body)) {
                    Vec3 at = chest(body);
                    player.serverLevel().sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 3, 0.2D, 0.2D, 0.2D, 0.02D);
                    sound(player.serverLevel(), at, MagicalSounds.KINESIS_IMPACT.get(), 0.4F, 1.6F);
                    SoulWound.hurt(player, body, stats(player).damage() * CLAW_SHARE, MagicContent.REAP_PULL);
                }
            }
        }
        long now = now(player);
        int count = spares.count();
        if (count == 0 || now < nextClaw || !ReadyHands.reaping(player)) {
            return;
        }
        LivingEntity prey = prey(player);
        if (prey == null) {
            return;
        }
        nextClaw = now + Math.max(2, CLAW_EVERY / count);
        nextHand = (nextHand + 1) % count;
        claws.add(new Claw(prey.getUUID(), player.tickCount + CLAW_LANDS));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SpareClawPayload(player.getId(), nextHand, prey.getId()));
    }

    /** What the wielder has just struck, else what hunts them. */
    private static LivingEntity prey(ServerPlayer player) {
        LivingEntity struck = player.getLastHurtMob();
        if (struck != null && player.tickCount - player.getLastHurtMobTimestamp() < CLAW_AT && near(player, struck)) {
            return struck;
        }
        return Bodies.of(player.serverLevel(), Mob.class, player.getBoundingBox().inflate(CLAWS_WITHIN), mob -> mob.getTarget() == player && near(player, mob))
                .stream().min(Comparator.comparingDouble(mob -> mob.distanceToSqr(player))).orElse(null);
    }

    private static boolean near(ServerPlayer player, LivingEntity body) {
        return body.isAlive() && body.level() == player.level() && body.distanceToSqr(player) <= CLAWS_WITHIN * CLAWS_WITHIN
                && !KinesisService.spared(player, body) && player.hasLineOfSight(body);
    }

    // ---- the bill ----

    static Vec3 chest(Entity body) {
        return body.position().add(0.0D, body.getBbHeight() * SoulMath.CHEST, 0.0D);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void learn(ServerPlayer player) {
        if (now(player) >= nextXp) {
            nextXp = now(player) + XP_EVERY;
            ClassXpService.onSpellCast(player);
        }
    }

    static MagicSkillResolvedStats stats(ServerPlayer player) {
        return MagicContent.REAP_PULL.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.REAP_PULL.id()));
    }

    private static boolean pay(ServerPlayer player, int mana) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        if (!MagicSinService.spendManaForSkill(player, state, mana)) {
            player.displayClientMessage(Component.translatable("message.magical.not_enough_mana"), true);
            return false;
        }
        state.sync(player);
        return true;
    }

    private static void refund(ServerPlayer player, int mana) {
        if (mana > 0) {
            PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
            state.setMana(state.mana() + mana);
            state.sync(player);
        }
    }
}

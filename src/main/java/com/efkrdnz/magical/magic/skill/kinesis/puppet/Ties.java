package com.efkrdnz.magical.magic.skill.kinesis.puppet;

import com.efkrdnz.magical.entity.puppet.BoulderEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.puppet.Puppetry;
import com.efkrdnz.magical.magic.kinesis.puppet.Strand;
import com.efkrdnz.magical.magic.kinesis.puppet.StrandEnd;
import com.efkrdnz.magical.magic.kinesis.puppet.Wire;
import com.efkrdnz.magical.magic.skill.kinesis.FinishService;
import com.efkrdnz.magical.network.TiesPayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.BitSet;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Strings a puppeteer leaves tied when the hand lets go: what was held hung from the ceiling over it (or from a hand
 * in the air), a sentry that fights from where it hangs, a boulder that drops on what walks under it, and knots - what
 * was held tied to a block, or to another body, which then drag each other about with a wire between them. None of it
 * is saved.
 */
public final class Ties {
    /** How far under what it hangs from a hung body is drawn up to. */
    private static final double DROP = 2.0D;
    private static final double HOISTS = 0.5D;
    private static final double HOLDS = 0.5D;
    private static final int TELL_EVERY = 10;
    private static final int MOST_TOLD = 24;
    /** On a mob whose mind a sentry took. */
    private static final String TOOK = "magical:sentry";
    /** Its gravity was taken, and what it was before: given back after a load if the tie did not live to. */
    private static final String HUNG = "magical:hung";

    private static final Map<UUID, Ties> WIELDERS = new HashMap<>();

    private static final class Tie {
        final int id;
        final TiesPayload.Kind kind;
        final Entity a;
        /** What it hangs from, or a knot to a block. */
        final Vec3 anchor;
        /** A knot to a body. */
        final Entity b;
        final boolean inAir;
        final int life;
        double length;
        int age;
        long nextBlow;
        boolean wasNoGravity;
        Vec3 wireA;
        Vec3 wireB;
        final Map<LivingEntity, Vec3> were = new HashMap<>();
        final Map<LivingEntity, Integer> again = new HashMap<>();

        Tie(int id, TiesPayload.Kind kind, Entity a, Vec3 anchor, Entity b, boolean inAir, int life, double length) {
            this.id = id;
            this.kind = kind;
            this.a = a;
            this.anchor = anchor;
            this.b = b;
            this.inAir = inAir;
            this.life = life;
            this.length = length;
        }

        TiesPayload.Row row() {
            StrandEnd from = b != null ? StrandEnd.in(a, a.getBoundingBox().getCenter())
                    : kind == TiesPayload.Kind.KNOT ? StrandEnd.block(anchor) : StrandEnd.air(anchor);
            StrandEnd to = b != null ? StrandEnd.in(b, b.getBoundingBox().getCenter())
                    : kind == TiesPayload.Kind.KNOT ? StrandEnd.in(a, a.getBoundingBox().getCenter()) : StrandEnd.in(a, top(a));
            return new TiesPayload.Row(id, kind, from, to, (float) length, inAir);
        }
    }

    private final List<Tie> ties = new ArrayList<>();
    private ServerPlayer wielder;
    private int nextId;
    private int age;
    private boolean isTold = true;

    private Ties() {}

    private static Ties of(ServerPlayer player) {
        Ties ties = WIELDERS.computeIfAbsent(player.getUUID(), id -> new Ties());
        ties.wielder = player;
        return ties;
    }

    // ---- what others ask ----

    /** Whether this hangs as a sentry of theirs: on their side. */
    static boolean isSentryOf(ServerPlayer wielder, Entity body) {
        Ties ties = WIELDERS.get(wielder.getUUID());
        return ties != null && ties.ties.stream().anyMatch(tie -> tie.kind == TiesPayload.Kind.SENTRY && tie.a == body);
    }

    /** Whether something is tied up by anybody. */
    public static boolean isTied(Entity entity) {
        return WIELDERS.values().stream().anyMatch(ties -> ties.ties.stream().anyMatch(tie -> tie.a == entity || tie.b == entity));
    }

    /** What of theirs there is, for the tests and the debug command. */
    public static String describe(ServerPlayer player) {
        Ties ties = WIELDERS.get(player.getUUID());
        return ties == null ? "[]" : ties.ties.stream()
                .map(tie -> tie.kind + " " + tie.a.getName().getString() + (tie.b == null ? "" : " to " + tie.b.getName().getString())).toList().toString();
    }

    // ---- tied ----

    /** The ceiling over this, or a hand in the air when there is none; and whether it is the hand. */
    private static Vec3 ceiling(ServerLevel level, Entity thing, boolean[] inAir) {
        Vec3 from = top(thing);
        Vec3 to = from.add(0.0D, Puppetry.HANG_REACH, 0.0D);
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, thing));
        inAir[0] = hit.getType() == HitResult.Type.MISS;
        return inAir[0] ? from.add(0.0D, Puppetry.AIR_HAND, 0.0D) : hit.getLocation();
    }

    private static Vec3 top(Entity thing) {
        return new Vec3(thing.getX(), thing.getBoundingBox().maxY, thing.getZ());
    }

    /** Hung up, each of them; a sentry when it is to fight for them. How many were. */
    public static int hang(ServerPlayer player, List<? extends Entity> things, boolean isSentry) {
        Ties ties = of(player);
        int hung = 0;
        for (Entity thing : things) {
            if (!(thing instanceof LivingEntity body) || !body.isAlive() || isTied(body) || PuppetWork.isWorked(body) || FinishService.has(body)) {
                continue;
            }
            boolean sentry = isSentry && !(body instanceof Player);
            if (sentry && ties.count(TiesPayload.Kind.SENTRY) >= Puppetry.SENTRIES) {
                ties.ties.stream().filter(tie -> tie.kind == TiesPayload.Kind.SENTRY).findFirst().ifPresent(ties::end);
            }
            boolean[] inAir = new boolean[1];
            Vec3 anchor = ceiling(player.serverLevel(), body, inAir);
            int life = sentry ? Puppetry.SENTRY_TICKS : Math.min(hangStats(player), Puppetry.hangs(body instanceof Player));
            Tie tie = new Tie(ties.nextId++, sentry ? TiesPayload.Kind.SENTRY : TiesPayload.Kind.HANG, body, anchor, null, inAir[0], life,
                    anchor.distanceTo(top(body)));
            tie.wasNoGravity = body.isNoGravity();
            if (!(body instanceof Player)) {
                body.getPersistentData().putBoolean(HUNG, tie.wasNoGravity);
            }
            if (sentry && body instanceof Mob mob && !mob.isNoAi()) {
                mob.setNoAi(true);
                mob.getPersistentData().putBoolean(TOOK, true);
            }
            ties.ties.add(tie);
            hung++;
            StringService.soundAt(player.serverLevel(), anchor, MagicalSounds.PUPPET_HOOK.get(), 1.0F, 0.8F);
        }
        ties.isTold &= hung == 0;
        return hung;
    }

    /** Ground let go of in one lump, hung on a string from where it was. */
    public static boolean hangBoulder(ServerPlayer player, Vec3 at, List<BlockState> states, BitSet kept) {
        BoulderEntity boulder = BoulderEntity.make(player, at, states, kept);
        if (boulder == null) {
            return false;
        }
        Ties ties = of(player);
        boolean[] inAir = new boolean[1];
        Vec3 anchor = ceiling(player.serverLevel(), boulder, inAir);
        ties.ties.add(new Tie(ties.nextId++, TiesPayload.Kind.BOULDER, boulder, anchor, null, inAir[0], Puppetry.BOULDER_WAITS, anchor.distanceTo(top(boulder))));
        ties.isTold = false;
        StringService.soundAt(player.serverLevel(), anchor, MagicalSounds.PUPPET_HOOK.get(), 1.0F, 0.7F);
        return true;
    }

    /**
     * What is held, tied to what is looked at: a body, or a block. With nothing looked at, two held are tied to each
     * other. How many knots were tied.
     */
    public static int knot(ServerPlayer player, List<? extends Entity> things, Entity lookedAt, Vec3 block) {
        Ties ties = of(player);
        int life = Math.max(1, knotStats(player));
        int tied = 0;
        if (lookedAt == null && block == null) {
            if (things.size() >= 2) {
                tied += ties.knot(things.get(0), things.get(1), null, life) ? 1 : 0;
            }
        } else {
            for (Entity thing : things) {
                if (thing != lookedAt) {
                    tied += ties.knot(thing, lookedAt, lookedAt == null ? block : null, life) ? 1 : 0;
                }
            }
        }
        while (ties.count(TiesPayload.Kind.KNOT) > Puppetry.KNOTS) {
            ties.ties.stream().filter(tie -> tie.kind == TiesPayload.Kind.KNOT).findFirst().ifPresent(ties::end);
        }
        if (tied > 0) {
            ties.isTold = false;
            StringService.soundAt(player.serverLevel(), player.getEyePosition(), MagicalSounds.PUPPET_HOOK.get(), 1.0F, 1.3F);
        }
        return tied;
    }

    private boolean knot(Entity a, Entity b, Vec3 block, int life) {
        if (!a.isAlive() || b != null && !b.isAlive() || a == wielder || b == wielder || PuppetWork.isWorked(a) || b != null && PuppetWork.isWorked(b)) {
            return false;
        }
        boolean onPlayer = a instanceof Player || b instanceof Player;
        int lasts = Math.min(life, Puppetry.knotted(onPlayer));
        Vec3 to = b != null ? b.getBoundingBox().getCenter() : block;
        double length = Strand.length(a.getBoundingBox().getCenter().distanceTo(to));
        ties.add(new Tie(nextId++, TiesPayload.Kind.KNOT, a, block, b, false, lasts, length));
        return true;
    }

    private static int hangStats(ServerPlayer player) {
        int ticks = MagicContent.PUPPET_HANG.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.PUPPET_HANG.id())).durationTicks();
        return ticks > 0 ? ticks : Puppetry.HANG_TICKS;
    }

    private static int knotStats(ServerPlayer player) {
        int ticks = MagicContent.PUPPET_KNOT.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.PUPPET_KNOT.id())).durationTicks();
        return ticks > 0 ? ticks : Puppetry.KNOT_TICKS;
    }

    private int count(TiesPayload.Kind kind) {
        return (int) ties.stream().filter(tie -> tie.kind == kind).count();
    }

    // ---- let go ----

    public static void letGo(UUID wielder) {
        Ties ties = WIELDERS.remove(wielder);
        if (ties != null) {
            List.copyOf(ties.ties).forEach(ties::end);
            ties.tell();
        }
    }

    public static void clear() {
        for (Ties ties : WIELDERS.values()) {
            List.copyOf(ties.ties).forEach(ties::end);
        }
        WIELDERS.clear();
    }

    private void end(Tie tie) {
        if (!ties.remove(tie)) {
            return;
        }
        isTold = false;
        if (tie.kind == TiesPayload.Kind.BOULDER) {
            if (tie.a instanceof BoulderEntity boulder && boulder.isAlive()) {
                boulder.setHung(false);
            }
            return;
        }
        if (tie.kind == TiesPayload.Kind.HANG || tie.kind == TiesPayload.Kind.SENTRY) {
            tie.a.setNoGravity(tie.wasNoGravity);
            tie.a.getPersistentData().remove(HUNG);
        }
        if (tie.kind == TiesPayload.Kind.SENTRY && tie.a instanceof Mob mob && mob.getPersistentData().getBoolean(TOOK)) {
            mob.getPersistentData().remove(TOOK);
            mob.setNoAi(false);
        }
    }

    /** Joined the world: a sentry saved while it hung is its own again. */
    public static void joined(LivingEntity body) {
        if (body.getPersistentData().contains(HUNG) && !isTied(body)) {
            body.setNoGravity(body.getPersistentData().getBoolean(HUNG));
            body.getPersistentData().remove(HUNG);
        }
        if (body instanceof Mob mob && mob.getPersistentData().getBoolean(TOOK) && !isTied(body)) {
            mob.getPersistentData().remove(TOOK);
            mob.setNoAi(false);
        }
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Ties> entry : List.copyOf(WIELDERS.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                letGo(entry.getKey());
            } else {
                entry.getValue().wielder = player;
                entry.getValue().tick();
            }
        }
    }

    private void tick() {
        age++;
        for (Tie tie : List.copyOf(ties)) {
            tie.age++;
            if (!tie.a.isAlive() || tie.a.level() != wielder.level() || tie.b != null && (!tie.b.isAlive() || tie.b.level() != wielder.level())
                    || tie.age > tie.life || FinishService.has(tie.a) || !KinesisService.within(wielder.serverLevel(), tie.a.position())) {
                end(tie);
                continue;
            }
            switch (tie.kind) {
                case HANG -> hung(tie);
                case SENTRY -> {
                    hung(tie);
                    sentry(tie);
                }
                case BOULDER -> boulder(tie);
                case KNOT -> knotted(tie);
            }
        }
        if (!isTold || age % TELL_EVERY == 0 && !ties.isEmpty()) {
            tell();
        }
        if (ties.isEmpty()) {
            WIELDERS.remove(wielder.getUUID(), this);
        }
    }

    private void tell() {
        isTold = true;
        if (wielder != null && !wielder.hasDisconnected()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(wielder, new TiesPayload(wielder.getId(), ties.stream().limit(MOST_TOLD).map(Tie::row).toList()));
        }
    }

    /** Drawn up under what it hangs from, and kept there turning. */
    private void hung(Tie tie) {
        Entity body = tie.a;
        tie.length = Math.max(DROP, tie.length - HOISTS);
        Vec3 spot = tie.anchor.subtract(0.0D, tie.length + body.getBbHeight(), 0.0D);
        if (body instanceof ServerPlayer player) {
            KinesisService.tether(player, spot);
            KinesisService.keepAloft(player);
            return;
        }
        body.setNoGravity(true);
        if (body instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        Vec3 pull = spot.subtract(body.position()).scale(HOLDS);
        body.setDeltaMovement(pull);
        if (body instanceof Mob mob && mob.isNoAi()) {
            body.move(MoverType.SELF, pull);
        }
        body.hurtMarked = true;
        body.fallDistance = 0.0F;
        body.setYRot(body.getYRot() + Puppetry.TURNS);
        if (body instanceof LivingEntity living) {
            living.setYBodyRot(body.getYRot());
            living.setYHeadRot(body.getYRot());
        }
        KinesisService.keepAloft(body);
    }

    /** It fights whatever comes near where it hangs, swung toward it on its string. */
    private void sentry(Tie tie) {
        if (!(tie.a instanceof LivingEntity body)) {
            return;
        }
        LivingEntity target = PuppetFight.target(wielder, body, body.position(), Puppetry.SENTRY_REACH);
        if (target == null) {
            return;
        }
        Vec3 to = target.position().subtract(body.position());
        double reach = (body.getBbWidth() + target.getBbWidth()) * 0.5D + 1.2D;
        if (!PuppetFight.isRanged(body) && to.horizontalDistance() > reach) {
            // As far toward it as its string swings.
            Vec3 swing = new Vec3(to.x, 0.0D, to.z).normalize().scale(Math.min(to.horizontalDistance() - reach * 0.5D, 0.6D));
            body.move(MoverType.SELF, swing);
        }
        long now = wielder.serverLevel().getGameTime();
        if (now >= tie.nextBlow && (PuppetFight.isRanged(body) || body.distanceTo(target) <= reach + 0.5D)) {
            tie.nextBlow = now + Puppetry.BLOWS_EVERY;
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            body.setYRot(yaw);
            body.setYBodyRot(yaw);
            body.setYHeadRot(yaw);
            PuppetFight.strike(wielder, body, target);
        }
    }

    /** It waits for something to walk under it. */
    private void boulder(Tie tie) {
        if (!(tie.a instanceof BoulderEntity boulder)) {
            return;
        }
        tie.length = Math.max(DROP, tie.length - HOISTS);
        Vec3 spot = tie.anchor.subtract(0.0D, tie.length + boulder.getBbHeight(), 0.0D);
        boulder.setPos(spot);
        boulder.setDeltaMovement(Vec3.ZERO);
        double reach = Puppetry.UNDER + boulder.radius();
        AABB under = new AABB(spot.x - reach, spot.y - Puppetry.HANG_REACH, spot.z - reach, spot.x + reach, spot.y, spot.z + reach);
        boolean isUnder = !KinesisService.enemies(wielder, under, body -> body.isAlive() && !FinishService.has(body) && !isSentryOf(wielder, body)).isEmpty();
        if (isUnder || tie.age >= tie.life) {
            StringService.soundAt(wielder.serverLevel(), tie.anchor, MagicalSounds.PUPPET_SNAP.get(), 1.0F, 0.7F);
            end(tie);
        }
    }

    /** Kept within its length of where it is tied, or the two dragging each other; and between two, a wire. */
    private void knotted(Tie tie) {
        Entity a = tie.a;
        if (tie.b == null) {
            keep(a, tie.anchor, tie.length);
            return;
        }
        Entity b = tie.b;
        Vec3 ca = a.getBoundingBox().getCenter();
        Vec3 cb = b.getBoundingBox().getCenter();
        double ha = a instanceof LivingEntity living ? living.getMaxHealth() : 1.0D;
        double hb = b instanceof LivingEntity living ? living.getMaxHealth() : 1.0D;
        Vec3 dragA = Puppetry.drag(ca, cb, tie.length, ha, hb);
        Vec3 dragB = Puppetry.drag(cb, ca, tie.length, hb, ha);
        if (dragA.lengthSqr() > 0.0D) {
            pull(a, dragA);
        }
        if (dragB.lengthSqr() > 0.0D) {
            pull(b, dragB);
        }
        wire(tie, ca, cb);
    }

    private static void keep(Entity body, Vec3 anchor, double length) {
        Vec3 off = body.getBoundingBox().getCenter().subtract(anchor);
        Vec3 motion = body instanceof ServerPlayer player ? player.getKnownMovement() : body.getDeltaMovement();
        Vec3 kept = Strand.kept(motion, off, length, Strand.DRAWS);
        if (kept != motion) {
            KinesisService.impel(body, kept);
            KinesisService.keepAloft(body);
        }
    }

    private static void pull(Entity body, Vec3 by) {
        if (body instanceof Mob mob && mob.isNoAi()) {
            body.move(MoverType.SELF, by);
            return;
        }
        Vec3 motion = body instanceof ServerPlayer player ? player.getKnownMovement() : body.getDeltaMovement();
        KinesisService.impel(body, motion.add(by));
    }

    /** What crosses the string between two knotted bodies fast is cut, as by any wire. */
    private void wire(Tie tie, Vec3 a1, Vec3 b1) {
        Vec3 a0 = tie.wireA == null ? a1 : tie.wireA;
        Vec3 b0 = tie.wireB == null ? b1 : tie.wireB;
        tie.wireA = a1;
        tie.wireB = b1;
        tie.again.values().removeIf(until -> until <= age);
        Map<LivingEntity, Vec3> now = new HashMap<>();
        AABB round = new AABB(a0, b0).minmax(new AABB(a1, b1)).inflate(1.0D);
        for (LivingEntity body : KinesisService.enemies(wielder, round, body -> body != tie.a && body != tie.b && !FinishService.has(body))) {
            now.put(body, body.position());
            Vec3 was = tie.were.get(body);
            if (was == null || tie.again.containsKey(body)) {
                continue;
            }
            Wire.Crossing crossing = Wire.cross(a0, b0, a1, b1, body.getBoundingBox(), body.position().subtract(was));
            if (crossing != null) {
                tie.again.put(body, age + Wire.AGAIN);
                float amount = (float) (StringService.stats(wielder).damage() * Wire.damage(crossing.speed()) / Wire.LEAST);
                FinishService.severing(wielder, body, crossing, () -> {
                    body.invulnerableTime = 0;
                    MagicDamageService.hurt(body, wielder.damageSources().indirectMagic(wielder, wielder), amount, MagicContent.PUPPET_KNOT.id());
                });
                StringService.soundAt(wielder.serverLevel(), crossing.point(), MagicalSounds.PUPPET_WIRE.get(), 1.0F, 1.0F);
            }
        }
        tie.were.clear();
        tie.were.putAll(now);
    }
}

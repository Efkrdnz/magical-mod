package com.efkrdnz.magical.magic.skill.kinesis.rend;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.rend.AirCrackEntity;
import com.efkrdnz.magical.entity.rend.AirShatterEntity;
import com.efkrdnz.magical.magic.ClassXpService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.kinesis.Brawl;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.Strike;
import com.efkrdnz.magical.magic.kinesis.rend.Cracks;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisModes;
import com.efkrdnz.magical.network.HandStrikePayload;
import com.efkrdnz.magical.network.RendFistPayload;
import com.efkrdnz.magical.registry.MagicalParticles;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The punches of the Rend stance and the cracks they leave ({@link Cracks}). A punch that meets one of
 * the wielder's own cracks strikes it instead: it spreads, then shatters ({@link AirShatterEntity}).
 * Cracks are one place: a fist into one comes out of every other. They outlive the hands being put away
 * and end with the wielder, the rung or the Authority.
 */
public final class CrackService {
    private static final int RUNG = HandBond.RUNG;
    /** On top of the punch. */
    private static final int SHATTER_MANA = 30;
    private static final float SHATTER_DAMAGE = 30.0F;
    private static final int SHATTER_EVERY = 60;
    private static final int XP_EVERY = 20;
    /** A crack is never closer to the eye than this, nor closer to a wall than that. */
    private static final double NEAREST = 1.2D;
    private static final double OFF_WALL = 0.6D;
    /** With nothing in its way a fist breaks the air this far out, where its wielder sees it break. */
    public static final double AIR = 5.5D;
    private static final double LINK_SEEKS = 4.0D;
    private static final double LINK_REACH = 3.2D;
    /** The chop: a slash of the air ahead, and the ground and bodies before it ruptured. */
    private static final int CHOP_MANA = 24;
    private static final float CHOP_DAMAGE = 18.0F;
    public static final int CHOP_EVERY = 40;
    /** How far ahead the slash stands, how wide and how thin it is, and how long it is held open. */
    public static final double CHOP_AHEAD = 2.4D;
    public static final float CHOP_WIDTH = 6.0F;
    public static final float CHOP_THIN = 0.22F;
    public static final int CHOP_HOLD = 14;
    /** The rupture's reach against a shatter's, as a factor of its size. */
    private static final float CHOP_SIZE = 0.5F;

    private static final Map<UUID, CrackService> WIELDERS = new HashMap<>();

    /** A punch on its way, or on its way home. */
    private static final class Punch {
        final int hand;
        final int price;
        final int total;
        int age;
        boolean landed;

        Punch(int hand, int price, int total) {
            this.hand = hand;
            this.price = price;
            this.total = total;
        }
    }

    private final List<Punch> punches = new ArrayList<>();

    /** A chop on its way, then the slash it left held open. */
    private static final class Chop {
        final int hand;
        int age;
        com.efkrdnz.magical.entity.rend.TearEntity slash;

        Chop(int hand) {
            this.hand = hand;
        }
    }

    private final List<Chop> chops = new ArrayList<>();
    private long nextChop;
    private Cracks cracks = Cracks.NONE;
    private long nextShatter;
    private long nextXp;

    private CrackService() {}

    public static void register() {
        for (MagicSkillDefinition skill : List.of(MagicContent.REND_CRACK, MagicContent.REND_TEAR, MagicContent.REND_SHUT)) {
            new TelekinesisModes.ModeModule(skill, (ctx, player, rung) -> TelekinesisModes.says(player, "message.magical.kinesis.rend")).register();
        }
    }

    // ---- what others ask ----

    /** The hands that are punching. */
    public static int hands(ServerPlayer player) {
        CrackService fists = WIELDERS.get(player.getUUID());
        int mask = TearService.hands(player);
        if (fists != null) {
            for (Punch punch : fists.punches) {
                mask |= punch.hand;
            }
            for (Chop chop : fists.chops) {
                if (chop.age < Strike.SWEEP.total()) {
                    mask |= chop.hand;
                }
            }
        }
        return mask;
    }

    public static Cracks cracks(ServerPlayer player) {
        CrackService fists = WIELDERS.get(player.getUUID());
        return fists == null ? Cracks.NONE : fists.cracks;
    }

    /** What the blow that shatters costs on top of a punch. */
    public static int shatterMana(MagicSkillResolvedStats stats) {
        return Math.round(SHATTER_MANA * stats.costScale());
    }

    /** Where something that crossed this crack comes out; null for nowhere. */
    public static Cracks.Crack beyond(UUID wielder, AirCrackEntity crack) {
        CrackService fists = WIELDERS.get(wielder);
        return fists == null ? null : fists.cracks.after(crack.getId());
    }

    public static boolean owns(UUID wielder, AirCrackEntity crack) {
        CrackService fists = WIELDERS.get(wielder);
        return fists != null && fists.cracks.get(crack.getId()) != null;
    }

    public static void forget(UUID id) {
        CrackService fists = WIELDERS.remove(id);
        if (fists != null) {
            fists.endAll();
        }
        TearService.forget(id);
    }

    public static void clear() {
        List.copyOf(WIELDERS.keySet()).forEach(CrackService::forget);
        TearService.clear();
        PocketExits.clear();
    }

    private static CrackService of(ServerPlayer player) {
        return WIELDERS.computeIfAbsent(player.getUUID(), id -> new CrackService());
    }

    // ---- the press ----

    /** A punch that leaves a crack in the air: Rend in its Crack mode, where both buttons are two punches. */
    public static void press(ServerPlayer player, int side) {
        press(player, side, false);
    }

    /**
     * With {@code tears}, the second button before the first punch has landed is both hands at a gate, and
     * that punch is given back (the debug command's way to a gate without the mode).
     */
    public static void press(ServerPlayer player, int side, boolean tears) {
        if ((ReadyHands.free(player) & side) == 0) {
            return;
        }
        CrackService fists = of(player);
        Punch begun = tears ? fists.coming(HandPair.BOTH & ~side) : null;
        if (begun != null) {
            fists.punches.remove(begun);
            refund(player, begun.price);
            show(player, Strike.NONE, HandPair.BOTH, 0);
            TearService.begin(player);
            return;
        }
        MagicSkillResolvedStats stats = stats(player);
        if (!pay(player, stats.manaCost())) {
            return;
        }
        int ticks = Math.max(Strike.PUNCH.lands() + 3, stats.cooldownTicks());
        fists.punches.add(new Punch(side, stats.manaCost(), ticks));
        show(player, Strike.PUNCH, side, ticks);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), MagicalSounds.KINESIS_THROW.get(), SoundSource.PLAYERS, 0.45F, 0.9F);
    }

    /**
     * The middle button in Crack mode: a hand slashes the air ahead open along the look, and the ground
     * and bodies before the slash are ruptured by a lesser shatter ({@link AirShatterEntity}).
     */
    public static void chop(ServerPlayer player) {
        int free = ReadyHands.free(player);
        int side = (free & HandPair.RIGHT) != 0 ? HandPair.RIGHT : free & HandPair.LEFT;
        if (side == 0) {
            return;
        }
        CrackService fists = of(player);
        long now = player.serverLevel().getGameTime();
        if (now < fists.nextChop) {
            player.displayClientMessage(Component.translatable("message.magical.skill_cooling"), true);
            return;
        }
        MagicSkillResolvedStats stats = stats(player);
        if (!pay(player, chopMana(stats))) {
            return;
        }
        fists.nextChop = now + CHOP_EVERY;
        fists.chops.add(new Chop(side));
        show(player, Strike.SWEEP, side, Strike.SWEEP.total());
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), MagicalSounds.KINESIS_THROW.get(), SoundSource.PLAYERS, 0.7F, 0.6F);
    }

    /** What a chop costs. */
    public static int chopMana(MagicSkillResolvedStats stats) {
        return Math.round(CHOP_MANA * stats.costScale());
    }

    private void tickChops(ServerPlayer player) {
        for (Chop chop : List.copyOf(chops)) {
            chop.age++;
            if (chop.age == Strike.SWEEP.lands()) {
                slash(player, chop);
            }
            if (chop.slash != null && chop.age <= Strike.SWEEP.lands() + CHOP_HOLD && !chop.slash.isRemoved()) {
                chop.slash.keep();
            }
            if (chop.age > Strike.SWEEP.lands() + CHOP_HOLD) {
                chops.remove(chop);
            }
        }
    }

    private void slash(ServerPlayer player, Chop chop) {
        ServerLevel level = player.serverLevel();
        MagicSkillResolvedStats stats = stats(player);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double open = clear(level, player, eye, look, CHOP_AHEAD + OFF_WALL);
        Vec3 at = eye.add(look.scale(Math.max(NEAREST, Math.min(CHOP_AHEAD, open - OFF_WALL)))).add(0.0D, -0.2D, 0.0D);
        float wide = CHOP_WIDTH * (float) Math.sqrt(Math.max(0.25F, stats.size()));
        chop.slash = com.efkrdnz.magical.entity.rend.TearEntity.mouth(player, level, at, look, wide, CHOP_THIN);
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_TEAR.get(), SoundSource.PLAYERS, 1.6F, 1.3F);
        level.sendParticles(MagicalParticles.glass(), at.x, at.y, at.z, 24, wide * 0.3D, 0.05D, wide * 0.3D, 0.15D);
        float base = MagicContent.REND_CRACK.baseDamage();
        AirShatterEntity.loose(player, at, look, stats.size() * CHOP_SIZE, stats.speed(), CHOP_DAMAGE * stats.damage() / base, 0.6F);
        learn(player);
    }

    private Punch coming(int side) {
        for (Punch punch : punches) {
            if (punch.hand == side && !punch.landed) {
                return punch;
            }
        }
        return null;
    }

    private static void show(ServerPlayer player, Strike strike, int hands, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new HandStrikePayload(player.getId(), hands, strike.ordinal(), RUNG, stats(player).size(), ticks));
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        for (Map.Entry<UUID, CrackService> entry : List.copyOf(WIELDERS.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || KinesisService.authority(player.getData(MagicalAttachments.MAGIC_STATE)) != HandBond.SPACE) {
                forget(entry.getKey());
                continue;
            }
            CrackService fists = entry.getValue();
            fists.tick(player);
            fists.cracks = fists.cracks.keep(crack -> standing(server, crack, now));
        }
        TearService.tick(server);
    }

    private void tick(ServerPlayer player) {
        tickChops(player);
        for (Punch punch : List.copyOf(punches)) {
            if (!player.isAlive()) {
                punches.clear();
                return;
            }
            if (++punch.age >= Strike.PUNCH.lands() && !punch.landed) {
                punch.landed = true;
                land(player, punch.hand);
            }
            if (punch.age >= punch.total) {
                punches.remove(punch);
            }
        }
    }

    private static boolean standing(MinecraftServer server, Cracks.Crack crack, long now) {
        AirCrackEntity entity = entity(server, crack);
        if (entity == null) {
            return false;
        }
        if (now >= crack.until()) {
            entity.discard();
            return false;
        }
        return true;
    }

    private static AirCrackEntity entity(MinecraftServer server, Cracks.Crack crack) {
        for (ServerLevel level : server.getAllLevels()) {
            // An entity's id is its own on every level, so the names of levels need not be compared.
            if (level.getEntity(crack.id()) instanceof AirCrackEntity entity) {
                return entity.isAlive() ? entity : null;
            }
        }
        return null;
    }

    private void endAll() {
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            cracks.standing().forEach(crack -> end(server, crack));
        }
        cracks = Cracks.NONE;
        punches.clear();
        chops.clear();
    }

    private static void end(MinecraftServer server, Cracks.Crack crack) {
        AirCrackEntity entity = entity(server, crack);
        if (entity != null) {
            entity.discard();
        }
    }

    // ---- the blow ----

    private void land(ServerPlayer player, int hand) {
        ServerLevel level = player.serverLevel();
        MagicSkillResolvedStats stats = stats(player);
        double width = Brawl.width(RUNG, stats.size());
        double reach = Brawl.reach(RUNG, stats.size());
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double open = clear(level, player, eye, look, reach);
        Cracks.Crack met = cracks.met(dimension(level), eye, look, Math.min(reach, open + OFF_WALL), width);
        double limit = met == null ? reach : met.at().subtract(eye).dot(look) + width;
        List<LivingEntity> bodies = KinesisService.enemies(player, player.getBoundingBox().inflate(reach + 2.0D),
                body -> Brawl.straight(body.getBoundingBox(), eye, look, limit, width) && player.hasLineOfSight(body));
        Set<UUID> struck = new HashSet<>();
        bodies.forEach(body -> wound(player, body, stats, stats.damage(), look, struck));
        if (met != null) {
            strike(player, met, look, hand, stats, struck);
        } else {
            double body = bodies.stream().mapToDouble(hit -> hit.getBoundingBox().getCenter().subtract(eye).dot(look)).min().orElse(AIR);
            leave(player, eye, look, Math.min(Math.min(reach - Brawl.hand(RUNG, stats.size()) * 0.5D, open - OFF_WALL), body), stats);
        }
        if (!struck.isEmpty()) {
            learn(player);
        }
    }

    private static double clear(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 look, double reach) {
        BlockHitResult wall = level.clip(new ClipContext(eye, eye.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return wall.getType() == HitResult.Type.MISS ? reach : wall.getLocation().distanceTo(eye);
    }

    private void leave(ServerPlayer player, Vec3 eye, Vec3 look, double along, MagicSkillResolvedStats stats) {
        Vec3 at = eye.add(look.scale(Math.max(NEAREST, along)));
        // A fist against a wall has no air left to break.
        if (clear(player.serverLevel(), player, eye, look, NEAREST + OFF_WALL) < NEAREST + OFF_WALL * 0.5D) {
            return;
        }
        leaveAt(player, at, look, stats);
    }

    /** A crack of this wielder's, there; the oldest goes where there are too many. */
    public static AirCrackEntity leaveAt(ServerPlayer player, Vec3 at, Vec3 normal) {
        return of(player).leaveAt(player, at, normal, stats(player));
    }

    private AirCrackEntity leaveAt(ServerPlayer player, Vec3 at, Vec3 normal, MagicSkillResolvedStats stats) {
        ServerLevel level = player.serverLevel();
        long until = level.getGameTime() + stats.durationTicks();
        AirCrackEntity entity = AirCrackEntity.stand(player, at, normal, until, stats.size());
        if (entity == null) {
            return null;
        }
        Cracks before = cracks;
        cracks = cracks.leave(new Cracks.Crack(entity.getId(), dimension(level), at, normal, 1, until));
        before.standing().stream().filter(crack -> cracks.get(crack.id()) == null).forEach(crack -> end(player.server, crack));
        broken(level, at, normal, 1);
        return entity;
    }

    private void strike(ServerPlayer player, Cracks.Crack crack, Vec3 look, int hand, MagicSkillResolvedStats stats, Set<UUID> struck) {
        cracks.linked(crack.id()).forEach(other -> reachOut(player, other, hand, stats, struck));
        AirCrackEntity entity = entity(player.server, crack);
        if (entity == null) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (!crack.isBrittle()) {
            long until = now + stats.durationTicks();
            cracks = cracks.strike(crack.id(), until);
            entity.spread(crack.stage() + 1, until);
            broken(player.serverLevel(), crack.at(), crack.normal(), crack.stage() + 1);
        } else if (now >= nextShatter && pay(player, shatterMana(stats))) {
            nextShatter = now + SHATTER_EVERY;
            shatter(player, crack, look, stats);
        } else {
            entity.jolt();
        }
    }

    /** The crack is spent, and what was behind it comes out along the punch. */
    public static AirShatterEntity shatter(ServerPlayer player, Cracks.Crack crack, Vec3 way) {
        return of(player).shatter(player, crack, way, stats(player));
    }

    private AirShatterEntity shatter(ServerPlayer player, Cracks.Crack crack, Vec3 way, MagicSkillResolvedStats stats) {
        cracks = cracks.without(crack.id());
        end(player.server, crack);
        float base = MagicContent.REND_CRACK.baseDamage();
        return AirShatterEntity.loose(player, crack.at(), way, stats, SHATTER_DAMAGE * stats.damage() / base);
    }

    /** The same fist, out of another crack. */
    private void reachOut(ServerPlayer player, Cracks.Crack from, int hand, MagicSkillResolvedStats stats, Set<UUID> struck) {
        double width = Brawl.width(RUNG, stats.size());
        Vec3 at = from.at();
        LivingEntity target = KinesisService.enemies(player, new AABB(at, at).inflate(LINK_SEEKS + 2.0D),
                        body -> body.getBoundingBox().distanceToSqr(at) <= LINK_SEEKS * LINK_SEEKS && sees(player, at, body))
                .stream().min(Comparator.comparingDouble(body -> body.getBoundingBox().distanceToSqr(at))).orElse(null);
        Vec3 to = target == null ? from.normal() : target.getBoundingBox().getCenter().subtract(at);
        Vec3 way = to.lengthSqr() < 1.0E-4D ? from.normal() : to.normalize();
        double reach = LINK_REACH + width;
        for (LivingEntity body : KinesisService.enemies(player, new AABB(at, at).inflate(reach + 2.0D),
                body -> Brawl.straight(body.getBoundingBox(), at, way, reach, width) && sees(player, at, body))) {
            wound(player, body, stats, stats.damage() * Cracks.LINKED_SHARE, way, struck);
        }
        AirCrackEntity entity = entity(player.server, from);
        if (entity != null) {
            entity.jolt();
            PacketDistributor.sendToPlayersTrackingEntity(entity, new RendFistPayload(at, way, hand, (float) Brawl.hand(RUNG, stats.size()) * 0.7F));
            player.serverLevel().playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_THROW.get(), SoundSource.PLAYERS, 0.5F, 1.1F);
        }
    }

    private static boolean sees(ServerPlayer player, Vec3 from, LivingEntity body) {
        return player.level().clip(new ClipContext(from, body.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }

    /** One punch wounds a body once, however many fists of it arrive. */
    private static void wound(ServerPlayer player, LivingEntity body, MagicSkillResolvedStats stats, float damage, Vec3 way, Set<UUID> struck) {
        if (!struck.add(body.getUUID())) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 at = body.getBoundingBox().getCenter();
        body.invulnerableTime = 0;
        SkillTargets.hurt(level, player, body, damage, MagicContent.REND_CRACK, false);
        if (body.isAlive() && !UnwakingCapabilities.controlled(body)) {
            KinesisService.impel(body, new Vec3(way.x, 0.0D, way.z).scale(0.9D + stats.knockback() * 4.0D).add(0.0D, 0.16D, 0.0D));
        }
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 16, 0.25D, 0.25D, 0.25D, 0.3D);
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_IMPACT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** The air gives. */
    private static void broken(ServerLevel level, Vec3 at, Vec3 normal, int stage) {
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.REND_CRACK.get(), SoundSource.PLAYERS, 1.2F + 0.4F * stage, 1.15F - 0.2F * stage);
        level.sendParticles(MagicalParticles.glass(), at.x, at.y, at.z, 6 + 6 * stage, 0.2D, 0.2D, 0.2D, 0.12D);
        ApexQuake.shake(level, at, 0.1D + 0.09D * stage, 20.0D + 6.0D * stage, 6 + 2 * stage);
    }

    private void learn(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        if (now >= nextXp) {
            nextXp = now + XP_EVERY;
            ClassXpService.onSpellCast(player);
        }
    }

    // ---- the bill ----

    static MagicSkillResolvedStats stats(ServerPlayer player) {
        return stats(player, MagicContent.REND_CRACK);
    }

    static MagicSkillResolvedStats stats(ServerPlayer player, MagicSkillDefinition skill) {
        return skill.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(skill.id()));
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

    private static void refund(ServerPlayer player, int mana) {
        PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
        state.setMana(state.mana() + mana);
        state.sync(player);
    }

    static String dimension(ServerLevel level) {
        return level.dimension().location().toString();
    }
}

package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.magic.Apex;
import com.efkrdnz.magical.magic.ClassXpService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSinService;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.kinesis.Brawl;
import com.efkrdnz.magical.magic.kinesis.HandCombo;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.SlamPoint;
import com.efkrdnz.magical.magic.kinesis.Strike;
import com.efkrdnz.magical.magic.kinesis.finish.Grip;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.network.HandStrikePayload;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Brawl stance: a button is a blow by the hand on its side, read as a combo ({@link HandCombo}).
 * Both at once, before the first has landed, is a slam, or a plunge for a wielder who is falling. A
 * blow is ordinary magic damage, billed when it begins, and breaks no block.
 */
public final class BrawlService {
    private static final double LUNGE_SPEED = 1.25D;
    private static final double SHOCK_EYE = 0.9D;
    /** A bed bills half a fall; less of one than this is some other fall. */
    private static final double SOFT_LANDING = 0.45D;
    private static final double PLUNGE_SPEED = 1.6D;
    /** One lesson a second, however many blows land in it. */
    private static final int XP_EVERY = 20;

    private static final Map<UUID, BrawlService> FIGHTS = new HashMap<>();

    /** A blow on its way, or on its way home. */
    private static final class Blow {
        final Strike strike;
        final int hands;
        final int total;
        final Level level;
        int age;
        boolean landed;
        double fallen;

        Blow(Strike strike, int hands, int total, Level level) {
            this.strike = strike;
            this.hands = hands;
            this.total = total;
            this.level = level;
        }
    }

    private final List<Blow> blows = new ArrayList<>();
    private HandCombo combo = HandCombo.NOTHING;
    private long nextLunge;
    private UUID lifted;
    private long liftedUntil;
    private long nextXp;

    private BrawlService() {}

    // ---- what others ask ----

    /** The hands that are striking. */
    static int hands(ServerPlayer player) {
        BrawlService fight = FIGHTS.get(player.getUUID());
        int mask = 0;
        if (fight != null) {
            for (Blow blow : fight.blows) {
                mask |= blow.hands;
            }
        }
        return mask;
    }

    /** This body is in the air, for one grab to take. */
    public static void lift(ServerPlayer player, LivingEntity body) {
        BrawlService fight = FIGHTS.computeIfAbsent(player.getUUID(), id -> new BrawlService());
        fight.lifted = body.getUUID();
        fight.liftedUntil = ReadyHands.now(player) + Brawl.LIFTED_TICKS;
    }

    /** The body an uppercut has in the air, for one grab to take; null for none. */
    static LivingEntity takeLifted(ServerPlayer player) {
        BrawlService fight = FIGHTS.get(player.getUUID());
        if (fight == null || fight.lifted == null) {
            return null;
        }
        UUID id = fight.lifted;
        fight.lifted = null;
        return ReadyHands.now(player) <= fight.liftedUntil && player.serverLevel().getEntity(id) instanceof LivingEntity body
                && body.isAlive() ? body : null;
    }

    /**
     * Whether this button is the hands': nothing in the main hand, and for the right one nothing in the
     * off hand it could use instead. A totem is not used by hand.
     */
    public static boolean emptyFor(Player player, boolean right) {
        ItemStack off = player.getOffhandItem();
        return player.getMainHandItem().isEmpty() && (!right || off.isEmpty() || off.has(DataComponents.DEATH_PROTECTION));
    }

    /** These hands have something else to do: their blow is over where it is. */
    static void interrupt(ServerPlayer player, int hands) {
        BrawlService fight = FIGHTS.get(player.getUUID());
        if (fight != null) {
            fight.blows.removeIf(blow -> (blow.hands & hands) != 0);
            fight.combo = HandCombo.NOTHING;
        }
    }

    static void forget(UUID id) {
        FIGHTS.remove(id);
    }

    static void clear() {
        FIGHTS.clear();
    }

    // ---- the press ----

    public static void press(ServerPlayer player, int side) {
        if ((ReadyHands.free(player) & side) == 0) {
            return;
        }
        BrawlService fight = FIGHTS.computeIfAbsent(player.getUUID(), id -> new BrawlService());
        Blow begun = fight.coming(HandPair.BOTH & ~side);
        if (begun != null) {
            fight.together(player, begun);
            return;
        }
        long now = ReadyHands.now(player);
        boolean lunging = player.isSprinting() && now >= fight.nextLunge;
        HandCombo.Read read = fight.combo.press(side, now, lunging);
        if (!pay(player, Brawl.mana(stats(player).manaCost(), read.strike()))) {
            return;
        }
        fight.combo = read.next();
        fight.begin(player, read.strike(), side);
        if (read.strike() == Strike.LUNGE) {
            fight.nextLunge = now + Brawl.LUNGE_EVERY;
            Vec3 look = player.getLookAngle();
            Vec3 ahead = new Vec3(look.x, 0.0D, look.z);
            if (ahead.lengthSqr() > 1.0E-4D && !player.isPassenger()) {
                KinesisService.impel(player, ahead.normalize().scale(LUNGE_SPEED).add(0.0D, 0.12D, 0.0D));
            }
        }
    }

    /** A blow of that one hand which has not landed yet. */
    private Blow coming(int side) {
        for (Blow blow : blows) {
            if (blow.hands == side && !blow.landed) {
                return blow;
            }
        }
        return null;
    }

    /** The second button before the first has landed: one blow of both hands instead. */
    private void together(ServerPlayer player, Blow begun) {
        Strike strike = falling(player) ? Strike.PLUNGE : Strike.SLAM;
        int price = stats(player).manaCost();
        if (!pay(player, Math.max(0, Brawl.mana(price, strike) - Brawl.mana(price, begun.strike)))) {
            return;
        }
        blows.remove(begun);
        combo = HandCombo.NOTHING;
        begin(player, strike, HandPair.BOTH);
        if (strike == Strike.PLUNGE) {
            KinesisService.impel(player, new Vec3(0.0D, -PLUNGE_SPEED, 0.0D));
        }
    }

    private static boolean falling(ServerPlayer player) {
        return !player.onGround() && player.fallDistance > Brawl.PLUNGE_FROM && !player.isInWater()
                && !player.getAbilities().flying && !player.isFallFlying() && !player.isPassenger();
    }

    private void begin(ServerPlayer player, Strike strike, int hands) {
        int ticks = strike.total(share(player));
        blows.add(new Blow(strike, hands, ticks, player.level()));
        show(player, strike, hands, ticks);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), MagicalSounds.KINESIS_THROW.get(), SoundSource.PLAYERS,
                0.45F, 1.7F - 0.15F * KinesisService.rung(player) - (strike.both() ? 0.3F : 0.0F));
    }

    private static void show(ServerPlayer player, Strike strike, int hands, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HandStrikePayload(player.getId(), hands, strike.ordinal(),
                Math.max(0, KinesisService.rung(player)), stats(player).size(), ticks));
    }

    // ---- the tick ----

    /** Once a tick for a wielder whose hands are out; a blow begun is seen through whatever the stance has become. */
    static void tick(ServerPlayer player) {
        BrawlService fight = FIGHTS.get(player.getUUID());
        if (fight == null) {
            return;
        }
        for (Blow blow : List.copyOf(fight.blows)) {
            if (!player.isAlive()) {
                return;
            }
            blow.age++;
            if (blow.strike == Strike.PLUNGE) {
                fight.plunge(player, blow);
            } else if (!blow.landed && blow.age >= blow.strike.lands()) {
                blow.landed = true;
                fight.land(player, blow.strike, blow.hands, 0.0D);
            }
            if (blow.age >= blow.total) {
                fight.blows.remove(blow);
            }
        }
    }

    private void plunge(ServerPlayer player, Blow blow) {
        // A fall that was broken on the way - a ladder, a web, a pearl, another world - is not this one any more.
        boolean isBroken = player.fallDistance < blow.fallen || player.level() != blow.level;
        blow.fallen = Math.max(blow.fallen, player.fallDistance);
        if (!isBroken && player.onGround()) {
            crash(player, blow, blow.fallen);
        } else if (isBroken || player.isInWater() || player.isInLava() || player.onClimbable() || player.getAbilities().flying
                || player.isFallFlying() || player.isPassenger()) {
            blows.remove(blow);
            show(player, Strike.NONE, blow.hands, 0);
        }
    }

    /** A fall has ended: true when the hands took it, and it costs nothing. */
    public static boolean fell(ServerPlayer player, double distance) {
        BrawlService fight = FIGHTS.get(player.getUUID());
        if (fight == null) {
            return false;
        }
        for (Blow blow : fight.blows) {
            if (blow.strike == Strike.PLUNGE && blow.level == player.level() && distance >= blow.fallen * SOFT_LANDING) {
                fight.crash(player, blow, distance);
                return true;
            }
        }
        return false;
    }

    private void crash(ServerPlayer player, Blow blow, double fallen) {
        blows.remove(blow);
        int ticks = Strike.CRASH.total(share(player));
        Blow landed = new Blow(Strike.CRASH, blow.hands, ticks, player.level());
        landed.landed = true;
        blows.add(landed);
        show(player, Strike.CRASH, blow.hands, ticks);
        land(player, Strike.CRASH, blow.hands, fallen);
        player.fallDistance = 0.0F;
    }

    // ---- the blow ----

    private void land(ServerPlayer player, Strike strike, int hands, double fallen) {
        int rung = Math.max(0, KinesisService.rung(player));
        MagicSkillResolvedStats stats = stats(player);
        double reach = Brawl.reach(rung, stats.size());
        double width = Brawl.width(rung, stats.size());
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        float damage = Brawl.damage(stats.damage(), rung, strike);
        double knock = (0.35D + stats.knockback()) * KinesisLadder.force(rung);
        switch (strike) {
            case PUNCH, LUNGE -> struck(player, strike, enemies(player, reach, body -> Brawl.straight(body.getBoundingBox(), eye, look, reach, width)
                    && player.hasLineOfSight(body)), hands, damage, body -> flat(look).scale(knock).add(0.0D, 0.12D, 0.0D));
            case UPPERCUT -> {
                List<LivingEntity> hit = enemies(player, reach, body -> Brawl.straight(body.getBoundingBox(), eye, look, reach, width)
                        && player.hasLineOfSight(body));
                struck(player, strike, hit, hands, damage, body -> new Vec3(look.x * 0.12D, 0.72D + 0.06D * rung, look.z * 0.12D));
                hit.stream().filter(body -> body.isAlive() && !FinishService.has(body)).min(Comparator.comparingDouble(player::distanceToSqr)).ifPresent(body -> lift(player, body));
            }
            case SWEEP -> struck(player, strike, enemies(player, reach, body -> Brawl.swept(body.getBoundingBox(), eye, look, reach, width)
                    && player.hasLineOfSight(body)), hands, damage, body -> flat(body.position().subtract(player.position())).scale(knock * 2.6D).add(0.0D, 0.25D, 0.0D));
            case SLAM -> shock(player, SlamPoint.of(player.level(), player, eye, look, reach), strike, rung, damage, knock);
            case CRASH -> shock(player, player.position(), strike, rung, (float) (damage * Brawl.crash(fallen)), knock * Math.sqrt(Brawl.crash(fallen)));
            case NONE, PLUNGE -> { }
        }
    }

    /** The level part of a way, of length one, or nothing. */
    public static Vec3 flat(Vec3 way) {
        Vec3 level = new Vec3(way.x, 0.0D, way.z);
        return level.lengthSqr() < 1.0E-4D ? Vec3.ZERO : level.normalize();
    }

    private static List<LivingEntity> enemies(ServerPlayer player, double reach, Predicate<LivingEntity> met) {
        return enemies(player, player.getBoundingBox().inflate(reach + 2.0D), met);
    }

    private static List<LivingEntity> enemies(ServerPlayer player, AABB box, Predicate<LivingEntity> met) {
        return KinesisService.enemies(player, box, met);
    }

    @FunctionalInterface
    private interface Shove {
        Vec3 of(LivingEntity body);
    }

    private void learn(ServerPlayer player) {
        long now = ReadyHands.now(player);
        if (now >= nextXp) {
            nextXp = now + XP_EVERY;
            ClassXpService.onSpellCast(player);
        }
    }

    private void struck(ServerPlayer player, Strike strike, List<LivingEntity> bodies, int hands, float damage, Shove shove) {
        ServerLevel level = player.serverLevel();
        int rung = Math.max(0, KinesisService.rung(player));
        Grip rage = rage(player, strike, hands);
        for (LivingEntity body : bodies) {
            Vec3 at = body.getBoundingBox().getCenter();
            wound(player, body, false, hands, damage, shove.of(body), rage);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8 + rung * 3, 0.2D, 0.2D, 0.2D, 0.3D);
            level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 4 + rung, 0.15D, 0.15D, 0.15D, 0.05D);
        }
        if (!bodies.isEmpty()) {
            Vec3 at = bodies.get(0).getBoundingBox().getCenter();
            level.playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_IMPACT.get(), SoundSource.PLAYERS, 0.7F + 0.12F * rung, 1.5F - 0.15F * rung);
            learn(player);
            MayhemService.struck(player, strike, bodies.size());
        }
    }

    /**
     * Which blow of Mayhem this is, or null outside it: a punch a fist, a lunge four fingers, a sweep the edge of the hand,
     * an uppercut two palms on what it has thrown up (one fist, if the other hand is not free), a slam two fists.
     */
    private static Grip rage(ServerPlayer player, Strike strike, int hands) {
        if (!MayhemService.raging(player)) {
            return null;
        }
        return switch (strike) {
            case PUNCH -> Grip.FIST;
            case LUNGE -> Grip.SPEAR;
            case SWEEP -> Grip.CHOP;
            case UPPERCUT -> (ReadyHands.wellBut(player, hands) & HandPair.BOTH & ~hands) != 0 ? Grip.CLAP : Grip.FIST;
            case SLAM -> Grip.CRUSH;
            case CRASH -> Grip.FLAT;
            case NONE, PLUNGE -> null;
        };
    }

    private static void wound(ServerPlayer player, LivingEntity body, boolean isFlat, int hands, float damage, Vec3 shove, Grip rage) {
        body.invulnerableTime = 0;
        if (rage != null && MayhemService.mayKill(player, body)) {
            slay(player, body, rage, hands, damage);
            return;
        }
        FinishService.dealing(player, body, isFlat ? FinishService.Way.FLAT : FinishService.Way.HANDS, hands,
                () -> SkillTargets.hurt(player.serverLevel(), player, body, damage, MagicContent.TELEKINESIS_BRAWL, false));
        if (body.isAlive() && !FinishService.has(body) && !UnwakingCapabilities.controlled(body)) {
            KinesisService.impel(body, shove);
        } else if (!body.isAlive() || FinishService.has(body)) {
            MayhemService.killed(player);
        }
    }

    /** A blow of Mayhem that may kill, kills: whatever was between it and the death - a barrier, armour, a ward - is not. */
    private static void slay(ServerPlayer player, LivingEntity body, Grip rage, int hands, float damage) {
        ServerLevel level = player.serverLevel();
        float lethal = Math.max(damage, (body.getMaxHealth() + body.getAbsorptionAmount()) * 4.0F + 100.0F);
        Runnable deal = () -> {
            SkillTargets.hurt(level, player, body, lethal, MagicContent.BRAWL_MAYHEM, false);
            // A player who lives through it lived through it: a totem is not taken from anybody.
            if (body.isAlive() && !FinishService.has(body) && !(body instanceof Player)) {
                DamageSource source = level.damageSources().indirectMagic(player, player);
                ResourceLocation previous = Apex.beginAttribution(MagicContent.BRAWL_MAYHEM.id());
                try {
                    body.setLastHurtByPlayer(player);
                    body.setLastHurtByMob(player);
                    body.setHealth(0.0F);
                    body.die(source);
                } finally {
                    Apex.endAttribution(previous);
                }
            }
        };
        if (rage == Grip.FLAT) {
            FinishService.dealing(player, body, FinishService.Way.FLAT, HandPair.BOTH, deal);
        } else {
            FinishService.raging(player, body, rage, MayhemService.handsFor(hands, rage), deal);
        }
        if (!body.isAlive() || FinishService.has(body)) {
            MayhemService.killed(player);
        }
    }

    private void shock(ServerPlayer player, Vec3 at, Strike strike, int rung, float damage, double knock) {
        ServerLevel level = player.serverLevel();
        double radius = Brawl.shock(rung, stats(player).size(), strike);
        List<LivingEntity> hit = enemies(player, new AABB(at, at).inflate(radius, radius * 0.6D + 1.0D, radius),
                body -> flatDistance(body, at) <= radius && open(player, at, body));
        for (LivingEntity body : hit) {
            double left = Brawl.falloff(flatDistance(body, at), radius);
            wound(player, body, true, HandPair.BOTH, (float) (damage * left), flat(body.position().subtract(at)).scale(knock).add(0.0D, 0.35D + 0.25D * left, 0.0D),
                    rage(player, strike, HandPair.BOTH));
        }
        if (!hit.isEmpty()) {
            learn(player);
            MayhemService.struck(player, strike, hit.size());
        }
        breaks(level, at, radius, rung, strike);
    }

    /** What a shock on the ground looks and sounds like. */
    public static void breaks(ServerLevel level, Vec3 at, double radius, int rung, Strike strike) {
        KinesisService.ripple(level, at, radius * 0.45D);
        KinesisService.ripple(level, at, radius);
        BlockState ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.2D, at.z));
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.1D, at.z, 24 + rung * 24,
                    radius * 0.35D, 0.1D, radius * 0.35D, 0.2D);
        }
        if (rung >= 2 || strike == Strike.CRASH) {
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.4D, at.z, 1 + rung, radius * 0.25D, 0.1D, radius * 0.25D, 0.0D);
        }
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_IMPACT.get(), SoundSource.PLAYERS, 1.1F + 0.2F * rung, 0.9F - 0.08F * rung);
        ApexQuake.shake(level, at, 0.06D + 0.05D * rung, radius * 3.0D, 8);
    }

    /** A shock does not go through a wall or a floor: it has to see the body from over its mark. */
    public static boolean open(ServerPlayer player, Vec3 at, LivingEntity body) {
        Vec3 from = at.add(0.0D, SHOCK_EYE, 0.0D);
        return sees(player, from, body.getBoundingBox().getCenter()) || sees(player, from, body.getEyePosition());
    }

    private static boolean sees(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType()
                == HitResult.Type.MISS;
    }

    public static double flatDistance(LivingEntity body, Vec3 at) {
        return Math.max(0.0D, Math.hypot(body.getX() - at.x, body.getZ() - at.z) - body.getBbWidth() * 0.5D);
    }

    // ---- the price ----

    private static MagicSkillResolvedStats stats(ServerPlayer player) {
        return MagicContent.TELEKINESIS_BRAWL.resolve(player.getData(MagicalAttachments.MAGIC_STATE).tuningFor(MagicContent.TELEKINESIS_BRAWL.id()));
    }

    /** What the tuning of Brawl makes of its clock. */
    private static double share(ServerPlayer player) {
        return stats(player).cooldownTicks() / (double) Math.max(1, MagicContent.TELEKINESIS_BRAWL.baseCooldownTicks()) * MayhemService.tempo(player);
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
}

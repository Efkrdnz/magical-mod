package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.mind.ManifestGuard;
import com.efkrdnz.magical.magic.service.ConjuredTerrainService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.sword.SwordService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The server half of the Esper line: what the caster's rung reaches, what the caster is looking at,
 * and the jobs that move a thing over several ticks (a hand that holds, a body thrown, a mass let
 * go). The numbers live in the pure {@link KinesisLadder}.
 *
 * <p>Moving a player is done the way knockback is: a delta written with {@code hurtMarked}, which
 * vanilla sends as a motion packet. Each job rewrites it every tick it steers, so a player is pulled
 * to the same place a mob is.</p>
 */
public final class KinesisService {
    /** {@code HeldEntityService} tag for a body a kinesis job has hold of. */
    public static final String HOLD_TAG = "telekinesis";

    private static final List<Job> JOBS = new ArrayList<>();

    private KinesisService() {}

    // ---- the rung ----

    /** The caster's Telekinesis rung, 0..4, or -1 if it owns none. */
    public static int rung(PlayerMagicState state) {
        ResourceLocation owned = state.ownedKinesisRung(KinesisLadder.TELEKINESIS.name());
        return owned == null ? -1 : KinesisLadder.rungOf(owned.getPath());
    }

    public static int rung(ServerPlayer player) {
        return rung(player.getData(MagicalAttachments.MAGIC_STATE));
    }

    /** The Authority that changes this wielder's hands; null for none, and below the rung that can touch it. */
    public static HandBond authority(PlayerMagicState state) {
        return rung(state) < HandBond.RUNG ? null : HandBond.of(state.authorityId());
    }

    /** Everything of this wielder's that the hands answer to; both sides ask. */
    public static HandBonds bonds(PlayerMagicState state) {
        return new HandBonds(rung(state), HandBond.of(state.authorityId()), SwordService.holds(state) ? SwordService.rung(state) : -1);
    }

    /** Who a blow of the hands in here may hurt. */
    public static List<LivingEntity> enemies(ServerPlayer player, AABB box, Predicate<LivingEntity> met) {
        return Bodies.of(player.serverLevel(), LivingEntity.class, box, body -> body != player && SkillTargets.isHostile(player, body)
                && !spared(player, body) && met.test(body));
    }

    // ---- what the caster is looking at ----

    /** The first block along the gaze within {@code range}, or a MISS at the end of the ray. */
    public static BlockHitResult blockRay(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        return player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    /** The movable thing the gaze rests on, stopping at the first block in the way; null if none. */
    public static Entity entityAt(ServerPlayer player, double range) {
        return entityAt(player, range, entity -> true);
    }

    /** The same, looking past whatever {@code wanted} turns down - what a hand already holds hangs on the gaze. */
    public static Entity entityAt(ServerPlayer player, double range, java.util.function.Predicate<Entity> wanted) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockHitResult block = blockRay(player, range);
        double reach = block.getType() == HitResult.Type.MISS ? range : eye.distanceTo(block.getLocation());
        Vec3 end = eye.add(look.scale(reach));
        AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, box,
                entity -> movable(player, entity) && wanted.test(entity), 0.6F);
        return hit == null ? null : hit.getEntity();
    }

    /**
     * Something a mind can move: a body, a dropped item, an orb, a projectile, a falling block, a
     * cart, a boat or lit TNT - never the caster, a spectator, or the caster's own mount.
     */
    public static boolean movable(Entity caster, Entity entity) {
        if (entity == caster || !entity.isAlive() || entity.isSpectator() || caster.getVehicle() == entity
                || !com.efkrdnz.magical.magic.service.Bodies.isBody(entity)
                || com.efkrdnz.magical.magic.skill.kinesis.FinishService.has(entity)) {
            return false;
        }
        return entity instanceof LivingEntity || entity instanceof ItemEntity || entity instanceof ExperienceOrb
                || entity instanceof Projectile || entity instanceof FallingBlockEntity
                || entity instanceof AbstractMinecart || entity instanceof Boat || entity instanceof PrimedTnt
                || entity instanceof com.efkrdnz.magical.entity.puppet.BoulderEntity;
    }

    /** The Unwaking and anything else that refuses control says no (and says why) before a mode bills. */
    public static boolean refuses(ServerPlayer player, Entity target) {
        return target instanceof LivingEntity && UnwakingCapabilities.refuseControl(player, target);
    }

    /** True for a body a mode that hurts must leave alone: the caster's pets, mounts and allies. */
    public static boolean spared(ServerPlayer player, Entity target) {
        return SkillTargets.isOwnedBy(player, target) || SkillTargets.isAlly(player, target);
    }

    // ---- moving things ----

    /** Set a thing's motion outright and make sure every client (its own included) hears of it. */
    public static void impel(Entity entity, Vec3 velocity) {
        entity.setDeltaMovement(velocity);
        entity.hurtMarked = true;
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        if (entity instanceof Projectile projectile) {
            projectile.hasImpulse = true;
        }
    }

    /**
     * Where a thing may be taken: never out of the chunks that tick, where vanilla moves a body
     * through walls and the hold on it would never be let go.
     */
    public static boolean within(ServerLevel level, Vec3 at) {
        return level.isPositionEntityTicking(BlockPos.containing(at));
    }

    /**
     * Keeps a player about a place. Their own client says where they are, so they are pulled by
     * velocity every tick and never set down somewhere by the server.
     */
    public static void tether(ServerPlayer player, Vec3 at) {
        Vec3 pull = at.subtract(player.position()).scale(0.35D);
        impel(player, pull.length() > 1.2D ? pull.normalize().scale(1.2D) : pull);
        player.fallDistance = 0.0F;
        keepAloft(player);
    }

    /** The faint vanilla motes that say a mind has hold of something. */
    public static void motes(ServerLevel level, Entity entity, int count) {
        AABB box = entity.getBoundingBox();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, box.getCenter().x, box.getCenter().y, box.getCenter().z,
                count, box.getXsize() * 0.4D, box.getYsize() * 0.4D, box.getZsize() * 0.4D, 0.02D);
    }

    /** A soft ring where a shove leaves from or a slam lands. */
    public static void ripple(ServerLevel level, Vec3 at, double radius) {
        int points = Math.max(8, (int) (radius * 8.0D));
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0D * i / points;
            level.sendParticles(ParticleTypes.POOF, at.x + Math.cos(angle) * radius, at.y + 0.1D,
                    at.z + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.01D);
        }
    }

    // ---- blocks ----

    /**
     * Whether this caster may take this block: not air or liquid, nothing with a block entity (a
     * chest's contents do not ride a falling block), not harder than the rung can tear, and not
     * refused by a protection mod through the ordinary break event.
     */
    public static boolean mayTake(ServerPlayer player, BlockPos pos, int rung) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.hasBlockEntity()) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0.0F || hardness > KinesisLadder.maxHardness(rung)) {
            return false;
        }
        if (!level.mayInteract(player, pos) || !player.mayBuild()) {
            return false;
        }
        // A conjured or manifested block is lent: its ledger gives the cell back, so carrying it off would copy it.
        if (ConjuredTerrainService.isHeld(level, pos) || ManifestGuard.isHeld(level, pos)) {
            return false;
        }
        return !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled();
    }

    /**
     * Take one block out of the world as a falling block that hangs where it was, below the apex: asked
     * for through the break event, moved and never copied. Null when it will not come.
     */
    public static FallingBlockEntity takeLoose(ServerPlayer player, BlockPos pos, int rung) {
        ServerLevel level = player.serverLevel();
        if (!level.getBlockState(pos).getFluidState().isEmpty() || !mayTake(player, pos, rung)) {
            return null;
        }
        FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, level.getBlockState(pos));
        falling.setNoGravity(true);
        falling.setDeltaMovement(Vec3.ZERO);
        return falling;
    }

    /**
     * A block the mind can lift at this rung, by the block alone: not air, liquid or waterlogged,
     * nothing with a block entity, and not too hard. Permission is the terrain session's to ask.
     */
    public static boolean liftable(ServerLevel level, BlockPos pos, int rung) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.hasBlockEntity()
                || !state.getFluidState().isEmpty()) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0.0F && hardness <= KinesisLadder.maxHardness(rung);
    }

    /**
     * Take one block up through a terrain session, the way every Tier 4 and Tier 5 edit must go:
     * LASTING moves it (the falling block lands as the block), BORROWED borrows it (the ledger gives
     * the hole back, and the falling block vanishes where it lands so nothing is doubled), COSMETIC
     * never gets here. Null when the session refuses (a protection mod, the cap) or the block will
     * not come.
     */
    public static FallingBlockEntity liftOut(com.efkrdnz.magical.magic.apex.ApexTerrain terrain, ServerLevel level, BlockPos pos, int rung) {
        if (!liftable(level, pos, rung)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        if (!terrain.carve(pos)) {
            return null;
        }
        FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, state);
        falling.setNoGravity(true);
        falling.setDeltaMovement(Vec3.ZERO);
        if (terrain.mode() != com.efkrdnz.magical.magic.apex.ApexTerrainMode.LASTING) {
            falling.disableDrop();
        }
        return falling;
    }

    /** A held falling block: never times out, never drifts, and is told where to be. */
    public static void pin(FallingBlockEntity falling, Vec3 at) {
        falling.time = 1;
        falling.setPos(at.x, at.y, at.z);
        falling.setDeltaMovement(Vec3.ZERO);
        // A falling block tells its clients where it is once a second unless something moved it.
        falling.hasImpulse = true;
    }

    /** Let a pinned block fly: gravity back on, and this motion. */
    public static void loose(FallingBlockEntity falling, Vec3 velocity) {
        falling.setNoGravity(false);
        falling.time = 1;
        impel(falling, velocity);
    }

    /**
     * A player held off the ground by a kinesis job is not flying: vanilla counts the ticks they
     * float and kicks them at eighty, so every tick that holds one zeroes the count, as the apex
     * wells do ({@code ApexGravity}).
     */
    public static void keepAloft(Entity entity) {
        if (entity instanceof ServerPlayer player && player.connection != null) {
            ((com.efkrdnz.magical.mixin.ServerGamePacketListenerImplAccessor) player.connection).magical$setAboveGroundTickCount(0);
        }
    }

    // ---- something left in the air: Ascension's choice ----

    /** Something a gesture left in the air that a later one brings down. */
    public interface SecondPress {
        /** Let go: a Clench drops it, a Clap ({@code together}) drives it into the middle. */
        void press(boolean together);

        boolean live();
    }

    private static final java.util.Map<UUID, java.util.Map<ResourceLocation, SecondPress>> SECOND_PRESSES = new java.util.HashMap<>();

    public static void awaitSecondPress(ServerPlayer caster, ResourceLocation modeId, SecondPress press) {
        SECOND_PRESSES.computeIfAbsent(caster.getUUID(), ignored -> new java.util.HashMap<>()).put(modeId, press);
    }

    /** True when something was waiting and has been let go. */
    public static boolean secondPress(ServerPlayer caster, ResourceLocation modeId, boolean together) {
        java.util.Map<ResourceLocation, SecondPress> mine = SECOND_PRESSES.get(caster.getUUID());
        SecondPress press = mine == null ? null : mine.remove(modeId);
        if (press == null || !press.live()) {
            return false;
        }
        press.press(together);
        return true;
    }

    // ---- Bulwark: stones that take the blows ----

    private static final java.util.Map<UUID, java.util.function.BooleanSupplier> GUARDS = new java.util.HashMap<>();

    /** A guard round a wielder: the supplier spends one stone and says whether there was one. */
    public static void guard(ServerPlayer wielder, java.util.function.BooleanSupplier spendStone) {
        GUARDS.put(wielder.getUUID(), spendStone);
    }

    public static void unguard(ServerPlayer wielder) {
        GUARDS.remove(wielder.getUUID());
    }

    /** Called from the incoming-damage event: true when a stone took this blow instead. */
    public static boolean absorbBlow(ServerPlayer wielder) {
        java.util.function.BooleanSupplier guard = GUARDS.get(wielder.getUUID());
        return guard != null && guard.getAsBoolean();
    }

    // ---- jobs: a thing moved over several ticks ----

    private static final int CLEAR_ROUNDS = 8;

    /** One thing being moved. {@link #tick} returns true when it is finished and may be dropped. */
    public interface Job {
        ServerLevel level();

        boolean tick();

        /** Called once when the job ends for any reason, so a hold is never left behind. */
        default void end() {}
    }

    public static void start(Job job) {
        JOBS.add(job);
    }

    /** Server tick, per level: advance every job living in it. */
    public static void tick(ServerLevel level) {
        if (JOBS.isEmpty()) {
            return;
        }
        // A job may start another (a hand that lets go into a throw), so walk a copy.
        for (Job job : List.copyOf(JOBS)) {
            if (job.level() != level) {
                continue;
            }
            boolean done;
            try {
                done = job.tick();
            } catch (RuntimeException exception) {
                com.efkrdnz.magical.MagicalMod.LOGGER.error("A kinesis job threw and was dropped", exception);
                done = true;
            }
            if (done) {
                JOBS.remove(job);
                end(job);
            }
        }
    }

    /** Ends a job; one that cannot even end is logged, and never takes the server tick with it. */
    private static void end(Job job) {
        try {
            job.end();
        } catch (RuntimeException exception) {
            com.efkrdnz.magical.MagicalMod.LOGGER.error("A kinesis job could not end cleanly", exception);
        }
    }

    /** A wielder who is gone has nothing left in the air to answer for, and nothing guarding them. */
    public static void forget(UUID wielder) {
        SECOND_PRESSES.remove(wielder);
        GUARDS.remove(wielder);
    }

    /** Every live job, for tests. */
    public static int liveJobs() {
        return JOBS.size();
    }

    /** End every job (server stop), releasing whatever they held. */
    public static void clear() {
        SECOND_PRESSES.clear();
        GUARDS.clear();
        // An ending job may start another (a held mass lets go into a Hurled, which has a terrain
        // session of its own to close), so end what the endings started too.
        for (int round = 0; round < CLEAR_ROUNDS && !JOBS.isEmpty(); round++) {
            List<Job> all = List.copyOf(JOBS);
            JOBS.clear();
            all.forEach(KinesisService::end);
        }
        JOBS.clear();
    }
}

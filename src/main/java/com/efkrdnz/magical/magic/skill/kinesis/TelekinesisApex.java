package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.entity.apex.AscensionEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.apex.ApexAim;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.cast.CastContext;
import com.efkrdnz.magical.magic.cast.CastResult;
import com.efkrdnz.magical.magic.cast.MobCastProfile;
import com.efkrdnz.magical.magic.cast.SkillCastHandler;
import com.efkrdnz.magical.magic.kinesis.HandMath;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.HeldEntityService;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.SkillModule;
import com.efkrdnz.magical.magic.visual.VisualProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Telekinesis at the apex: Stillness (World Lifter, Tier 4), Ascension (Unmoved Mover, Tier 5), the
 * Bulwark extra, and the ground an Uproot takes ({@link HandMass} holds it).
 *
 * <p>Every block these move goes through an {@link ApexTerrain} session opened in the caster's
 * terrain mode, as every Tier 4 and 5 edit must: LASTING moves the ground for good, BORROWED lends
 * it and the ledger gives the hole back, COSMETIC refuses to move it at all. Ascension leaves the sky
 * full, and a later gesture of the empty hand brings it down ({@link KinesisService#awaitSecondPress}).</p>
 */
public final class TelekinesisApex {
    /** A BORROWED hole is given back this long after the mass lands. */
    static final int SCAR_TICKS = 1200;
    /** Bodies and things Stillness holds at once. */
    static final int STILLNESS_CAP = 128;
    /** Stones a Bulwark keeps, and how far round the wielder they orbit. */
    static final int BULWARK_STONES = 8;
    static final double BULWARK_ORBIT = 2.3D;
    /** Game tests only: a Stillness radius instead of the tuned one (0 = off), so it cannot reach a neighbour. */
    public static double testStillnessRadius = 0.0D;

    private TelekinesisApex() {}

    public static void register() {
        new TelekinesisModes.ModeModule(MagicContent.TELEKINESIS_STILLNESS, TelekinesisApex::stillness).register();
        new AscensionModule().register();
        TelekinesisExtras.register(MagicContent.TELEKINESIS_BULWARK, true, TelekinesisApex::bulwark);
    }

    /**
     * The cells of a disc of ground round {@code centre}: from each column's surface down, deepest at
     * the middle and shallowing to one block at the rim, nearest first, liftable only, capped.
     */
    static List<BlockPos> disc(ServerLevel level, BlockPos centre, int radius, int depth, int rung) {
        List<BlockPos> cells = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > radius) {
                    continue;
                }
                int x = centre.getX() + dx;
                int z = centre.getZ() + dz;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                if (Math.abs(top - centre.getY()) > 6) {
                    continue;
                }
                int here = Math.max(1, (int) Math.round(depth * (1.0D - (d / radius) * (d / radius))));
                for (int down = 0; down < here; down++) {
                    BlockPos pos = new BlockPos(x, top - down, z);
                    if (KinesisService.liftable(level, pos, rung)) {
                        cells.add(pos);
                    }
                }
            }
        }
        cells.sort(Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(centre)));
        return cells.size() > HandMath.MASS ? new ArrayList<>(cells.subList(0, HandMath.MASS)) : cells;
    }

    /**
     * Blocks in flight: each strikes the bodies it passes through once, and when the last has landed
     * the terrain session is closed (a BORROWED hole starts healing).
     */
    static final class Hurled implements KinesisService.Job {
        private static final int MAX_TICKS = 160;
        private final ServerLevel level;
        private final ServerPlayer caster;
        private final List<FallingBlockEntity> blocks;
        private final float damage;
        private final MagicSkillDefinition skill;
        private final ApexTerrain terrain;
        private final Set<UUID> struck = new HashSet<>();
        private int ticks;

        Hurled(ServerLevel level, ServerPlayer caster, List<FallingBlockEntity> blocks, float damage, MagicSkillDefinition skill, ApexTerrain terrain) {
            this.level = level;
            this.caster = caster;
            this.blocks = new ArrayList<>(blocks);
            this.damage = damage;
            this.skill = skill;
            this.terrain = terrain;
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public boolean tick() {
            blocks.removeIf(block -> !block.isAlive());
            if (blocks.isEmpty() || ++ticks > MAX_TICKS) {
                return true;
            }
            for (FallingBlockEntity block : blocks) {
                if (block.getDeltaMovement().lengthSqr() < 0.04D) {
                    continue;
                }
                for (LivingEntity body : Bodies.of(level, LivingEntity.class, block.getBoundingBox().inflate(0.3D),
                        body -> damage > 0.0F && body != caster && !struck.contains(body.getUUID()) && !KinesisService.spared(caster, body))) {
                    struck.add(body.getUUID());
                    SkillTargets.hurt(level, caster, body, damage, skill, false);
                }
            }
            return false;
        }

        @Override
        public void end() {
            if (terrain != null) {
                terrain.finish(SCAR_TICKS, net.minecraft.world.level.block.state.BlockState::isAir);
            }
        }
    }

    // ---- Stillness ----

    static CastResult stillness(CastContext ctx, ServerPlayer player, int rung) {
        double radius = testStillnessRadius > 0.0D ? testStillnessRadius
                : ctx.size() * Math.sqrt(KinesisLadder.force(rung) / KinesisLadder.force(3));
        KinesisService.start(new Still(player, radius, ctx.duration()));
        for (double r = 2.0D; r <= radius; r += radius / 3.0D) {
            KinesisService.ripple(ctx.level(), player.position(), r);
        }
        ctx.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2F, 0.6F);
        return CastResult.SUCCESS;
    }

    /** Everything that moves in the sphere stops where it is until the time is up, then goes on. */
    static final class Still implements KinesisService.Job {
        private final ServerLevel level;
        private final ServerPlayer caster;
        private final double radius;
        private final Map<UUID, Frozen> frozen = new HashMap<>();
        private int ticks;

        private record Frozen(Entity entity, Vec3 at, Vec3 velocity, boolean hadNoGravity, HeldEntityService.Hold hold) {}

        Still(ServerPlayer caster, double radius, int ticks) {
            this.level = caster.serverLevel();
            this.caster = caster;
            this.radius = radius;
            this.ticks = ticks;
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public boolean tick() {
            if (!caster.isAlive() || caster.level() != level || --ticks < 0) {
                return true;
            }
            if (ticks % 2 == 0 && frozen.size() < STILLNESS_CAP) {
                Vec3 centre = caster.position();
                for (Entity entity : Bodies.around(level, caster, caster.getBoundingBox().inflate(radius),
                        entity -> !frozen.containsKey(entity.getUUID()) && KinesisService.movable(caster, entity)
                                && !KinesisService.spared(caster, entity) && !pinned(entity) && entity.position().distanceTo(centre) <= radius)) {
                    if (frozen.size() >= STILLNESS_CAP) {
                        break;
                    }
                    freeze(entity);
                }
            }
            for (Frozen still : frozen.values()) {
                Entity entity = still.entity();
                if (!entity.isAlive()) {
                    continue;
                }
                if (entity instanceof ServerPlayer player) {
                    KinesisService.tether(player, still.at());
                } else if (still.hold() == null) {
                    entity.setPos(still.at().x, still.at().y, still.at().z);
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.hurtMarked = true;
                    if (entity instanceof FallingBlockEntity falling) {
                        falling.time = 1;
                    }
                }
                KinesisService.keepAloft(entity);
                if (ticks % 10 == 0) {
                    level.sendParticles(ParticleTypes.ENCHANT, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5D, entity.getZ(),
                            2, 0.2D, 0.2D, 0.2D, 0.0D);
                }
            }
            return false;
        }

        /** A block already hung in someone's hand, sky or bulwark: it stands still as it is. */
        private static boolean pinned(Entity entity) {
            return entity instanceof FallingBlockEntity && entity.isNoGravity();
        }

        private void freeze(Entity entity) {
            if (entity instanceof ServerPlayer) {
                frozen.put(entity.getUUID(), new Frozen(entity, entity.position(), Vec3.ZERO, false, null));
                return;
            }
            HeldEntityService.Hold hold = null;
            if (entity instanceof LivingEntity living) {
                hold = HeldEntityService.hold(living, living.position(), ticks + 2, true, caster, KinesisService.HOLD_TAG);
            }
            frozen.put(entity.getUUID(), new Frozen(entity, entity.position(), entity.getDeltaMovement(), entity.isNoGravity(), hold));
            entity.setNoGravity(true);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.hurtMarked = true;
        }

        @Override
        public void end() {
            // Time starts again: everything goes on as it was going.
            for (Frozen still : frozen.values()) {
                Entity entity = still.entity();
                if (!entity.isAlive()) {
                    continue;
                }
                if (still.hold() != null) {
                    // Someone else's now, or let go by the hold itself, which gives the gravity back.
                    if (HeldEntityService.get(entity) != still.hold()) {
                        continue;
                    }
                    HeldEntityService.release(entity);
                } else if (!(entity instanceof ServerPlayer)) {
                    entity.setNoGravity(still.hadNoGravity());
                }
                KinesisService.impel(entity, still.velocity());
            }
            frozen.clear();
        }
    }

    // ---- Bulwark ----

    static CastResult bulwark(CastContext ctx, ServerPlayer player, int rung) {
        ApexTerrainMode mode = ApexService.terrainModeFor(player);
        if (mode == ApexTerrainMode.COSMETIC) {
            player.displayClientMessage(Component.translatable("message.magical.kinesis.ground_holds"), true);
            return CastResult.HANDLED;
        }
        PlayerMagicState state = ctx.state();
        if (!TelekinesisExtras.payFor(player, state, ctx.definition())) {
            return CastResult.HANDLED;
        }
        ApexTerrain terrain = new ApexTerrain(ctx.level(), player, mode, BULWARK_STONES * 2);
        List<FallingBlockEntity> stones = new ArrayList<>();
        BlockPos feet = player.blockPosition().below();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-3, -2, -3), feet.offset(3, 0, 3))) {
            if (stones.size() >= BULWARK_STONES) {
                break;
            }
            if (pos.getX() == feet.getX() && pos.getZ() == feet.getZ()) {
                continue;
            }
            FallingBlockEntity stone = KinesisService.liftOut(terrain, ctx.level(), pos.immutable(), rung);
            if (stone != null) {
                stone.setHurtsEntities(2.0F, 40);
                stones.add(stone);
            }
        }
        if (stones.isEmpty()) {
            terrain.finish(0, net.minecraft.world.level.block.state.BlockState::isAir);
            player.displayClientMessage(Component.translatable("message.magical.kinesis.too_hard"), true);
            return CastResult.HANDLED;
        }
        int upkeep = Math.max(1, ctx.stats().manaCost() / 10);
        float damage = ctx.damage() * KinesisLadder.force(rung);
        double strength = ctx.stats().speed() * KinesisLadder.force(rung);
        KinesisService.start(new Orbit(player, ctx.definition(), stones, terrain, upkeep, ctx.duration(), damage, strength));
        return CastResult.HANDLED;
    }

    /**
     * Stones circling the wielder while the key is held. Each takes one blow meant for the wielder
     * ({@link KinesisService#absorbBlow}) or one projectile that comes inside the ring, and breaks
     * doing it; on release the rest fly out along the gaze.
     */
    static final class Orbit extends TelekinesisExtras.HeldJob {
        private final List<FallingBlockEntity> stones;
        private final ApexTerrain terrain;
        private final float damage;
        private final double strength;
        private boolean thrown;

        Orbit(ServerPlayer caster, MagicSkillDefinition skill, List<FallingBlockEntity> stones, ApexTerrain terrain,
                int upkeepMana, int maxTicks, float damage, double strength) {
            super(caster, skill, upkeepMana, maxTicks);
            this.stones = new ArrayList<>(stones);
            this.terrain = terrain;
            this.damage = damage;
            this.strength = strength;
            KinesisService.guard(caster, this::spendStone);
        }

        private boolean spendStone() {
            stones.removeIf(stone -> !stone.isAlive());
            if (stones.isEmpty()) {
                return false;
            }
            FallingBlockEntity stone = stones.remove(stones.size() - 1);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stone.getBlockState()), stone.getX(), stone.getY(),
                    stone.getZ(), 16, 0.3D, 0.3D, 0.3D, 0.1D);
            level.playSound(null, stone.getX(), stone.getY(), stone.getZ(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
            stone.discard();
            return true;
        }

        @Override
        boolean step() {
            stones.removeIf(stone -> !stone.isAlive());
            if (stones.isEmpty()) {
                return true;
            }
            Vec3 centre = caster.position().add(0.0D, 1.1D, 0.0D);
            double spin = age * 0.12D;
            for (int i = 0; i < stones.size(); i++) {
                double angle = spin + Math.PI * 2.0D * i / stones.size();
                double bob = Math.sin(age * 0.2D + i) * 0.25D;
                KinesisService.pin(stones.get(i), centre.add(Math.cos(angle) * BULWARK_ORBIT, bob - 0.5D, Math.sin(angle) * BULWARK_ORBIT));
            }
            for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, caster.getBoundingBox().inflate(BULWARK_ORBIT + 0.6D),
                    projectile -> projectile.getOwner() != caster)) {
                if (spendStone()) {
                    projectile.discard();
                }
            }
            return false;
        }

        @Override
        public void end() {
            KinesisService.unguard(caster);
            stones.removeIf(stone -> !stone.isAlive());
            if (thrown || stones.isEmpty()) {
                terrain.finish(SCAR_TICKS, net.minecraft.world.level.block.state.BlockState::isAir);
                return;
            }
            thrown = true;
            Vec3 look = caster.getLookAngle();
            for (FallingBlockEntity stone : stones) {
                KinesisService.loose(stone, look.scale(strength).add(0.0D, 0.15D, 0.0D));
            }
            KinesisService.start(new Hurled(level, caster, stones, damage, skill, terrain));
        }
    }

    // ---- Ascension ----

    /** Ascension: refused before it bills (no ground, no room for a catastrophe), then a controller. */
    static final class AscensionModule implements SkillModule {
        @Override
        public MagicSkillDefinition definition() {
            return MagicContent.TELEKINESIS_ASCENSION;
        }

        @Override
        public SkillCastHandler handler() {
            return new SkillCastHandler() {
                @Override
                public boolean refuses(ServerPlayer player, boolean sneak) {
                    if (KinesisService.rung(player) < KinesisLadder.RUNGS - 1) {
                        player.displayClientMessage(Component.translatable("message.magical.skill_locked"), true);
                        return true;
                    }
                    return ApexAim.groundPoint(player, AscensionEntity.AIM_RANGE) == null
                            || !ApexService.admit(player, definition());
                }

                @Override
                public CastResult cast(CastContext ctx) {
                    if (!(ctx.caster() instanceof ServerPlayer player)) {
                        return CastResult.FAILED;
                    }
                    Vec3 centre = ApexAim.groundPoint(player, AscensionEntity.AIM_RANGE);
                    if (centre == null) {
                        return CastResult.FAILED;
                    }
                    AscensionEntity ascension = AscensionEntity.create(player, ctx.stats(), centre);
                    if (ascension == null) {
                        return CastResult.FAILED;
                    }
                    ctx.level().addFreshEntity(ascension);
                    KinesisService.awaitSecondPress(player, definition().id(), ascension);
                    return CastResult.SUCCESS;
                }

                @Override
                public MobCastProfile mob() {
                    return MobCastProfile.NONE;
                }
            };
        }

        @Override
        public VisualProfile.Builder profile() {
            return KinesisProfiles.mode(definition());
        }
    }

    /** Items near a point, for Ascension's sweep. */
    public static List<ItemEntity> itemsIn(ServerLevel level, AABB box, int cap) {
        List<ItemEntity> items = Bodies.of(level, ItemEntity.class, box);
        return items.size() > cap ? items.subList(0, cap) : items;
    }
}

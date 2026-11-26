package com.efkrdnz.magical.magic.primordial.law;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.primordial.PrimordialBudget;
import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import com.efkrdnz.magical.magic.primordial.PrimordialTerrain;
import com.efkrdnz.magical.magic.primordial.shape.BeforeShape;
import com.efkrdnz.magical.registry.MagicalBlocks;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayDeque;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Before on the server: the front that turns the world to First Clay, the unnaming of every body under
 * the dome, First Clay's pillars, and the return. The geometry is {@link BeforeShape}'s.
 *
 * <p>The unnaming itself - no skill, no regeneration, silent enchantments and passives - is
 * {@code PrimordialUnnaming}'s, which asks {@link PrimordialEntity#suppresses}; this law adds the
 * one thing that query cannot do, stripping the effects a body wears.
 *
 * <p>What a turned cell becomes: a block with a body becomes clay, a fluid becomes clay, and a thing
 * with no body (grass, a flower, a torch, a rail) becomes nothing, because a nameless world has no
 * small things in it. A block entity is never touched ({@code PrimordialTerrain}).
 *
 * <p>The return runs rim inward when the law ends. Borrowed ground is given back newest edit first,
 * which is the front backwards because the plan took it front-ordered; under Unmade, lasting clay
 * crumbles to air the same way. Lasting clay without Unmade stays.
 */
public final class BeforeLaw extends PrimordialLaw {
    private static final int STRIP_EVERY = 10;
    private static final int HUM_EVERY = 60;
    /** Ticks between the blocks of one rising pillar. */
    private static final int PILLAR_STEP = 2;
    /** How far down a column is walked looking for the ground under what stands on it. */
    private static final int GROUND_WALK = 48;

    private final BeforeShape shape;
    /** Lasting clay in the order it was made, which the Unmade crumble walks backwards. */
    private final LongArrayList turned = new LongArrayList();
    /** First Clay's pillar cells waiting to rise: packed position, then due age. */
    private final ArrayDeque<long[]> rising = new ArrayDeque<>();
    private int ox;
    private int oy;
    private int oz;
    private int reach;
    private int[] tops;
    private int[] grounds;
    private int lastPillar = Integer.MIN_VALUE / 2;
    private int returnEdits = -1;

    public BeforeLaw(PrimordialEntity cast) {
        super(cast);
        this.shape = cast.before();
    }

    @Override
    public int length() {
        return shape.length();
    }

    @Override
    public int aftermath() {
        return shape.aftermath();
    }

    @Override
    public AABB reach() {
        double r = shape.radius() + 4.0D;
        return cast.getBoundingBox().inflate(r, 0.0D, r).expandTowards(0.0D, r, 0.0D)
                .expandTowards(0.0D, -(BeforeShape.BELOW + 4.0D), 0.0D);
    }

    @Override
    public void begin(ServerLevel level) {
        if (tops == null) {
            capture(level);
        }
        Vec3 c = cast.position();
        level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 8.0F, 0.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 8.0F, 0.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 4.0F, 1.6F);
        ApexQuake.shake(level, c, 0.5D, shape.radius() * 1.2D, 30);
    }

    /** Reads the surface the plan builds on, on the server thread: the top of everything, and of the ground. */
    private void capture(ServerLevel level) {
        BlockPos at = cast.blockPosition();
        ox = at.getX();
        oy = at.getY();
        oz = at.getZ();
        reach = shape.changes() ? (int) Math.ceil(shape.radius()) : 0;
        int size = reach * 2 + 1;
        tops = new int[size * size];
        grounds = new int[size * size];
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int x = ox + dx;
                int z = oz + dz;
                int i = (dx + reach) * size + dz + reach;
                boolean loaded = level.hasChunk(x >> 4, z >> 4);
                tops[i] = loaded ? level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) : oy;
                grounds[i] = loaded ? groundUnder(level, x, z, tops[i]) : oy;
            }
        }
    }

    /**
     * The first air over the ground proper under a column whose top is {@code top}: walked down
     * through whatever stands on the ground - a trunk, a house's roof, the air inside it and its floor -
     * so the front turns them whole. No heightmap does this: every one of them counts a log as ground.
     */
    private static int groundUnder(ServerLevel level, int x, int z, int top) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, top - 1, z);
        for (int steps = 0; steps < GROUND_WALK && at.getY() > level.getMinY(); steps++) {
            if (natural(level, at, level.getBlockState(at))) {
                return at.getY() + 1;
            }
            at.move(Direction.DOWN);
        }
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** Ground a world stands on: soil, stone, sand, ice, water, bedrock - what nobody put there. */
    private static boolean natural(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(BlockTags.DIRT) || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.SAND) || state.is(BlockTags.TERRACOTTA)
                || state.is(BlockTags.ICE) || state.is(BlockTags.SNOW) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY)
                || state.is(Blocks.END_STONE) || state.is(MagicalBlocks.FIRST_CLAY.get()) || state.getDestroySpeed(level, pos) < 0.0F;
    }

    @Override
    public void tick(ServerLevel level, List<LivingEntity> bodies, int age) {
        sound(level, bodies, age);
        if (shape.holds(age)) {
            if (age % STRIP_EVERY == 0) {
                strip(bodies);
            }
            if (shape.clay() && cast.terrain().real()) {
                pillar(level, age);
            }
        }
        rise(level, age);
        if (age >= shape.length() && shape.changes()) {
            giveBack(level, age);
        }
    }

    private void sound(ServerLevel level, List<LivingEntity> bodies, int age) {
        Vec3 c = cast.position();
        if (age == shape.length()) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 8.0F, 0.7F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 6.0F, 0.5F);
        }
        if (!shape.holds(age) || age % HUM_EVERY != 0) {
            return;
        }
        // The one sound left under the dome: a low hum, heard only by those it has unnamed.
        for (LivingEntity body : bodies) {
            if (body instanceof Player player && cast.suppresses(player)) {
                player.playNotifySound(SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.5F);
            }
        }
    }

    /** Every effect a body under the dome wears is taken: nothing is named, so nothing holds. */
    private void strip(List<LivingEntity> bodies) {
        for (LivingEntity body : bodies) {
            if (body.isSpectator() || body.getActiveEffects().isEmpty() || !cast.suppresses(body)) {
                continue;
            }
            body.removeAllEffects();
        }
    }

    /** First Clay: while the caster sneaks and looks, a pillar rises where they look, one at a time. */
    private void pillar(ServerLevel level, int age) {
        if (!(cast.owner() instanceof ServerPlayer caster) || !caster.isShiftKeyDown() || age - lastPillar < BeforeShape.PILLAR_EVERY) {
            return;
        }
        HitResult hit = caster.pick(BeforeShape.PILLAR_REACH, 1.0F, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        boolean hanging = block.getDirection() == Direction.DOWN;
        BlockPos base = block.getBlockPos().relative(hanging ? Direction.DOWN : Direction.UP);
        Vec3 rel = Vec3.atBottomCenterOf(base).subtract(cast.position());
        if (!shape.inside(rel.x, rel.y, rel.z)) {
            return;
        }
        lastPillar = age;
        int step = hanging ? -1 : 1;
        for (int i = 0; i < BeforeShape.PILLAR_HEIGHT; i++) {
            rising.add(new long[] {base.above(i * step).asLong(), age + (long) i * PILLAR_STEP});
        }
        level.playSound(null, base, SoundEvents.CALCITE_PLACE, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    /** Raises each waiting pillar cell that is due, through the cast's terrain so its mode and cap bind. */
    private void rise(ServerLevel level, int age) {
        if (rising.isEmpty()) {
            return;
        }
        PrimordialTerrain terrain = cast.terrain();
        BlockState clayState = MagicalBlocks.FIRST_CLAY.get().defaultBlockState();
        int clay = Block.getId(clayState);
        BlockParticleOption crumbs = new BlockParticleOption(ParticleTypes.BLOCK, clayState);
        while (!rising.isEmpty() && rising.peek()[1] <= age) {
            long cell = rising.poll()[0];
            terrain.write(cell, PrimordialCell.of(PrimordialCell.PLACE, clay));
            BlockPos pos = BlockPos.of(cell);
            if (level.getBlockState(pos).is(clayState.getBlock())) {
                level.sendParticles(crumbs, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 6, 0.4D, 0.4D, 0.4D, 0.02D);
            }
        }
    }

    /** The return, rim inward: borrowed ground comes back; under Unmade, lasting clay crumbles. */
    private void giveBack(ServerLevel level, int age) {
        PrimordialTerrain terrain = cast.terrain();
        double held = shape.held(age);
        long deadline = PrimordialBudget.deadline();
        if (terrain.mode() == ApexTerrainMode.BORROWED) {
            if (returnEdits < 0) {
                returnEdits = terrain.ledgerEdits();
            }
            // The plan took its ground in rings, so the share of edits left goes as the area held.
            double share = held / shape.radius();
            int keep = (int) Math.ceil(returnEdits * share * share);
            while (terrain.ledgerEdits() > keep && PrimordialBudget.now() < deadline) {
                terrain.giveBackNewest(stillOurs());
            }
        } else if (terrain.mode() == ApexTerrainMode.LASTING && shape.unmade()) {
            crumble(level, held, deadline);
        }
    }

    private void crumble(ServerLevel level, double held, long deadline) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        Vec3 c = cast.position();
        while (!turned.isEmpty() && PrimordialBudget.now() < deadline) {
            long cell = turned.getLong(turned.size() - 1);
            at.set(cell);
            if (Math.hypot(at.getX() + 0.5D - c.x, at.getZ() + 0.5D - c.z) < held) {
                return;
            }
            turned.removeLong(turned.size() - 1);
            if (level.isLoaded(at) && level.getBlockState(at).is(MagicalBlocks.FIRST_CLAY.get())) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), PrimordialTerrain.QUIET);
            }
        }
    }

    @Override
    public Supplier<PrimordialEdits> planner(ServerLevel level) {
        if (tops == null) {
            capture(level);
        }
        int[] top = tops;
        int[] ground = grounds;
        int r = reach;
        int size = r * 2 + 1;
        int x0 = ox;
        int y0 = oy;
        int z0 = oz;
        BeforeShape.Heights heights = new BeforeShape.Heights() {
            @Override
            public int top(int x, int z) {
                return read(top, x, z);
            }

            @Override
            public int ground(int x, int z) {
                return read(ground, x, z);
            }

            private int read(int[] map, int x, int z) {
                int dx = x - x0;
                int dz = z - z0;
                return Math.abs(dx) > r || Math.abs(dz) > r ? y0 : map[(dx + r) * size + dz + r];
            }
        };
        int cap = cap();
        return () -> shape.plan(heights, x0, y0, z0, cap);
    }

    @Override
    public PrimordialTerrain.Custom custom() {
        return new PrimordialTerrain.Custom() {
            @Override
            public BlockState replace(ServerLevel level, BlockPos pos, BlockState standing, int arg) {
                BlockState clay = MagicalBlocks.FIRST_CLAY.get().defaultBlockState();
                if (standing.isAir() || standing.is(clay.getBlock())) {
                    return null;
                }
                if (standing.getFluidState().isEmpty() && standing.getCollisionShape(level, pos).isEmpty()) {
                    return Blocks.AIR.defaultBlockState();
                }
                return clay;
            }

            @Override
            public void applied(ServerLevel level, BlockPos pos, BlockState was, BlockState now, int arg) {
                if (shape.unmade() && now.is(MagicalBlocks.FIRST_CLAY.get())) {
                    turned.add(pos.asLong());
                }
            }
        };
    }

    @Override
    public Predicate<BlockState> stillOurs() {
        return state -> state.is(MagicalBlocks.FIRST_CLAY.get());
    }

    @Override
    public int cap() {
        return 450_000;
    }
}

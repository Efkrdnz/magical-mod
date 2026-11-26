package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.apex.ApexMatter;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.apex.ApexTerrainMode;
import com.efkrdnz.magical.magic.kinesis.HandMath;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.network.RendSnapPayload;
import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * Ground in the hand: blocks torn out of the world and pinned round one centre that hangs on the
 * spring like anything else held. One block at Tier 2, a clump of 27 at Tier 3, and from Tier 4 it
 * keeps coming while the aim is still, up to {@link HandMath#MASS} - past the clump that is an Uproot
 * and the hand asks for its price.
 *
 * <p>At Tiers 2 and 3 every block is asked for through the ordinary break event and moved for good;
 * from Tier 4 every edit goes through an {@link ApexTerrain} session in the terrain mode of the
 * caster, as every Tier 4 and 5 edit must. Moved, never copied.</p>
 */
final class HandMass {
    /** Blocks torn a tick at most, whatever the growth curve asks. */
    private static final int TEAR_PER_TICK = 24;
    /** How far a block goes toward its place in the mass a tick. */
    private static final double SETTLE = 0.55D;
    /** The same while a power swings it: a mass in motion keeps its shape. */
    private static final double SWUNG = 0.85D;
    private static final double PACKED = 0.4D;
    private static final float PACKED_FORCE = 1.8F;
    /** What a block let fall does to a body under it. */
    private static final float FALL_DAMAGE = 4.0F;

    private final ServerLevel level;
    private final ServerPlayer caster;
    private final int rung;
    private final ApexTerrain terrain;
    private final ArrayDeque<BlockPos> pending;
    private final Vec3 origin;
    private final Map<FallingBlockEntity, Vec3> offsets = new LinkedHashMap<>();
    /** Those that were matter of a catastrophe, and are worth nothing. */
    private final Set<FallingBlockEntity> worthless = new HashSet<>();
    private Vec3 centre;
    private Vec3 velocity = Vec3.ZERO;
    private double lift;
    private int stillTicks;
    private boolean packed;
    private boolean gone;
    private int age;
    private List<FallingBlockEntity> arranged;
    private List<Vec3> places = List.of();

    private HandMass(ServerPlayer caster, int rung, ApexTerrain terrain, BlockPos at, List<BlockPos> cells) {
        this.level = caster.serverLevel();
        this.caster = caster;
        this.rung = rung;
        this.terrain = terrain;
        this.pending = new ArrayDeque<>(cells);
        this.origin = Vec3.atCenterOf(at);
        this.centre = origin;
    }

    /**
     * The ground at {@code at}, ready to come loose; null when it will not, and the caster has been
     * told why. Nothing is torn yet: the first block comes on the first tick.
     */
    static HandMass reach(ServerPlayer caster, int rung, BlockPos at) {
        ServerLevel level = caster.serverLevel();
        ApexTerrain terrain = null;
        if (rung >= 3) {
            ApexTerrainMode mode = ApexService.terrainModeFor(caster);
            if (mode == ApexTerrainMode.COSMETIC) {
                caster.displayClientMessage(Component.translatable("message.magical.kinesis.ground_holds"), true);
                return null;
            }
            terrain = new ApexTerrain(level, caster, mode, HandMath.MASS);
        }
        if (!KinesisService.liftable(level, at, rung)) {
            caster.displayClientMessage(Component.translatable("message.magical.kinesis.too_hard"), true);
            return null;
        }
        return new HandMass(caster, rung, terrain, at, cells(level, caster, at, rung));
    }

    private static List<BlockPos> cells(ServerLevel level, ServerPlayer caster, BlockPos at, int rung) {
        Set<BlockPos> cells = new LinkedHashSet<>();
        int radius = KinesisLadder.clumpRadius(rung);
        List<BlockPos> clump = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-radius, -radius, -radius), at.offset(radius, radius, radius))) {
            clump.add(pos.immutable());
        }
        clump.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        cells.addAll(clump);
        if (rung >= 3) {
            MagicSkillDefinition uproot = MagicContent.TELEKINESIS_UPROOT;
            float size = uproot.resolve(caster.getData(com.efkrdnz.magical.registry.MagicalAttachments.MAGIC_STATE)
                    .tuningFor(uproot.id())).size();
            int disc = Mth.clamp(Math.round(size), 4, 16);
            cells.addAll(TelekinesisApex.disc(level, at, disc, Mth.clamp(disc / 2, 2, 6), rung));
        }
        // Not the ground the wielder is standing on.
        AABB stance = caster.getBoundingBox().inflate(0.6D, 0.0D, 0.6D);
        cells.removeIf(pos -> pos.getY() < stance.minY && pos.getX() + 1.0D > stance.minX && pos.getX() < stance.maxX
                && pos.getZ() + 1.0D > stance.minZ && pos.getZ() < stance.maxZ);
        return new ArrayList<>(cells);
    }

    boolean live() {
        return !gone && !(offsets.isEmpty() && (pending.isEmpty() || age > 20));
    }

    int size() {
        return offsets.size();
    }

    boolean holds(net.minecraft.world.entity.Entity entity) {
        return entity instanceof FallingBlockEntity falling && offsets.containsKey(falling);
    }

    Vec3 centre() {
        return centre;
    }

    Vec3 velocity() {
        return velocity;
    }

    /** Roughly how far the mass reaches from its middle. */
    double radius() {
        return Math.max(0.6D, Math.cbrt(Math.max(1, offsets.size())) * 0.62D) * (packed ? 0.6D : 1.0D);
    }

    /** Whether the next block would take it past a clump: the moment the price of an Uproot falls due. */
    boolean wantsUproot() {
        return rung >= 3 && offsets.size() >= HandMath.CLUMP && !pending.isEmpty();
    }

    /** One tick: tear what is due, then hang round {@code target}. */
    void tick(Vec3 target, boolean growing, boolean uprooting) {
        age++;
        offsets.keySet().removeIf(block -> !block.isAlive());
        if (growing && !packed) {
            stillTicks++;
            tear(HandMath.grown(rung, stillTicks, uprooting));
        } else {
            growing = false;
        }
        lift += ((growing ? radius() + 1.0D : 0.0D) - lift) * 0.1D;
        Vec3 wanted = target.add(0.0D, lift, 0.0D);
        Vec3 next = HandMath.spring(centre, velocity, wanted, HandMath.weight(offsets.size(), rung));
        moveTo(stopAtWalls(centre.add(next)), SETTLE);
        if (age % 4 == 0 && !offsets.isEmpty()) {
            FallingBlockEntity any = any();
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, any.getBlockState()),
                    any.getX(), any.getY() - 0.3D, any.getZ(), 3, 0.5D, 0.1D, 0.5D, 0.0D);
        }
    }

    /** One tick straight at {@code target}, off the spring: how a power swings the ground held. */
    void swing(Vec3 target) {
        age++;
        offsets.keySet().removeIf(block -> !block.isAlive());
        moveTo(stopAtWalls(target), SWUNG);
    }

    /** Whether any of it would come to something if it were put away: ground that is only lent, or that a catastrophe made, would not. */
    boolean isWorthStowing() {
        return terrain != null && terrain.mode() == ApexTerrainMode.LASTING && offsets.keySet().stream().anyMatch(block -> !items(block).isEmpty());
    }

    /** What whoever took the block away whole and by hand would have: nothing for what cannot be had that way. */
    private List<ItemStack> items(FallingBlockEntity block) {
        if (!block.isAlive() || worthless.contains(block)) {
            return List.of();
        }
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        return Block.getDrops(block.getBlockState(), level, block.blockPosition(), null, caster, tool).stream().filter(stack -> !stack.isEmpty()).toList();
    }

    /** Each block to {@code away}, as its items; those it would not have stay, and nothing more is torn. */
    void stow(Predicate<ItemStack> away) {
        pending.clear();
        if (!isWorthStowing()) {
            return;
        }
        for (FallingBlockEntity block : List.copyOf(offsets.keySet())) {
            List<ItemStack> items = items(block);
            if (items.isEmpty() || !away.test(items.getFirst())) {
                continue;
            }
            for (ItemStack more : items.subList(1, items.size())) {
                if (!away.test(more)) {
                    block.spawnAtLocation(level, more);
                }
            }
            offsets.remove(block);
            block.discard();
        }
    }

    /** What is held, from the top down; {@code kept} are those that are the wielder's for good and worth something. */
    record Given(List<BlockState> states, BitSet kept) {}

    /** Every block has begun toward a place of its own; from now on they are given in the order of those. */
    void arrange(List<Vec3> places) {
        arranged = new ArrayList<>(offsets.keySet().stream().filter(FallingBlockEntity::isAlive)
                .sorted(Comparator.comparingDouble(FallingBlockEntity::getY)).toList());
        // The lowest of them to the lowest of the places, or they would all cross in the middle.
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < Math.min(places.size(), arranged.size()); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingDouble(i -> places.get(i).y));
        FallingBlockEntity[] placed = new FallingBlockEntity[order.size()];
        for (int i = 0; i < placed.length; i++) {
            placed[order.get(i)] = arranged.get(i);
        }
        arranged = List.of(placed);
        this.places = places;
        pending.clear();
    }

    /** So much of the way there, each in its turn. */
    void arranged(double share) {
        for (int i = 0; arranged != null && i < arranged.size(); i++) {
            FallingBlockEntity block = arranged.get(i);
            double turn = 0.45D * i / arranged.size();
            double u = Mth.clamp((share - turn) / 0.55D, 0.0D, 1.0D);
            Vec3 from = offsets.get(block);
            if (from != null && u > 0.0D) {
                offsets.put(block, from.lerp(places.get(i), Math.min(1.0D, 0.12D + 0.5D * u * u)));
            }
        }
    }

    Given given() {
        List<FallingBlockEntity> blocks = arranged != null ? arranged.stream().filter(FallingBlockEntity::isAlive).toList()
                : offsets.keySet().stream().filter(FallingBlockEntity::isAlive).sorted(Comparator.comparingDouble(block -> -block.getY())).toList();
        BitSet kept = new BitSet();
        for (int i = 0; i < blocks.size(); i++) {
            kept.set(i, (terrain == null || terrain.mode() == ApexTerrainMode.LASTING) && !worthless.contains(blocks.get(i)));
        }
        return new Given(blocks.stream().map(FallingBlockEntity::getBlockState).toList(), kept);
    }

    /** All of it out of the world: it has become something else. */
    void giveUp() {
        offsets.keySet().forEach(FallingBlockEntity::discard);
        offsets.clear();
        finish();
    }

    /** All of it somewhere else, as it is. */
    void shift(Vec3 by) {
        centre = centre.add(by);
        for (FallingBlockEntity block : offsets.keySet()) {
            block.teleportTo(block.getX() + by.x, block.getY() + by.y, block.getZ() + by.z);
        }
        RendSnapPayload.send(offsets.keySet());
    }

    /** Where it came out of the ground. */
    Vec3 origin() {
        return origin;
    }

    /** What it rings as: the ore in it, else what most of it is; null with nothing in it. */
    Block kind() {
        Map<Block, Integer> counts = new HashMap<>();
        offsets.keySet().stream().filter(FallingBlockEntity::isAlive).forEach(block -> counts.merge(block.getBlockState().getBlock(), 1, Integer::sum));
        Comparator<Map.Entry<Block, Integer>> most = Map.Entry.comparingByValue();
        return counts.entrySet().stream().filter(entry -> entry.getKey().defaultBlockState().is(Tags.Blocks.ORES)).max(most)
                .or(() -> counts.entrySet().stream().max(most)).map(Map.Entry::getKey).orElse(null);
    }

    /** Every held block of it comes apart, and leaves what a pick would have had of it. */
    void pop(Block kind) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        for (FallingBlockEntity block : List.copyOf(offsets.keySet())) {
            BlockState state = block.getBlockState();
            if (!block.isAlive() || !state.is(kind)) {
                continue;
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), block.getX(), block.getY() + 0.5D, block.getZ(), 10, 0.3D, 0.3D, 0.3D, 0.1D);
            if (terrain != null && terrain.mode() == ApexTerrainMode.LASTING && !worthless.contains(block)) {
                Block.getDrops(state, level, block.blockPosition(), null, caster, tool).forEach(stack -> block.spawnAtLocation(level, stack));
            }
            offsets.remove(block);
            block.discard();
        }
        if (offsets.isEmpty()) {
            pending.clear();
        }
    }

    private void moveTo(Vec3 to, double settle) {
        velocity = to.subtract(centre);
        centre = to;
        double pull = packed ? PACKED : 1.0D;
        for (Map.Entry<FallingBlockEntity, Vec3> held : offsets.entrySet()) {
            Vec3 slot = centre.add(held.getValue().scale(pull));
            KinesisService.pin(held.getKey(), held.getKey().position().lerp(slot, settle));
        }
        stopProjectiles();
    }

    private FallingBlockEntity any() {
        int skip = level.random.nextInt(offsets.size());
        for (FallingBlockEntity block : offsets.keySet()) {
            if (skip-- == 0) {
                return block;
            }
        }
        throw new IllegalStateException("an empty mass has no block");
    }

    /** The middle of the mass never goes through a wall: the line it moves along is clipped. */
    private Vec3 stopAtWalls(Vec3 wanted) {
        if (wanted.distanceToSqr(centre) < 1.0E-6D) {
            return wanted;
        }
        if (!KinesisService.within(level, wanted)) {
            return centre;
        }
        BlockHitResult hit = level.clip(new ClipContext(centre, wanted, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return hit.getType() == HitResult.Type.MISS ? wanted : hit.getLocation();
    }

    private void tear(int due) {
        int torn = 0;
        while (offsets.size() < due && torn < TEAR_PER_TICK && !pending.isEmpty() && (terrain == null || terrain.canSpend())) {
            BlockPos pos = pending.poll();
            boolean isMatter = ApexMatter.get(level).contains(pos);
            FallingBlockEntity block = terrain == null ? KinesisService.takeLoose(caster, pos, rung)
                    : KinesisService.liftOut(terrain, level, pos, rung);
            if (block == null) {
                continue;
            }
            block.setHurtsEntities(2.0F, 40);
            offsets.put(block, Vec3.atBottomCenterOf(pos).subtract(origin));
            if (isMatter) {
                worthless.add(block);
            }
            torn++;
            if (torn <= 4) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block.getBlockState()), pos.getX() + 0.5D,
                        pos.getY() + 0.5D, pos.getZ() + 0.5D, 8, 0.3D, 0.3D, 0.3D, 0.05D);
            }
        }
        if (torn > 0 && age % 3 == 1) {
            level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
    }

    /** A mass between two people is a wall: what is shot into it stays in it. */
    private void stopProjectiles() {
        if (offsets.isEmpty()) {
            return;
        }
        double reach = radius() + 0.4D;
        AABB box = new AABB(centre, centre).inflate(reach);
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, box, projectile -> projectile.getOwner() != caster)) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, any().getBlockState()), projectile.getX(),
                    projectile.getY(), projectile.getZ(), 10, 0.15D, 0.15D, 0.15D, 0.05D);
            level.playSound(null, projectile.getX(), projectile.getY(), projectile.getZ(), SoundEvents.STONE_HIT, SoundSource.PLAYERS, 1.0F, 0.8F);
            projectile.discard();
        }
    }

    /** Clench on a Tier 4 mass: drawn in tight, and it lands harder for it. */
    void pack() {
        packed = true;
        burstDust(3);
    }

    boolean packed() {
        return packed;
    }

    /** Clench below Tier 4: the block goes to what it would have dropped. */
    void crumble() {
        for (FallingBlockEntity block : offsets.keySet()) {
            BlockState state = block.getBlockState();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), block.getX(), block.getY() + 0.5D, block.getZ(),
                    12, 0.3D, 0.3D, 0.3D, 0.08D);
            Block.dropResources(state, level, block.blockPosition());
            block.discard();
        }
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
        offsets.clear();
        finish();
    }

    /** Burst where it is, into what a pick would have had of it where it is the wielder's for good. */
    void shatters() {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        int shown = 0;
        for (FallingBlockEntity block : offsets.keySet()) {
            BlockState state = block.getBlockState();
            if (shown++ < 60) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), block.getX(), block.getY() + 0.5D, block.getZ(), 10, 0.4D, 0.4D, 0.4D, 0.2D);
            }
            if (block.isAlive() && (terrain == null || terrain.mode() == ApexTerrainMode.LASTING) && !worthless.contains(block)) {
                Block.getDrops(state, level, block.blockPosition(), null, caster, tool).forEach(stack -> block.spawnAtLocation(level, stack));
            }
        }
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.6F, 0.7F);
        giveUp();
    }

    /** Let go: every block flies at {@code at} blocks a tick, or falls if that is nothing. */
    void hurl(Vec3 at, MagicSkillDefinition skill, float scale) {
        double speed = at.length() * 20.0D;
        float damage = Math.max(FALL_DAMAGE * scale, HandMath.impact(speed, scale)) * (offsets.size() > 1 ? 1.5F : 1.0F) * (packed ? PACKED_FORCE : 1.0F);
        for (FallingBlockEntity block : offsets.keySet()) {
            double loose = packed ? 0.02D : 0.06D;
            Vec3 spread = speed < 1.0D ? Vec3.ZERO
                    : new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian()).scale(loose);
            KinesisService.loose(block, at.add(spread));
        }
        fly(damage, skill);
    }

    /** Clap on a mass: every block away from the middle. */
    void burst(MagicSkillDefinition skill, float damage) {
        for (FallingBlockEntity block : offsets.keySet()) {
            Vec3 out = block.position().subtract(centre);
            if (out.lengthSqr() < 1.0E-3D) {
                out = new Vec3(level.random.nextGaussian(), level.random.nextDouble(), level.random.nextGaussian());
            }
            KinesisService.loose(block, out.normalize().scale(1.1D + level.random.nextDouble() * 0.5D).add(0.0D, 0.25D, 0.0D));
        }
        burstDust(6);
        fly(damage, skill);
    }

    private void fly(float damage, MagicSkillDefinition skill) {
        if (gone) {
            return;
        }
        gone = true;
        pending.clear();
        KinesisService.start(new TelekinesisApex.Hurled(level, caster, new ArrayList<>(offsets.keySet()), damage, skill, terrain));
    }

    private void finish() {
        if (!gone) {
            gone = true;
            pending.clear();
            if (terrain != null) {
                terrain.finish(TelekinesisApex.SCAR_TICKS, BlockState::isAir);
            }
        }
    }

    private void burstDust(int each) {
        int shown = 0;
        for (FallingBlockEntity block : offsets.keySet()) {
            if (shown++ > 40) {
                return;
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block.getBlockState()), block.getX(), block.getY() + 0.5D,
                    block.getZ(), each, 0.4D, 0.4D, 0.4D, 0.1D);
        }
    }

    /** The hand is over for any other reason: whatever is up comes down where it is. */
    void drop(MagicSkillDefinition skill) {
        if (!gone) {
            hurl(Vec3.ZERO, skill, 1.0F);
        }
    }
}

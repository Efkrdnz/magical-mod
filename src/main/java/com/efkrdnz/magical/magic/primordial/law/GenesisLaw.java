package com.efkrdnz.magical.magic.primordial.law;

import com.efkrdnz.magical.entity.primordial.PrimordialEntity;
import com.efkrdnz.magical.magic.primordial.PrimordialDamage;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import com.efkrdnz.magical.magic.primordial.PrimordialTerrain;
import com.efkrdnz.magical.magic.primordial.shape.GenesisGrove;
import com.efkrdnz.magical.magic.primordial.shape.GenesisIslands;
import com.efkrdnz.magical.magic.primordial.shape.GenesisNeedles;
import com.efkrdnz.magical.magic.primordial.shape.GenesisShape;
import com.efkrdnz.magical.magic.primordial.shape.MovingGround;
import com.efkrdnz.magical.mixin.ServerGamePacketListenerImplAccessor;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Genesis on the server: the land the pure shapes describe, laid block by block, and what it does to
 * the bodies on it. Creation, not unmaking - it harms nothing it can carry.
 *
 * <ul>
 *   <li><b>The mountain</b> ({@link GenesisShape}) rises under everything standing on it, which is
 *       carried up on its surface - a mob by this class, a player by their own client, the server only
 *       keeping their flight count at nothing. A body the rock rises into (under an overhang, in a cave)
 *       is entombed: hurt each second and pushed up to the nearest open air.</li>
 *   <li><b>The Spire</b> ({@link GenesisNeedles}) sweeps the ground flat and raises a field of stone
 *       needles round a great spire to the build limit. One needle bursts up under every group of bodies
 *       that stood in the field when the law began, runs them through and carries them to its tip; the
 *       rest erupt from the middle outward, and a body one grows into is shoved aside.</li>
 *   <li><b>Archipelago</b> ({@link GenesisIslands}) moves its islands through {@link GroundLift}, which
 *       carries their riders and writes them back in the sky.</li>
 *   <li><b>Wildwood</b> ({@link GenesisGrove}) grows trees; a body on its root lines is held fast, and
 *       one under a closed crown goes blind.</li>
 * </ul>
 */
public final class GenesisLaw extends PrimordialLaw {
    private static final int ENTOMB_EVERY = 20;
    private static final float ENTOMB_SLICE = 0.08F;
    private static final int CARRY_PAST = 8;
    private static final int ROOT_TICKS = 25;
    private static final int BLIND_TICKS = 60;
    private static final int LEAF_SCAN = 16;
    private static final int ESCAPE_SCAN = 96;
    private static final int SHOVE_EVERY = 5;
    private static final int SHOVE_SCAN = 10;
    private static final float STAB_SLICE = 0.45F;
    private static final double PARTICLE_RANGE = 256.0D;

    private final GenesisShape mountain;
    private final GenesisIslands islands;
    private final GenesisGrove grove;
    private final GroundLift lift;
    private final boolean[] raised;
    private final IntOpenHashSet carried = new IntOpenHashSet();
    private final boolean field;
    private GenesisNeedles needles;
    private boolean[] erupted;
    private List<List<LivingEntity>> runThrough;
    private int ox;
    private int oy;
    private int oz;
    private int reach;
    private int size;
    private int[] bases;
    private int[] targets;
    private int[] surfaces;

    public GenesisLaw(PrimordialEntity cast) {
        super(cast);
        String perk = cast.perk();
        this.islands = "archipelago".equals(perk) ? (GenesisIslands) cast.movingGround() : null;
        this.grove = "wildwood".equals(perk) ? cast.grove() : null;
        this.mountain = islands == null && grove == null ? cast.genesis() : null;
        this.field = mountain != null && mountain.form() == GenesisShape.Form.SPIRE;
        this.lift = islands == null ? null : new GroundLift(cast, islands, (state, pos) -> state);
        this.raised = new boolean[islands == null ? 0 : islands.pieces()];
    }

    @Override
    public int length() {
        return islands != null ? islands.length() : grove != null ? grove.length()
                : field ? GenesisNeedles.lengthFor(mountain.rise()) : mountain.length();
    }

    @Override
    public int aftermath() {
        return 120;
    }

    private double extent() {
        return islands != null ? islands.extent() : grove != null ? grove.extent()
                : field ? GenesisNeedles.extentFor(mountain.radius(), cast.radius()) : mountain.extent();
    }

    @Override
    public AABB reach() {
        double across = extent() + 4.0D;
        double up = islands != null ? GenesisIslands.CAP_UP + 100.0D : grove != null ? 110.0D : mountain.peak() + 12.0D;
        return cast.getBoundingBox().inflate(across, 0.0D, across).expandTowards(0.0D, up, 0.0D).expandTowards(0.0D, -24.0D, 0.0D);
    }

    @Override
    public void begin(ServerLevel level) {
        if (lift != null) {
            lift.capture(level);
        } else {
            capture(level);
        }
        Vec3 c = cast.position();
        level.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 10.0F, 0.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 10.0F, 0.3F);
    }

    /** Reads every column's soil and surface round the aim, and (for the mountain) how high it will stand. */
    private void capture(ServerLevel level) {
        BlockPos at = cast.blockPosition();
        ox = at.getX();
        oy = at.getY();
        oz = at.getZ();
        reach = (int) Math.ceil(extent());
        size = reach * 2 + 1;
        bases = new int[size * size];
        targets = new int[size * size];
        surfaces = new int[size * size];
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int i = (dx + reach) * size + dz + reach;
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, ox + dx, oz + dz);
                surfaces[i] = surface;
                bases[i] = GenesisShape.ground(level, ox + dx, oz + dz, surface, level.getMinY());
                targets[i] = mountain == null || field ? bases[i] : mountain.target(bases[i], oy, dx, dz);
            }
        }
    }

    private boolean captured() {
        return lift != null ? lift.captured() : bases != null;
    }

    private int index(int x, int z) {
        int dx = x - ox;
        int dz = z - oz;
        return Math.abs(dx) > reach || Math.abs(dz) > reach ? -1 : (dx + reach) * size + dz + reach;
    }

    @Override
    public void tick(ServerLevel level, List<LivingEntity> bodies, int age) {
        if (!captured()) {
            return;
        }
        if (islands != null) {
            for (int p = 0; p < islands.pieces(); p++) {
                if (!raised[p] && age >= islands.liftAt(p)) {
                    raised[p] = true;
                    tearLoose(level, p);
                }
            }
            lift.carry(lift.withOwner(bodies), age);
            return;
        }
        if (field) {
            field(level, bodies, age);
            return;
        }
        if (mountain != null) {
            List<LivingEntity> riders = withOwner(bodies);
            carry(riders, age);
            if (age % ENTOMB_EVERY == 0 && age <= mountain.rise() + ENTOMB_EVERY) {
                entomb(level, riders);
            }
            sound(level, age);
            return;
        }
        if (age % ENTOMB_EVERY == 0 && age <= grove.length()) {
            entomb(level, withOwner(bodies));
        }
        grove(level, bodies, age);
    }

    private List<LivingEntity> withOwner(List<LivingEntity> bodies) {
        if (!(cast.owner() instanceof LivingEntity owner) || bodies.contains(owner) || owner.level() != cast.level()) {
            return bodies;
        }
        List<LivingEntity> all = new ArrayList<>(bodies);
        all.add(owner);
        return all;
    }

    /** Holds every body standing on the rising land on its surface, the tick it rises. */
    private void carry(List<LivingEntity> bodies, int age) {
        if (age > mountain.rise() + CARRY_PAST) {
            carried.clear();
            return;
        }
        for (LivingEntity body : bodies) {
            int i = index(body.getBlockX(), body.getBlockZ());
            int id = body.getId();
            if (i < 0 || targets[i] <= bases[i]) {
                carried.remove(id);
                continue;
            }
            double top = mountain.surface(bases[i], targets[i], age);
            double y = body.getY();
            boolean was = carried.contains(id);
            if (y > top + 0.3D || y < top - (was ? 3.0D : 1.5D)) {
                if (y < top - 3.0D) {
                    carried.remove(id);
                }
                continue;
            }
            carried.add(id);
            body.fallDistance = 0.0F;
            if (body instanceof ServerPlayer player) {
                if (player.connection != null) {
                    ((ServerGamePacketListenerImplAccessor) player.connection).magical$setAboveGroundTickCount(0);
                }
                continue;
            }
            double next = mountain.surface(bases[i], targets[i], age + 1);
            body.setPos(body.getX(), top, body.getZ());
            Vec3 v = body.getDeltaMovement();
            body.setDeltaMovement(v.x, Math.max(0.0D, next - top), v.z);
            body.setOnGround(true);
        }
    }

    /** A body the land has grown into is hurt and pushed up to the first open air over it. */
    private void entomb(ServerLevel level, List<LivingEntity> bodies) {
        for (LivingEntity body : bodies) {
            BlockPos feet = body.blockPosition();
            if (!solid(level, feet) && !solid(level, BlockPos.containing(body.getEyePosition()))) {
                continue;
            }
            BlockPos.MutableBlockPos up = feet.mutable();
            int limit = Math.min(level.getMaxY(), feet.getY() + ESCAPE_SCAN);
            while (up.getY() < limit && (solid(level, up) || solid(level, up.above()))) {
                up.move(0, 1, 0);
            }
            body.teleportTo(body.getX(), up.getY(), body.getZ());
            body.fallDistance = 0.0F;
            PrimordialDamage.hurt(cast, body, Math.max(2.0F, body.getMaxHealth() * ENTOMB_SLICE));
        }
    }

    private static boolean solid(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isSuffocating(level, pos);
    }

    /** The needle field, laid out the first tick from where every body stands, then each needle's moment. */
    private void field(ServerLevel level, List<LivingEntity> bodies, int age) {
        if (needles == null) {
            needles = layOut(bodies);
        }
        List<GenesisNeedles.Needle> all = needles.needles();
        for (int i = 0; i < all.size(); i++) {
            GenesisNeedles.Needle n = all.get(i);
            if (n.stab()) {
                stab(level, i, n, bodies, age);
            } else if (!erupted[i] && age >= n.start()) {
                erupted[i] = true;
                erupt(level, n, false);
            }
        }
        if (age % SHOVE_EVERY == 0 && age <= needles.length()) {
            shove(level, withOwner(bodies));
        }
        fieldSound(level, age);
    }

    private GenesisNeedles layOut(List<LivingEntity> bodies) {
        List<double[]> marked = new ArrayList<>();
        for (LivingEntity body : bodies) {
            if (!cast.exempts(body.getId()) && body.isAlive()) {
                marked.add(new double[] {body.getX() - ox, body.getZ() - oz});
            }
        }
        List<double[]> spared = new ArrayList<>();
        if (!cast.scenario() && cast.owner() instanceof LivingEntity owner && owner.level() == cast.level()) {
            spared.add(new double[] {owner.getX() - ox, owner.getZ() - oz});
        }
        GenesisNeedles laid = GenesisNeedles.of(mountain, cast.radius(), marked, spared);
        erupted = new boolean[laid.needles().size()];
        runThrough = new ArrayList<>();
        for (int i = 0; i < laid.needles().size(); i++) {
            runThrough.add(new ArrayList<>());
        }
        return laid;
    }

    /** The ground a needle rises from: its foot's column, swept. */
    private int footOf(GenesisNeedles.Needle n) {
        int fx = (int) Math.floor(n.x());
        int fz = (int) Math.floor(n.z());
        int i = index(ox + fx, oz + fz);
        int base = i < 0 ? oy : bases[i];
        return needles.swept(base, oy, fx + 0.5D, fz + 0.5D);
    }

    /** The first free block over a needle's tip at {@code age}: its foot raised by every layer already due. */
    private static int tipOf(GenesisNeedles.Needle n, int foot, int age) {
        int k = 0;
        while (k < n.height() && n.due(k) <= age) {
            k++;
        }
        return foot + k;
    }

    /**
     * A stab needle: the ground under the group shudders while the field is swept, then the needle bursts
     * up through every body still standing on it - one needle, however many - and carries them to its tip.
     */
    private void stab(ServerLevel level, int i, GenesisNeedles.Needle n, List<LivingEntity> bodies, int age) {
        double x = ox + n.x();
        double z = oz + n.z();
        int foot = footOf(n);
        if (age < GenesisNeedles.STAB_AT) {
            if (age % 2 == 0) {
                burst(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()), x, foot + 0.1D, z,
                        (int) (6 * n.radius()), n.radius() * 0.5D, 0.05D, n.radius() * 0.5D, 0.15D);
                burst(level, ParticleTypes.CRIT, x, foot + 0.2D, z, 4, n.radius() * 0.4D, 0.1D, n.radius() * 0.4D, 0.4D);
            }
            if (age % 6 == 0) {
                level.playSound(null, x, foot, z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F + age * 0.04F);
            }
            return;
        }
        List<LivingEntity> held = runThrough.get(i);
        if (age == GenesisNeedles.STAB_AT) {
            for (LivingEntity body : bodies) {
                double across = Math.hypot(body.getX() - x, body.getZ() - z);
                if (cast.exempts(body.getId()) || across > n.radius() + 0.8D || Math.abs(body.getY() - foot) > 4.0D) {
                    continue;
                }
                PrimordialDamage.hurt(cast, body, body.getMaxHealth() * STAB_SLICE);
                held.add(body);
            }
            erupt(level, n, true);
            for (LivingEntity body : held) {
                level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.TRIDENT_HIT, SoundSource.HOSTILE, 5.0F, 0.5F);
            }
        }
        if (age <= n.end() + 1) {
            int tip = tipOf(n, foot, age);
            for (LivingEntity body : held) {
                if (!body.isAlive() || body.level() != level) {
                    continue;
                }
                body.teleportTo(x, tip, z);
                body.setDeltaMovement(Vec3.ZERO);
                body.fallDistance = 0.0F;
                if (body instanceof ServerPlayer player && player.connection != null) {
                    ((ServerGamePacketListenerImplAccessor) player.connection).magical$setAboveGroundTickCount(0);
                }
            }
        } else if (age == n.end() + 2) {
            // Run through and lifted, not thrown down: the fall off the tip is forgiven.
            for (LivingEntity body : held) {
                body.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false, true));
                body.fallDistance = 0.0F;
            }
            held.clear();
        }
    }

    /** A needle breaking the ground: a spray of its rock and dust at its foot, and the crack of it. */
    private void erupt(ServerLevel level, GenesisNeedles.Needle n, boolean stab) {
        double x = ox + n.x();
        double z = oz + n.z();
        int foot = footOf(n);
        double r = n.radius();
        burst(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()), x, foot + 0.5D, z,
                (int) (24 * r), r * 0.6D, 0.4D, r * 0.6D, 0.35D);
        burst(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, x, foot + 0.5D, z, (int) (3 * r), r * 0.5D, 0.3D, r * 0.5D, 0.03D);
        burst(level, ParticleTypes.POOF, x, foot + 0.3D, z, (int) (8 * r), r * 0.8D, 0.1D, r * 0.8D, 0.12D);
        if (stab) {
            burst(level, ParticleTypes.EXPLOSION, x, foot + 1.0D, z, 2, r * 0.3D, 0.2D, r * 0.3D, 0.0D);
            level.playSound(null, x, foot, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.6F);
        }
        float pitch = (float) (1.1D - 0.12D * r);
        level.playSound(null, x, foot, z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 8.0F, pitch);
        level.playSound(null, x, foot, z, SoundEvents.POINTED_DRIPSTONE_LAND, SoundSource.HOSTILE, 6.0F, pitch * 0.6F);
    }

    /** A body a needle has grown into is pushed sideways out of the rock to the nearest open ground, and bruised. */
    private void shove(ServerLevel level, List<LivingEntity> bodies) {
        for (LivingEntity body : bodies) {
            BlockPos feet = body.blockPosition();
            if (!solid(level, feet) && !solid(level, BlockPos.containing(body.getEyePosition()))) {
                continue;
            }
            BlockPos out = aside(level, feet);
            if (out == null) {
                entomb(level, List.of(body));
                continue;
            }
            body.teleportTo(out.getX() + 0.5D, out.getY(), out.getZ() + 0.5D);
            body.fallDistance = 0.0F;
            PrimordialDamage.hurt(cast, body, Math.max(2.0F, body.getMaxHealth() * ENTOMB_SLICE));
        }
    }

    /** The nearest open place beside {@code feet}, ring by ring: two free blocks over something to stand on. */
    private static BlockPos aside(ServerLevel level, BlockPos feet) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int ring = 1; ring <= SHOVE_SCAN; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
                        continue;
                    }
                    for (int dy = -2; dy <= 3; dy++) {
                        at.set(feet.getX() + dx, feet.getY() + dy, feet.getZ() + dz);
                        if (!solid(level, at) && !solid(level, at.above()) && !level.getBlockState(at.below()).isAir()) {
                            return at.immutable();
                        }
                    }
                }
            }
        }
        return null;
    }

    private void fieldSound(ServerLevel level, int age) {
        Vec3 c = cast.position();
        int top = GenesisNeedles.STAB_AT + mountain.rise();
        if (age == 0) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 10.0F, 0.4F);
        }
        if (age > GenesisNeedles.STAB_AT && age < top && age % 8 == 0) {
            double share = (age - GenesisNeedles.STAB_AT) / (double) mountain.rise();
            double up = mountain.peak() * mountain.grown(age - GenesisNeedles.STAB_AT) * 0.5D;
            level.playSound(null, c.x, c.y + up, c.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 10.0F, 0.3F + 0.3F * (float) share);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 8.0F, 0.4F);
        }
        if (age == top) {
            level.playSound(null, c.x, c.y + mountain.peak(), c.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 10.0F, 0.6F);
        }
    }

    /** Particles every player within range sees, past the usual thirty-two block limit. */
    private static void burst(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count,
                              double dx, double dy, double dz, double speed) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(x, y, z) < PARTICLE_RANGE * PARTICLE_RANGE) {
                level.sendParticles(viewer, particle, true, false, x, y, z, count, dx, dy, dz, speed);
            }
        }
    }

    private void sound(ServerLevel level, int age) {
        Vec3 c = cast.position();
        int rise = mountain.rise();
        int every = mountain.form() == GenesisShape.Form.SPIRE ? 8 : 16;
        if (age < rise && age % every == 0) {
            float pitch = 0.3F + 0.25F * (float) mountain.grown(age);
            double up = mountain.peak() * mountain.grown(age) * 0.5D;
            level.playSound(null, c.x, c.y + up, c.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 10.0F, pitch);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 8.0F, pitch * 0.8F);
        }
        if (mountain.form() != GenesisShape.Form.MOUNTAIN) {
            return;
        }
        if (age == rise) {
            level.playSound(null, c.x, c.y + mountain.peak(), c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 10.0F, 0.6F);
            level.playSound(null, c.x, c.y + mountain.peak(), c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 10.0F, 0.5F);
        }
        double contour = mountain.contour(age);
        if (!Double.isNaN(contour) && age % 10 == 0) {
            level.playSound(null, c.x, c.y + mountain.peak() * contour, c.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 8.0F,
                    0.6F + 0.6F * (float) contour);
        }
    }

    private void tearLoose(ServerLevel level, int p) {
        BlockPos at = islands.middle(p, lift.ox(), lift.oy(), lift.oz());
        level.playSound(null, at.getX(), at.getY(), at.getZ(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 6.0F, 0.7F);
        level.playSound(null, at.getX(), at.getY(), at.getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 8.0F, 0.4F);
    }

    /** The grove: roots hold whatever stands on them, crowns blind whatever stands under them. */
    private void grove(ServerLevel level, List<LivingEntity> bodies, int age) {
        if (age < grove.length() && age % 12 == 0) {
            Vec3 c = cast.position();
            SoundEvent creak = age < grove.length() * GenesisGrove.TRUNK_SHARE ? SoundEvents.WOOD_PLACE : SoundEvents.AZALEA_LEAVES_PLACE;
            level.playSound(null, c.x, c.y + 10.0D, c.z, creak, SoundSource.HOSTILE, 8.0F, 0.4F);
        }
        if (age > grove.length() + 200) {
            return;
        }
        boolean blindTick = age % 20 == 0;
        for (LivingEntity body : bodies) {
            if (cast.exempts(body.getId())) {
                continue;
            }
            BlockState under = level.getBlockState(body.blockPosition().below());
            BlockState at = level.getBlockState(body.blockPosition());
            if (rooted(under) || rooted(at)) {
                body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ROOT_TICKS, 6, false, false, true));
                if (!(body instanceof ServerPlayer)) {
                    Vec3 v = body.getDeltaMovement();
                    body.setDeltaMovement(0.0D, Math.min(0.0D, v.y), 0.0D);
                }
            }
            if (blindTick && grove.underCrown(body.getX() - cast.getX(), body.getZ() - cast.getZ(), age) && leavesOver(level, body)) {
                body.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS, 0, false, false, true));
            }
        }
    }

    private static boolean rooted(BlockState state) {
        return state.is(Blocks.MUDDY_MANGROVE_ROOTS) || state.is(Blocks.MANGROVE_ROOTS);
    }

    private static boolean leavesOver(ServerLevel level, LivingEntity body) {
        BlockPos.MutableBlockPos at = BlockPos.containing(body.getEyePosition()).mutable();
        for (int i = 0; i < LEAF_SCAN; i++) {
            at.move(0, 1, 0);
            if (level.getBlockState(at).is(BlockTags.LEAVES)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public PrimordialTerrain.Custom custom() {
        if (lift != null) {
            return lift.custom();
        }
        return grove != null ? GenesisLaw::groveBlock : GenesisLaw::mountainBlock;
    }

    /** The mountain's rock, its regrowth and the sweeping of what stood over it. */
    private static BlockState mountainBlock(ServerLevel level, BlockPos pos, BlockState standing, int code) {
        return switch (code) {
            case GenesisShape.GRASS, GenesisShape.MOSS, GenesisShape.DIRT -> standing.isAir() || !standing.getFluidState().isEmpty()
                    ? null : regrowth(code);
            case GenesisShape.PLANT, GenesisShape.FLOWER -> standing.isAir() && level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)
                    ? plant(code, pos) : null;
            case GenesisShape.CUT -> standing.isAir() ? null : Blocks.AIR.defaultBlockState();
            case GenesisShape.CLEAR -> standing.is(BlockTags.LOGS) || standing.is(BlockTags.LEAVES)
                    || standing.canBeReplaced() && standing.getFluidState().isEmpty() && !standing.isAir()
                    ? Blocks.AIR.defaultBlockState() : null;
            default -> {
                BlockState rock = rock(code);
                yield standing.is(rock.getBlock()) ? null : rock;
            }
        };
    }

    private static BlockState rock(int code) {
        return (switch (code) {
            case GenesisShape.COBBLED_DEEPSLATE -> Blocks.COBBLED_DEEPSLATE;
            case GenesisShape.TUFF -> Blocks.TUFF;
            case GenesisShape.ANDESITE -> Blocks.ANDESITE;
            case GenesisShape.STONE -> Blocks.STONE;
            case GenesisShape.CALCITE -> Blocks.CALCITE;
            case GenesisShape.SNOW -> Blocks.SNOW_BLOCK;
            case GenesisShape.BASALT -> Blocks.BASALT;
            case GenesisShape.OBSIDIAN -> Blocks.OBSIDIAN;
            case GenesisShape.BLACKSTONE -> Blocks.BLACKSTONE;
            default -> Blocks.DEEPSLATE;
        }).defaultBlockState();
    }

    private static BlockState regrowth(int code) {
        return (code == GenesisShape.MOSS ? Blocks.MOSS_BLOCK : code == GenesisShape.DIRT ? Blocks.DIRT : Blocks.GRASS_BLOCK)
                .defaultBlockState();
    }

    private static BlockState plant(int code, BlockPos pos) {
        int roll = Math.floorMod(pos.getX() * 734287 ^ pos.getZ() * 912931, 6);
        if (code == GenesisShape.PLANT) {
            return (roll == 0 ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState();
        }
        return (switch (roll) {
            case 0 -> Blocks.POPPY;
            case 1 -> Blocks.DANDELION;
            case 2 -> Blocks.AZURE_BLUET;
            case 3 -> Blocks.OXEYE_DAISY;
            case 4 -> Blocks.CORNFLOWER;
            default -> Blocks.ALLIUM;
        }).defaultBlockState();
    }

    /** The grove's wood, its leaves (kept, so they never decay) and its roots. */
    private static BlockState groveBlock(ServerLevel level, BlockPos pos, BlockState standing, int code) {
        boolean open = standing.isAir() || standing.canBeReplaced() && standing.getFluidState().isEmpty();
        return switch (code) {
            case GenesisGrove.TRUNK, GenesisGrove.BRANCH -> standing.is(Blocks.DARK_OAK_WOOD) ? null : Blocks.DARK_OAK_WOOD.defaultBlockState();
            case GenesisGrove.GIANT_WOOD -> standing.is(Blocks.MANGROVE_WOOD) ? null : Blocks.MANGROVE_WOOD.defaultBlockState();
            case GenesisGrove.LEAVES, GenesisGrove.BLOSSOM -> open ? leaves(code, pos) : null;
            case GenesisGrove.ROOT -> open ? Blocks.MANGROVE_ROOTS.defaultBlockState() : null;
            default -> standing.isAir() || standing.canBeReplaced() || !standing.getFluidState().isEmpty() || standing.is(BlockTags.LOGS)
                    ? null : Blocks.MUDDY_MANGROVE_ROOTS.defaultBlockState();
        };
    }

    private static BlockState leaves(int code, BlockPos pos) {
        BlockState leaves = code == GenesisGrove.BLOSSOM ? Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState()
                : (Math.floorMod(pos.getX() * 31 + pos.getY() * 17 + pos.getZ() * 13, 3) == 0 ? Blocks.AZALEA_LEAVES : Blocks.DARK_OAK_LEAVES)
                        .defaultBlockState();
        return leaves.setValue(LeavesBlock.PERSISTENT, true);
    }

    @Override
    public Supplier<PrimordialEdits> planner(ServerLevel level) {
        int cap = cap();
        if (lift != null) {
            MovingGround.Heights read = lift.heights();
            int x0 = lift.ox();
            int y0 = lift.oy();
            int z0 = lift.oz();
            return () -> islands.plan(read, x0, y0, z0, cap);
        }
        MovingGround.Heights ground = heights(bases);
        if (grove != null) {
            int x0 = ox;
            int z0 = oz;
            return () -> grove.plan(ground, x0, z0, cap);
        }
        MovingGround.Heights surface = heights(surfaces);
        int x0 = ox;
        int y0 = oy;
        int z0 = oz;
        if (field) {
            if (needles == null) {
                needles = layOut(List.of());
            }
            GenesisNeedles laid = needles;
            return () -> laid.plan(ground, surface, x0, y0, z0, cap);
        }
        return () -> mountain.plan(ground, surface, x0, y0, z0, cap);
    }

    /** One of the captured arrays as heights; outside the capture, the aim's height. Safe off-thread. */
    private MovingGround.Heights heights(int[] values) {
        int r = reach;
        int n = size;
        int x0 = ox;
        int y0 = oy;
        int z0 = oz;
        return (x, z) -> {
            int dx = x - x0;
            int dz = z - z0;
            return Math.abs(dx) > r || Math.abs(dz) > r ? y0 : values[(dx + r) * n + dz + r];
        };
    }

    @Override
    public boolean finishes(int payload, int age) {
        return lift != null && lift.finishes(payload, age);
    }

    @Override
    public int cap() {
        return islands != null ? 1_500_000 : grove != null ? 700_000 : field ? 1_200_000 : 2_500_000;
    }
}

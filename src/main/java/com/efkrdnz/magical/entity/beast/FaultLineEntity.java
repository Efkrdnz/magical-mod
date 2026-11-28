package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.bear.IroncladRules;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.physics.SpellNature;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * The Ironclad Bear's Fault Line: the ground split from where it slammed toward its quarry and on
 * past it, a front running {@link IroncladRules#FAULT_SPEED} blocks a tick with the ground's own
 * stone thrust up in spikes behind it ({@code FaultLineRenderer}). It edits no block. A body on the
 * ground within {@link IroncladRules#FAULT_WIDTH} of the line is struck once as the front passes it
 * and thrown up; a body in the air is clear. A {@code burst} line - the Ancient's - ends in an
 * eruption that strikes everything round its end. Never saved.
 */
public class FaultLineEntity extends Entity implements BeastSpell {
    private static final EntityDataAccessor<Vector3f> DIR = SynchedEntityData.defineId(FaultLineEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(FaultLineEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(FaultLineEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> BLOCK = SynchedEntityData.defineId(FaultLineEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(FaultLineEntity.class, EntityDataSerializers.BOOLEAN);

    private Entity beast;
    private float damage;
    private float burstDamage;
    private final Set<Integer> struck = new HashSet<>();
    private int age;

    public FaultLineEntity(EntityType<? extends FaultLineEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Splits the ground from {@code from} along {@code dir} (flattened) for {@code length} blocks. */
    public static FaultLineEntity split(ServerLevel level, Entity beast, Vec3 from, Vec3 dir, double length, double size,
                                        float damage, float burstDamage) {
        FaultLineEntity line = new FaultLineEntity(MagicalEntities.FAULT_LINE.get(), level);
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        flat = flat.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : flat.normalize();
        line.setPos(from.x, from.y, from.z);
        line.beast = beast;
        line.damage = damage;
        line.burstDamage = burstDamage;
        line.entityData.set(DIR, flat.toVector3f());
        line.entityData.set(LENGTH, (float) length);
        line.entityData.set(SIZE, (float) size);
        line.entityData.set(BURST, burstDamage > 0);
        BlockPos below = BlockPos.containing(from.x, from.y - 0.5, from.z);
        BlockState ground = level.getBlockState(below);
        if (ground.isAir() || ground.getRenderShape() != RenderShape.MODEL) {
            ground = Blocks.STONE.defaultBlockState();
        }
        line.entityData.set(BLOCK, Block.getId(ground));
        level.addFreshEntity(line);
        return line;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DIR, new Vector3f(0, 0, 1));
        builder.define(LENGTH, 10.0F);
        builder.define(SIZE, 1.0F);
        builder.define(BLOCK, 1);
        builder.define(BURST, false);
    }

    public Vec3 dir() {
        return new Vec3(entityData.get(DIR));
    }

    public float length() {
        return entityData.get(LENGTH);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public BlockState block() {
        return Block.stateById(entityData.get(BLOCK));
    }

    public boolean bursts() {
        return entityData.get(BURST);
    }

    public int age() {
        return age;
    }

    /** Where the front is, in blocks from the start, at a moment of the line's life. */
    public double front(double ticks) {
        return Math.min(length(), Math.max(0.0, ticks) * IroncladRules.FAULT_SPEED);
    }

    /**
     * The top of the ground at a column near {@code nearY}: the first solid top face from a couple
     * of blocks above down to six below. Both sides ask it, so the spikes stand on what the server
     * strikes on; the line follows the ground over a step or a dip.
     */
    public static double groundY(BlockGetter level, double x, double z, double nearY) {
        BlockPos start = BlockPos.containing(x, nearY + 2, z);
        for (int dy = 0; dy < 9; dy++) {
            BlockPos below = start.below(dy + 1);
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                    && level.getBlockState(below.above()).getCollisionShape(level, below.above()).isEmpty()) {
                return below.getY() + 1.0;
            }
        }
        return nearY;
    }

    @Override
    public int beastNatures() {
        return SpellNature.mask(SpellNature.GROUNDED, SpellNature.KINETIC);
    }

    private int life() {
        return IroncladRules.faultTicks(length()) + 3 + IroncladRules.FAULT_HOLD + IroncladRules.FAULT_SINK;
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (age > life()) {
            if (!level().isClientSide()) {
                discard();
            }
            return;
        }
        if (level().isClientSide()) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        int run = IroncladRules.faultTicks(length());
        if (age <= run) {
            strike(level, front(age - 1), front(age));
        }
        if (age == run && bursts()) {
            burst(level);
        }
    }

    private void strike(ServerLevel level, double from, double to) {
        Vec3 dir = dir();
        Vec3 start = position();
        double width = IroncladRules.FAULT_WIDTH * Math.sqrt(size());
        Vec3 a = start.add(dir.scale(from));
        Vec3 b = start.add(dir.scale(to));
        double y = groundY(level, b.x, b.z, getY());
        AABB box = new AABB(a, b).inflate(width + 1.0, 3.0, width + 1.0);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, e -> FloorBeasts.mayHurt(beast, e))) {
            if (struck.contains(body.getId())) {
                continue;
            }
            Vec3 to0 = body.position().subtract(start);
            double along = to0.x * dir.x + to0.z * dir.z;
            double across = Math.abs(to0.x * dir.z - to0.z * dir.x);
            if (along < from - body.getBbWidth() * 0.5 || along > to + body.getBbWidth() * 0.5
                    || across > width + body.getBbWidth() * 0.5) {
                continue;
            }
            if (body.getY() - y > IroncladRules.RING_CLEARANCE || body.getY() < y - 1.5) {
                continue;
            }
            struck.add(body.getId());
            body.invulnerableTime = 0;
            DamageSource source = beast instanceof LivingEntity living ? level.damageSources().mobAttack(living) : level.damageSources().generic();
            MagicDamageService.hurt(body, source, damage);
            body.push(dir.x * 0.2, IroncladRules.FAULT_LIFT, dir.z * 0.2);
            body.hurtMarked = true;
        }
        BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, block());
        level.sendParticles(crumb, b.x, y + 0.2, b.z, 10, width * 0.5, 0.3, width * 0.5, 0.25);
        if (age % 3 == 0) {
            level.playSound(null, b.x, y, b.z, SoundEvents.DRIPSTONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.2F, 0.5F);
        }
    }

    private void burst(ServerLevel level) {
        Vec3 end = position().add(dir().scale(length()));
        double y = groundY(level, end.x, end.z, getY());
        double r = IroncladRules.FAULT_BURST_RADIUS * Math.sqrt(size());
        AABB box = new AABB(end.x - r, y - 1, end.z - r, end.x + r, y + 3, end.z + r);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, e -> FloorBeasts.mayHurt(beast, e))) {
            double dx = body.getX() - end.x;
            double dz = body.getZ() - end.z;
            if (dx * dx + dz * dz > (r + body.getBbWidth() * 0.5) * (r + body.getBbWidth() * 0.5)) {
                continue;
            }
            body.invulnerableTime = 0;
            DamageSource source = beast instanceof LivingEntity living ? level.damageSources().mobAttack(living) : level.damageSources().generic();
            MagicDamageService.hurt(body, source, burstDamage);
            body.push(0, IroncladRules.FAULT_LIFT * 1.3, 0);
            body.hurtMarked = true;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block()), end.x, y + 0.5, end.z, 80, r * 0.4, 0.6, r * 0.4, 0.4);
        level.sendParticles(ParticleTypes.EXPLOSION, end.x, y + 0.5, end.z, 2, r * 0.3, 0.2, r * 0.3, 0);
        level.playSound(null, end.x, y, end.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6F, 0.6F);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double r = length() + 32;
        return distance < r * r;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

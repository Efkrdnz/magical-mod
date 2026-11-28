package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.bear.IroncladRules;
import com.efkrdnz.magical.magic.physics.SpellNature;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * The Ironclad Bear's ring of stone: from the Elder a slam throws one out across the ground, chunks
 * of what it landed on hopping along its front. It edits no block. A body on the ground the front
 * passes is struck and thrown up; a body in the air is jumped clear of it. A <b>charged</b> ring is
 * the Ancient's: what its back kept, given back on the same front, amber, and magic.
 */
public class StoneRingEntity extends Entity implements BeastSpell {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(StoneRingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> BLOCK = SynchedEntityData.defineId(StoneRingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CHARGED = SynchedEntityData.defineId(StoneRingEntity.class, EntityDataSerializers.BOOLEAN);

    /** Amber, the colour of the plates' cracks. */
    public static final int AMBER = 0xFFB040;

    private Entity beast;
    private float damage;
    private float charge;
    private final Set<Integer> struck = new HashSet<>();
    private int age;

    public StoneRingEntity(EntityType<? extends StoneRingEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Throws a ring out from {@code centre} on the ground; {@code charge} is the stored magic it gives back. */
    public static StoneRingEntity throwRing(ServerLevel level, Entity beast, Vec3 centre, double radius, float damage, float charge) {
        StoneRingEntity ring = new StoneRingEntity(MagicalEntities.STONE_RING.get(), level);
        ring.setPos(centre.x, centre.y, centre.z);
        ring.beast = beast;
        ring.damage = damage;
        ring.charge = charge;
        ring.entityData.set(RADIUS, (float) radius);
        ring.entityData.set(CHARGED, charge > 0);
        BlockPos below = BlockPos.containing(centre.x, centre.y - 0.5, centre.z);
        BlockState ground = level.getBlockState(below);
        if (ground.isAir() || ground.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) {
            ground = Blocks.STONE.defaultBlockState();
        }
        ring.entityData.set(BLOCK, Block.getId(ground));
        level.addFreshEntity(ring);
        return ring;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 6.0F);
        builder.define(BLOCK, 1);
        builder.define(CHARGED, false);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public BlockState block() {
        return Block.stateById(entityData.get(BLOCK));
    }

    public boolean charged() {
        return entityData.get(CHARGED);
    }

    public int age() {
        return age;
    }

    /** Where the front is, in blocks from the centre, at a moment of the ring's life (eased out). */
    public static double front(double radius, double ticks) {
        double t = Mth.clamp(ticks / IroncladRules.RING_TICKS, 0.0, 1.0);
        return radius * (1.0 - (1.0 - t) * (1.0 - t));
    }

    @Override
    public int beastNatures() {
        return SpellNature.mask(SpellNature.GROUNDED, SpellNature.KINETIC);
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (age > IroncladRules.RING_TICKS + 6) {
            if (!level().isClientSide()) {
                discard();
            }
            return;
        }
        if (level().isClientSide()) {
            dust();
            return;
        }
        if (age <= IroncladRules.RING_TICKS) {
            strike((ServerLevel) level());
        }
    }

    private void strike(ServerLevel level) {
        double r = radius();
        double outer = front(r, age);
        double inner = Math.max(0.0, outer - IroncladRules.RING_BAND);
        Vec3 c = position();
        AABB box = new AABB(c.x - outer - 1, c.y - 1.5, c.z - outer - 1, c.x + outer + 1, c.y + 3, c.z + outer + 1);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, e -> FloorBeasts.mayHurt(beast, e))) {
            if (struck.contains(body.getId())) {
                continue;
            }
            double dx = body.getX() - c.x;
            double dz = body.getZ() - c.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < inner || d > outer + body.getBbWidth() * 0.5) {
                continue;
            }
            // The ring runs on the ground: a body off it by more than a jump is clear.
            if (body.getY() - c.y > IroncladRules.RING_CLEARANCE || body.getY() < c.y - 1.5) {
                continue;
            }
            struck.add(body.getId());
            body.invulnerableTime = 0;
            DamageSource source = beast instanceof LivingEntity living
                    ? level.damageSources().mobAttack(living) : level.damageSources().generic();
            com.efkrdnz.magical.magic.MagicDamageService.hurt(body, source, damage);
            if (charge > 0 && body.isAlive()) {
                body.invulnerableTime = 0;
                com.efkrdnz.magical.magic.MagicDamageService.hurt(body, level.damageSources().indirectMagic(this, beast), charge);
            }
            Vec3 out = d < 1.0E-3 ? new Vec3(0, 0, 0) : new Vec3(dx / d, 0, dz / d);
            body.push(out.x * 0.5, 0.55, out.z * 0.5);
            body.hurtMarked = true;
        }
        if (age % 2 == 0) {
            BlockParticleOption crumb = new BlockParticleOption(ParticleTypes.BLOCK, block());
            int n = Math.max(6, (int) (outer * 3));
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                level.sendParticles(crumb, c.x + Math.cos(a) * outer, c.y + 0.1, c.z + Math.sin(a) * outer,
                        2, 0.2, 0.1, 0.2, 0.15);
            }
        }
    }

    /** A charged ring sheds amber motes along its front, so what it gives back is seen coming. */
    private void dust() {
        if (!charged() || age > IroncladRules.RING_TICKS) {
            return;
        }
        double outer = front(radius(), age);
        DustParticleOptions amber = new DustParticleOptions(AMBER, 1.6F);
        int n = Math.max(8, (int) (outer * 2.5));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * (i + random.nextDouble()) / n;
            level().addParticle(amber, getX() + Math.cos(a) * outer, getY() + 0.3 + random.nextDouble() * 0.8,
                    getZ() + Math.sin(a) * outer, 0, 0.05, 0);
        }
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
        double r = radius() + 16;
        return distance < r * r * 4;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

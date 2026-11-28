package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.lion.AshmaneRules;
import com.efkrdnz.magical.beast.lion.SunRing;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.Set;

/**
 * The Ashmane Lion's fire on the ground, which is never a block: a {@link Kind#PATCH} where a leap
 * took off or landed, biting what stands in it every {@link AshmaneRules#GROUND_PULSE} ticks, and the
 * Apex's Sun Roar {@link Kind#RING}, closing on the lion with its one gap behind it and burning each
 * body it crosses once. Drawn with fire's own sprites by {@code LionFireRenderer}; never saved.
 */
public class LionFireEntity extends Entity implements BeastSpell {
    /** Appended only: the ordinal is synced. */
    public enum Kind { PATCH, RING }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(LionFireEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(LionFireEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(LionFireEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> GAP_YAW = SynchedEntityData.defineId(LionFireEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> GAP_LEVEL = SynchedEntityData.defineId(LionFireEntity.class, EntityDataSerializers.BYTE);

    private Entity lion;
    private float damage;
    private int burnTicks;
    private int age;
    private final Set<Integer> struck = new HashSet<>();

    public LionFireEntity(EntityType<? extends LionFireEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** A patch of burning ground. */
    public static LionFireEntity patch(ServerLevel level, Entity lion, double x, double y, double z, double radius, float damage) {
        LionFireEntity fire = new LionFireEntity(MagicalEntities.LION_FIRE.get(), level);
        fire.setPos(x, y, z);
        fire.lion = lion;
        fire.damage = damage;
        fire.burnTicks = AshmaneRules.GROUND_BURN;
        fire.entityData.set(KIND, (byte) Kind.PATCH.ordinal());
        fire.entityData.set(RADIUS, (float) radius);
        fire.entityData.set(LIFE, AshmaneRules.GROUND_LIFE);
        level.addFreshEntity(fire);
        return fire;
    }

    /** The Sun Roar's ring, centred on the lion, its gap toward {@code gapYaw}. */
    public static LionFireEntity ring(ServerLevel level, Entity lion, double gapYaw, int maneLevel, float damage) {
        LionFireEntity fire = new LionFireEntity(MagicalEntities.LION_FIRE.get(), level);
        fire.setPos(lion.getX(), lion.getY(), lion.getZ());
        fire.lion = lion;
        fire.damage = damage;
        fire.burnTicks = AshmaneRules.RING_BURN;
        fire.entityData.set(KIND, (byte) Kind.RING.ordinal());
        fire.entityData.set(RADIUS, (float) SunRing.START_RADIUS);
        fire.entityData.set(LIFE, SunRing.CLOSE_TICKS + 10);
        fire.entityData.set(GAP_YAW, (float) gapYaw);
        fire.entityData.set(GAP_LEVEL, (byte) maneLevel);
        level.addFreshEntity(fire);
        return fire;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, (byte) 0);
        builder.define(RADIUS, 1.0F);
        builder.define(LIFE, 1);
        builder.define(GAP_YAW, 0.0F);
        builder.define(GAP_LEVEL, (byte) 3);
    }

    public Kind kind() {
        Kind[] all = Kind.values();
        return all[Math.floorMod(entityData.get(KIND), all.length)];
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float gapYaw() {
        return entityData.get(GAP_YAW);
    }

    public int gapLevel() {
        return entityData.get(GAP_LEVEL);
    }

    public int age() {
        return age;
    }

    @Override
    public int beastNatures() {
        return BeastDamageTypes.FIRE_NATURES;
    }

    /** Whether a body stands in this patch. */
    public boolean holds(Entity body) {
        if (kind() != Kind.PATCH) {
            return false;
        }
        double dx = body.getX() - getX();
        double dz = body.getZ() - getZ();
        double r = radius();
        return dx * dx + dz * dz <= r * r && Math.abs(body.getY() - getY()) < 1.5;
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (age >= life()) {
            if (!level().isClientSide()) {
                discard();
            }
            return;
        }
        if (level().isClientSide()) {
            crackle();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (isInWaterRainOrBubble() && kind() == Kind.PATCH) {
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 10, radius() * 0.4, 0.1, radius() * 0.4, 0.02);
            discard();
            return;
        }
        if (kind() == Kind.PATCH) {
            if (age % AshmaneRules.GROUND_PULSE == 0) {
                double r = radius();
                AABB box = new AABB(getX() - r, getY() - 1, getZ() - r, getX() + r, getY() + 2, getZ() + r);
                for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, this::holds)) {
                    AshmaneLionEntity.burn(level, lion, this, body, damage, burnTicks);
                }
            }
        } else {
            double r = SunRing.radius(age);
            double reach = r + 1.0;
            AABB box = new AABB(getX() - reach, getY() - 2, getZ() - reach, getX() + reach, getY() + 4, getZ() + reach);
            for (LivingEntity body : Bodies.of(level, LivingEntity.class, box)) {
                if (struck.contains(body.getId())) {
                    continue;
                }
                double dx = body.getX() - getX();
                double dz = body.getZ() - getZ();
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r + body.getBbWidth() * 0.5 || d < r - SunRing.BAND || Math.abs(body.getY() - getY()) > 3) {
                    continue;
                }
                if (SunRing.inGap(SunRing.bearing(dx, dz), gapYaw(), gapLevel())) {
                    continue;
                }
                struck.add(body.getId());
                AshmaneLionEntity.burn(level, lion, this, body, damage, burnTicks);
            }
        }
    }

    /** Embers and smoke rising off the fire, so it reads past the sprites' reach. */
    private void crackle() {
        if (kind() == Kind.PATCH) {
            if (random.nextInt(2) == 0) {
                double a = random.nextDouble() * Math.PI * 2;
                double r = Math.sqrt(random.nextDouble()) * radius();
                level().addParticle(random.nextInt(4) == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME,
                        getX() + Math.cos(a) * r, getY() + 0.3, getZ() + Math.sin(a) * r, 0, 0.04, 0);
            }
            return;
        }
        double r = SunRing.radius(age);
        for (int i = 0; i < 6; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double dx = -Math.sin(a) * r;
            double dz = Math.cos(a) * r;
            if (SunRing.inGap(Math.toDegrees(a), gapYaw(), gapLevel())) {
                continue;
            }
            level().addParticle(i == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME,
                    getX() + dx, getY() + 0.5 + random.nextDouble() * 1.5, getZ() + dz, 0, 0.06, 0);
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
        return distance < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

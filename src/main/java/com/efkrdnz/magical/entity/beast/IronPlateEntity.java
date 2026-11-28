package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.bear.IroncladRules;
import com.efkrdnz.magical.beast.bear.PlateArmour;
import com.efkrdnz.magical.magic.physics.SpellNature;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * One of the Apex Ironclad's plates off its body: thrown at its quarry and called home through it,
 * or dropped round the landing of an Ironfall before the bear comes down. It is drawn as the bear's
 * own plate ({@link #plate()} names which), at the bear's size. It hits what it passes through, once
 * a leg; it never edits a block; it is never saved, and the bear counts it home after
 * {@link IroncladRules#PLATES_AWAY_LIMIT} whatever became of it.
 */
public class IronPlateEntity extends Entity implements BeastSpell {
    /** The plates that leave the body, in the order the model names them. */
    public static final String[] PLATES = {"plate_back_a", "plate_back_b", "plate_back_c", "plate_back_d",
            "plate_rib_left", "plate_rib_right"};
    /** The model's "_left" parts sit on the bear's right (see IroncladBearModel): rib_left guards the right flank. */
    private static final PlateArmour.Zone[] ZONES = {PlateArmour.Zone.BACK, PlateArmour.Zone.BACK,
            PlateArmour.Zone.BACK, PlateArmour.Zone.BACK, PlateArmour.Zone.RIGHT, PlateArmour.Zone.LEFT};

    private static final EntityDataAccessor<Byte> PLATE = SynchedEntityData.defineId(IronPlateEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(IronPlateEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SPINNING = SynchedEntityData.defineId(IronPlateEntity.class, EntityDataSerializers.BOOLEAN);

    private enum Leg { OUT, HANG, HOME }

    private IroncladBearEntity bear;
    private Leg leg = Leg.OUT;
    private int legTick;
    private int outTicks;
    private int hangTicks;
    private Vec3 start = Vec3.ZERO;
    private Vec3 goal = Vec3.ZERO;
    private Vec3 through = Vec3.ZERO;
    private float damage;
    private boolean landed;
    private LivingEntity quarry;
    private final Set<Integer> struck = new HashSet<>();

    public IronPlateEntity(EntityType<? extends IronPlateEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /**
     * Sends a plate out from {@code from} to {@code goal} over {@code outTicks}, to hang {@code
     * hangTicks} there and then come home to the bear through {@code through} (null: straight home).
     */
    public static IronPlateEntity launch(ServerLevel level, IroncladBearEntity bear, int plate, Vec3 from, Vec3 goal,
                                         int outTicks, int hangTicks, float damage, boolean spinning) {
        IronPlateEntity entity = new IronPlateEntity(MagicalEntities.IRON_PLATE.get(), level);
        entity.bear = bear;
        entity.entityData.set(PLATE, (byte) plate);
        entity.entityData.set(SIZE, bear.getScale());
        entity.entityData.set(SPINNING, spinning);
        entity.start = from;
        entity.goal = goal;
        entity.outTicks = Math.max(1, outTicks);
        entity.hangTicks = Math.max(0, hangTicks);
        entity.damage = damage;
        entity.setPos(from.x, from.y, from.z);
        level.addFreshEntity(entity);
        return entity;
    }

    public static PlateArmour.Zone zoneOf(int plate) {
        return ZONES[Math.floorMod(plate, ZONES.length)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PLATE, (byte) 0);
        builder.define(SIZE, 1.0F);
        builder.define(SPINNING, true);
    }

    public int plate() {
        return Math.floorMod(entityData.get(PLATE), PLATES.length);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public boolean spinning() {
        return entityData.get(SPINNING);
    }

    /** The body the plate comes home through: wherever they stand when it is called. */
    public void quarry(LivingEntity body) {
        this.quarry = body;
    }

    @Override
    public int beastNatures() {
        return SpellNature.KINETIC.bit();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (bear == null || bear.isRemoved() || bear.level() != level || tickCount > IroncladRules.PLATES_AWAY_LIMIT) {
            discard();
            return;
        }
        Vec3 before = position();
        int t = ++legTick;
        switch (leg) {
            case OUT -> {
                double f = Math.min(1.0, t / (double) outTicks);
                double eased = 1.0 - (1.0 - f) * (1.0 - f);
                setPos(start.lerp(goal, eased));
                if (f >= 1.0) {
                    land(level);
                    next(Leg.HANG);
                }
            }
            case HANG -> {
                if (t >= hangTicks) {
                    start = position();
                    if (quarry != null && quarry.isAlive() && quarry.level() == level) {
                        through = quarry.position().add(0, quarry.getBbHeight() * 0.5, 0);
                    }
                    next(Leg.HOME);
                    playSound(SoundEvents.CHAIN_PLACE, 1.0F, 0.6F);
                }
            }
            case HOME -> {
                Vec3 home = bear.position().add(0, bear.getBbHeight() * 0.75, 0);
                double f = Math.min(1.0, t / (double) IroncladRules.PLATE_HOME_TICKS);
                double eased = f * f;
                Vec3 p;
                if (through.equals(Vec3.ZERO)) {
                    p = start.lerp(home, eased);
                } else {
                    // A curve from where it hung to the bear that passes through the quarry halfway.
                    Vec3 control = through.scale(2.0).subtract(start.add(home).scale(0.5));
                    double u = 1.0 - eased;
                    p = start.scale(u * u).add(control.scale(2 * u * eased)).add(home.scale(eased * eased));
                }
                setPos(p);
                if (f >= 1.0) {
                    bear.plateHome(plate());
                    discard();
                    return;
                }
            }
        }
        Vec3 motion = position().subtract(before);
        if (motion.lengthSqr() > 1.0E-4) {
            setYRot((float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90.0F);
            if (leg != Leg.HANG) {
                strike(level, before, position());
            }
        }
    }

    private void next(Leg next) {
        leg = next;
        legTick = 0;
        struck.clear();
    }

    /** A plate that falls (the Ironfall's) bites into the ground with a clang when it gets there. */
    private void land(ServerLevel level) {
        if (landed) {
            return;
        }
        landed = true;
        if (!spinning()) {
            level.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 12, 0.4, 0.1, 0.4, 0.3);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.7F, 0.7F);
        }
    }

    private void strike(ServerLevel level, Vec3 from, Vec3 to) {
        double reach = 0.5 + 0.35 * size();
        AABB box = new AABB(from, to).inflate(reach);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, e -> FloorBeasts.mayHurt(bear, e))) {
            if (!struck.add(body.getId())) {
                continue;
            }
            AABB hit = body.getBoundingBox().inflate(reach);
            if (!(hit.contains(from) || hit.contains(to) || hit.clip(from, to).isPresent())) {
                struck.remove(body.getId());
                continue;
            }
            body.invulnerableTime = 0;
            DamageSource source = level.damageSources().mobProjectile(this, bear);
            com.efkrdnz.magical.magic.MagicDamageService.hurt(body, source, damage);
            level.sendParticles(ParticleTypes.CRIT, body.getX(), body.getY() + body.getBbHeight() * 0.5, body.getZ(),
                    10, 0.3, 0.3, 0.3, 0.4);
            level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.5F, 1.4F);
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
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

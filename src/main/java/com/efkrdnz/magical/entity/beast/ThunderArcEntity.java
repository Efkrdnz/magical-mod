package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.wolf.ThunderhornRules;
import com.efkrdnz.magical.magic.service.Bodies;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A run of Thunderhorn lightning hanging in the world, drawn as a jagged line from {@code from} to
 * {@code to} by {@code ThunderArcRenderer}. One entity for four things:
 * <ul>
 * <li>{@link Kind#TRAIL}: the path a wolf ran or stepped (from the Elder). It stays live, hurts what
 * touches it every {@link #PULSE} ticks, and is what the Apex's Overcharge detonates.</li>
 * <li>{@link Kind#ARC}: the flash between two wolves of a pack; hurts what stands between once.</li>
 * <li>{@link Kind#CHAIN}: the jump from one body to the next; harmless, the hit is the chain's.</li>
 * <li>{@link Kind#GROUND}: struck ground left charged (from the Elder): a disc of {@code radius}
 * about {@code from} that hurts what stands in it.</li>
 * <li>{@link Kind#STREAK}: where a wolf crossed at lightning speed; bright, quick to fade, harmless,
 * and not a trail the Overcharge can detonate.</li>
 * <li>{@link Kind#LANCE}: a leg of a wolf that is its own lightning (the Bolt Lance, Skyfall), as
 * thick as the wolf ({@code radius} carries its height), a ball of it at the far end while it is
 * new; harmless, the hit is the wolf's.</li>
 * </ul>
 * Never saved: lightning does not outlive a reload.
 */
public class ThunderArcEntity extends Entity implements BeastSpell {
    /** Appended only: the ordinal is synced. */
    public enum Kind { TRAIL, ARC, CHAIN, GROUND, STREAK, LANCE }

    /** Ticks between the hurts of a lingering trail or charged ground. */
    public static final int PULSE = 10;

    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(ThunderArcEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TO = SynchedEntityData.defineId(ThunderArcEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(ThunderArcEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(ThunderArcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(ThunderArcEntity.class, EntityDataSerializers.FLOAT);

    private Entity beast;
    private float pulseDamage;
    private int age;

    public ThunderArcEntity(EntityType<? extends ThunderArcEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Hangs a run of lightning; {@code pulseDamage} is what a trail or charged ground does each pulse. */
    public static ThunderArcEntity spawn(ServerLevel level, Entity beast, Kind kind, Vec3 from, Vec3 to, int life,
                                         float radius, float pulseDamage) {
        ThunderArcEntity arc = new ThunderArcEntity(com.efkrdnz.magical.registry.MagicalEntities.THUNDER_ARC.get(), level);
        arc.beast = beast;
        arc.pulseDamage = pulseDamage;
        arc.setPos(from);
        arc.entityData.set(FROM, from.toVector3f());
        arc.entityData.set(TO, to.toVector3f());
        arc.entityData.set(KIND, (byte) kind.ordinal());
        arc.entityData.set(LIFE, Math.max(1, life));
        arc.entityData.set(RADIUS, radius);
        level.addFreshEntity(arc);
        return arc;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FROM, new Vector3f());
        builder.define(TO, new Vector3f());
        builder.define(KIND, (byte) 0);
        builder.define(LIFE, 1);
        builder.define(RADIUS, 0.0F);
    }

    public Vec3 from() {
        return new Vec3(entityData.get(FROM));
    }

    public Vec3 to() {
        return new Vec3(entityData.get(TO));
    }

    public Kind kind() {
        Kind[] all = Kind.values();
        return all[Math.floorMod(entityData.get(KIND), all.length)];
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public int age() {
        return age;
    }

    /** True while this run belongs to that beast: the Overcharge detonates only its own. */
    public boolean belongsTo(Entity owner) {
        return beast != null && beast == owner;
    }

    @Override
    public int beastNatures() {
        return BeastDamageTypes.LIGHTNING_NATURES;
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
        Kind kind = kind();
        if ((kind == Kind.TRAIL || kind == Kind.GROUND) && age % PULSE == 0 && pulseDamage > 0) {
            ServerLevel server = (ServerLevel) level();
            for (LivingEntity body : touching(kind == Kind.GROUND ? 0.0 : ThunderhornRules.ARC_WIDTH)) {
                ThunderhornWolfEntity.zap(server, beast, this, body, pulseDamage, false);
            }
        }
    }

    /** Bodies on this run: within {@code width} of the line, or standing in the disc. */
    public List<LivingEntity> touching(double width) {
        Vec3 a = from();
        Vec3 b = to();
        if (kind() == Kind.GROUND) {
            double r = radius();
            AABB box = new AABB(a.x - r, a.y - 0.5, a.z - r, a.x + r, a.y + 2.5, a.z + r);
            List<LivingEntity> out = new ArrayList<>();
            for (LivingEntity body : Bodies.of(level(), LivingEntity.class, box, e -> FloorBeasts.mayHurt(beast, e))) {
                double dx = body.getX() - a.x;
                double dz = body.getZ() - a.z;
                if (dx * dx + dz * dz <= r * r && body.onGround()) {
                    out.add(body);
                }
            }
            return out;
        }
        AABB box = new AABB(a, b).inflate(width + 1.0);
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity body : Bodies.of(level(), LivingEntity.class, box, e -> FloorBeasts.mayHurt(beast, e))) {
            AABB hit = body.getBoundingBox().inflate(width);
            if (hit.contains(a) || hit.clip(a, b).isPresent() || hit.contains(b)) {
                out.add(body);
            }
        }
        return out;
    }

    /** The Apex's Overcharge: the whole run goes off at once, and is spent. */
    public void detonate(float damage) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        for (LivingEntity body : touching(1.5)) {
            ThunderhornWolfEntity.zap(server, beast, this, body, damage, true);
        }
        Vec3 a = from();
        Vec3 b = to();
        int steps = Math.max(2, (int) Math.ceil(a.distanceTo(b) / 1.2));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, i / (double) steps);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 8, 0.4, 0.4, 0.4, 0.4);
            server.sendParticles(ParticleTypes.FLASH, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        server.playSound(null, a.x, a.y, a.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 2.0F, 1.2F);
        discard();
    }

    /** A spark or two now and then along the run, so a live trail reads as live. */
    private void crackle() {
        if (random.nextInt(kind() == Kind.GROUND ? 2 : 3) != 0) {
            return;
        }
        Vec3 p;
        if (kind() == Kind.GROUND) {
            double angle = random.nextDouble() * Math.PI * 2;
            double r = Math.sqrt(random.nextDouble()) * radius();
            p = from().add(Math.cos(angle) * r, 0.05, Math.sin(angle) * r);
        } else {
            p = from().lerp(to(), random.nextDouble());
        }
        level().addParticle(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z,
                (random.nextDouble() - 0.5) * 0.3, random.nextDouble() * 0.2, (random.nextDouble() - 0.5) * 0.3);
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

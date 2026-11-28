package com.efkrdnz.magical.entity.beast;

import com.efkrdnz.magical.beast.owl.RimeplumeRules;
import com.efkrdnz.magical.magic.MagicDamageService;
import com.efkrdnz.magical.magic.physics.SpellNature;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.registry.MagicalEntities;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Ice thrust up out of the ground by the Rimeplume Owl, drawn by {@code IceSpikesRenderer} and never
 * a block. Two shapes:
 * <ul>
 * <li>{@link Kind#RING}: Frostfall's nova, a front running out to {@code radius} over {@link
 * RimeplumeRules#NOVA_FRONT} ticks, spikes leaning out from the middle; a grounded body the front
 * passes is struck once, chilled and thrown back.</li>
 * <li>{@link Kind#ARC}: what the Glacial Gaze leaves behind it, spikes on the ground along an arc
 * of {@code radius} round where the owl stood, from {@code angleFrom} by {@code arc} degrees, each
 * rising as the beam passes over it. Only the beam hurts; the ice is what it leaves.</li>
 * </ul>
 * Never saved.
 */
public class IceSpikesEntity extends Entity implements BeastSpell {
    /** Appended only: the ordinal is synced. */
    public enum Kind { RING, ARC }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(IceSpikesEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(IceSpikesEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(IceSpikesEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ANGLE_FROM = SynchedEntityData.defineId(IceSpikesEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ARC = SynchedEntityData.defineId(IceSpikesEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SWEEP = SynchedEntityData.defineId(IceSpikesEntity.class, EntityDataSerializers.INT);

    private Entity beast;
    private float damage;
    private double chill;
    private final Set<Integer> struck = new HashSet<>();
    private int age;
    /** Client only: where the renderer worked out the spikes stand (it is the renderer's, held here so it is worked out once). */
    public Object clientSpikes;

    public IceSpikesEntity(EntityType<? extends IceSpikesEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** A nova of ice running out to {@code radius} round {@code centre}, striking what it passes. */
    public static IceSpikesEntity ring(ServerLevel level, Entity beast, Vec3 centre, double radius, double size, float damage, double chill) {
        IceSpikesEntity spikes = create(level, beast, centre, Kind.RING, radius, size);
        spikes.damage = damage;
        spikes.chill = chill;
        level.addFreshEntity(spikes);
        return spikes;
    }

    /** Ice rising along an arc round {@code centre} as a beam sweeps it, {@code sweep} ticks from end to end. */
    public static IceSpikesEntity arc(ServerLevel level, Entity beast, Vec3 centre, double radius, double size,
                                      double angleFrom, double arc, int sweep) {
        IceSpikesEntity spikes = create(level, beast, centre, Kind.ARC, radius, size);
        spikes.entityData.set(ANGLE_FROM, (float) angleFrom);
        spikes.entityData.set(ARC, (float) arc);
        spikes.entityData.set(SWEEP, Math.max(1, sweep));
        level.addFreshEntity(spikes);
        return spikes;
    }

    private static IceSpikesEntity create(ServerLevel level, Entity beast, Vec3 centre, Kind kind, double radius, double size) {
        IceSpikesEntity spikes = new IceSpikesEntity(MagicalEntities.ICE_SPIKES.get(), level);
        spikes.setPos(centre.x, centre.y, centre.z);
        spikes.beast = beast;
        spikes.entityData.set(KIND, (byte) kind.ordinal());
        spikes.entityData.set(RADIUS, (float) radius);
        spikes.entityData.set(SIZE, (float) size);
        return spikes;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, (byte) 0);
        builder.define(RADIUS, 6.0F);
        builder.define(SIZE, 1.0F);
        builder.define(ANGLE_FROM, 0.0F);
        builder.define(ARC, 0.0F);
        builder.define(SWEEP, 1);
    }

    public Kind kind() {
        Kind[] all = Kind.values();
        return all[Math.floorMod(entityData.get(KIND), all.length)];
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public float angleFrom() {
        return entityData.get(ANGLE_FROM);
    }

    public float arc() {
        return entityData.get(ARC);
    }

    public int sweep() {
        return entityData.get(SWEEP);
    }

    public int age() {
        return age;
    }

    /** Ticks the ice takes to be reached end to end. */
    public int reachTicks() {
        return kind() == Kind.RING ? RimeplumeRules.NOVA_FRONT : sweep();
    }

    @Override
    public int beastNatures() {
        return SpellNature.COLD.bit();
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (age > reachTicks() + 2 + RimeplumeRules.SPIKE_HOLD + RimeplumeRules.SPIKE_SINK) {
            if (!level().isClientSide()) {
                discard();
            }
            return;
        }
        if (!(level() instanceof ServerLevel level) || kind() != Kind.RING || age > RimeplumeRules.NOVA_FRONT) {
            return;
        }
        double r = radius();
        double outer = RimeplumeRules.novaFront(r, age);
        double inner = Math.max(0.0, RimeplumeRules.novaFront(r, age - 1) - 0.6);
        Vec3 c = position();
        AABB box = new AABB(c.x - outer - 1, c.y - 1.5, c.z - outer - 1, c.x + outer + 1, c.y + 3, c.z + outer + 1);
        for (LivingEntity body : Bodies.of(level, LivingEntity.class, box, e -> FloorBeasts.mayHurt(beast, e))) {
            if (struck.contains(body.getId())) {
                continue;
            }
            double dx = body.getX() - c.x;
            double dz = body.getZ() - c.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < inner - body.getBbWidth() * 0.5 || d > outer + body.getBbWidth() * 0.5
                    || body.getY() - c.y > 1.5 || body.getY() < c.y - 1.5) {
                continue;
            }
            struck.add(body.getId());
            body.invulnerableTime = 0;
            DamageSource source = beast instanceof LivingEntity living ? BeastDamageTypes.frost(level, this, living) : level.damageSources().freeze();
            MagicDamageService.hurt(body, source, damage);
            if (beast instanceof RimeplumeOwlEntity owl) {
                owl.addChill(body, chill);
            }
            Vec3 out = d < 1.0E-3 ? Vec3.ZERO : new Vec3(dx / d, 0, dz / d);
            body.push(out.x * 0.7, 0.5, out.z * 0.7);
            body.hurtMarked = true;
        }
        BlockParticleOption ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
        int n = Math.max(8, (int) (outer * 3));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            level.sendParticles(ice, c.x + Math.cos(a) * outer, c.y + 0.2, c.z + Math.sin(a) * outer, 2, 0.2, 0.2, 0.2, 0.15);
        }
        if (age == 1) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.POWDER_SNOW_BREAK, SoundSource.HOSTILE, 2.5F, 0.6F);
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
        double r = radius() + 48;
        return distance < r * r;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

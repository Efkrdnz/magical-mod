package com.efkrdnz.magical.entity.beast;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * One of an Ashmane Lion's beams, as the clients see it: a line from the lion's mouth to a tip,
 * drawn by {@code LionBeamRenderer}. The lion's own action machine owns the aim and the harm and
 * hands this its ends every tick ({@link #aim}); a beam no lion has fed for {@link #ORPHAN_TICKS}
 * puts itself out, so a lion that dies or is pulled off its move mid-beam leaves nothing hanging.
 * Never saved.
 *
 * <ul>
 * <li>{@link Kind#LANCE}: the Sun Lance. {@link Phase#CHARGE} is a thin sighting thread and a sun
 * gathering in the jaws, {@link Phase#FIRE} the beam itself.</li>
 * <li>{@link Kind#RAY}: one of the Corona Rays, zig-zagging from the mouth to a tip that hunts round
 * the quarry; {@link Phase#LOCK} once the point they hunt round is fixed and they run in to it.</li>
 * </ul>
 */
public class LionBeamEntity extends Entity implements BeastSpell {
    /** Appended only: the ordinal is synced. */
    public enum Kind { LANCE, RAY }

    /** Appended only: the ordinal is synced. */
    public enum Phase { CHARGE, FIRE, LOCK }

    public static final int ORPHAN_TICKS = 3;
    /** Nothing a lion does lasts this long; a beam that does is put out whatever feeds it. */
    public static final int MAX_LIFE = 200;

    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(LionBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TIP = SynchedEntityData.defineId(LionBeamEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(LionBeamEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(LionBeamEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(LionBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(LionBeamEntity.class, EntityDataSerializers.FLOAT);
    /** A ray's place among its fellows, so each writhes its own way. */
    private static final EntityDataAccessor<Byte> INDEX = SynchedEntityData.defineId(LionBeamEntity.class, EntityDataSerializers.BYTE);
    /** True while the tip stops on a block: the renderer flares it there. */
    private static final EntityDataAccessor<Boolean> STRUCK = SynchedEntityData.defineId(LionBeamEntity.class, EntityDataSerializers.BOOLEAN);

    private int age;
    private int fed;
    // Client: the ends as last shown, so a frame between two ticks can walk between them.
    private Vec3 lastFrom;
    private Vec3 lastTip;
    private Vec3 shownFrom;
    private Vec3 shownTip;
    private Phase shownPhase;
    private int phaseFrom;

    public LionBeamEntity(EntityType<? extends LionBeamEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static LionBeamEntity spawn(ServerLevel level, Kind kind, int index, Vec3 from, Vec3 tip, float width) {
        LionBeamEntity beam = new LionBeamEntity(MagicalEntities.LION_BEAM.get(), level);
        beam.setPos(from);
        beam.entityData.set(FROM, from.toVector3f());
        beam.entityData.set(TIP, tip.toVector3f());
        beam.entityData.set(KIND, (byte) kind.ordinal());
        beam.entityData.set(INDEX, (byte) index);
        beam.entityData.set(WIDTH, width);
        level.addFreshEntity(beam);
        return beam;
    }

    /** The lion's hand on it, once a tick: where it runs, what it is doing, how charged it is. */
    public void aim(Vec3 from, Vec3 tip, Phase phase, double charge, boolean struck) {
        fed = age;
        setPos(from);
        entityData.set(FROM, from.toVector3f());
        entityData.set(TIP, tip.toVector3f());
        entityData.set(PHASE, (byte) phase.ordinal());
        entityData.set(CHARGE, (float) Math.max(0.0, Math.min(1.0, charge)));
        entityData.set(STRUCK, struck);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FROM, new Vector3f());
        builder.define(TIP, new Vector3f());
        builder.define(KIND, (byte) 0);
        builder.define(PHASE, (byte) 0);
        builder.define(CHARGE, 0.0F);
        builder.define(WIDTH, 0.3F);
        builder.define(INDEX, (byte) 0);
        builder.define(STRUCK, false);
    }

    public Vec3 from() {
        return new Vec3(entityData.get(FROM));
    }

    public Vec3 tip() {
        return new Vec3(entityData.get(TIP));
    }

    public Kind kind() {
        Kind[] all = Kind.values();
        return all[Math.floorMod(entityData.get(KIND), all.length)];
    }

    public Phase phase() {
        Phase[] all = Phase.values();
        return all[Math.floorMod(entityData.get(PHASE), all.length)];
    }

    public float charge() {
        return entityData.get(CHARGE);
    }

    public float width() {
        return entityData.get(WIDTH);
    }

    public int index() {
        return entityData.get(INDEX);
    }

    public boolean struck() {
        return entityData.get(STRUCK);
    }

    public int age() {
        return age;
    }

    /** The mouth end, walked between the last two ticks. */
    public Vec3 fromAt(float partialTick) {
        return shownFrom == null ? from() : lastFrom.lerp(shownFrom, partialTick);
    }

    /** The tip, walked between the last two ticks. */
    public Vec3 tipAt(float partialTick) {
        return shownTip == null ? tip() : lastTip.lerp(shownTip, partialTick);
    }

    /** Client: ticks since the phase this beam is drawn in began, so a beam can flare as it fires. */
    public float phaseTicks(float partialTick) {
        return shownPhase == null ? 0.0F : age - phaseFrom + partialTick;
    }

    /** A beam is long and its box is small: drawn as far as a lion can be seen, not as far as the box says. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0 * 128.0;
    }

    @Override
    public int beastNatures() {
        return BeastDamageTypes.FIRE_NATURES;
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (level().isClientSide()) {
            Vec3 from = from();
            Vec3 tip = tip();
            lastFrom = shownFrom == null ? from : shownFrom;
            lastTip = shownTip == null ? tip : shownTip;
            shownFrom = from;
            shownTip = tip;
            if (phase() != shownPhase) {
                shownPhase = phase();
                phaseFrom = age;
            }
            sparks();
            return;
        }
        if (age - fed > ORPHAN_TICKS || age > MAX_LIFE) {
            discard();
        }
    }

    /** Sparks off a live beam, and a little fire where it ends. */
    private void sparks() {
        Vec3 a = from();
        Vec3 b = tip();
        boolean live = phase() != Phase.CHARGE || kind() == Kind.RAY;
        if (live && random.nextInt(kind() == Kind.LANCE ? 1 : 3) == 0) {
            Vec3 p = a.lerp(b, random.nextDouble());
            level().addParticle(ParticleTypes.SMALL_FLAME, p.x, p.y, p.z,
                    (random.nextDouble() - 0.5) * 0.08, random.nextDouble() * 0.06, (random.nextDouble() - 0.5) * 0.08);
        }
        if (live && struck() && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.FLAME, b.x, b.y, b.z,
                    (random.nextDouble() - 0.5) * 0.2, random.nextDouble() * 0.15, (random.nextDouble() - 0.5) * 0.2);
            if (random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.LARGE_SMOKE, b.x, b.y, b.z, 0, 0.05, 0);
            }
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
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

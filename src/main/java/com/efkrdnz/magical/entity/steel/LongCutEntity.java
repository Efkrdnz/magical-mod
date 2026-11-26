package com.efkrdnz.magical.entity.steel;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.apex.ApexQuake;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.ApexTerrain;
import com.efkrdnz.magical.magic.kinesis.HandBond;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.steel.LongCut;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordLongCut;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Every sword of a wielder of Swordhand in one blade: as it grows in their hands, and as it falls ({@link LongCut}). */
public final class LongCutEntity extends Entity implements CounterableSkillThreat {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(LongCutEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> ARMS = SynchedEntityData.defineId(LongCutEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Long> BEGUN = SynchedEntityData.defineId(LongCutEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(LongCutEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(LongCutEntity.class, EntityDataSerializers.FLOAT);
    /** When it fell and what falls; empty while it grows. */
    private static final EntityDataAccessor<CompoundTag> FALL = SynchedEntityData.defineId(LongCutEntity.class, EntityDataSerializers.COMPOUND_TAG);

    private static final ResourceLocation HELD = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "long_cut");
    private static final double SLOWED = -0.67D;
    private static final double STILL = -0.95D;
    private static final int SCAR_TICKS = 1200;
    private static final int PER_TICK = 220;
    private static final int THROWN = 70;
    /** Ticks past its time it may still be cutting. */
    private static final int LATE = 100;
    private static final int COLOR = 0xD8E2F2;

    private final Set<UUID> hit = new HashSet<>();
    private final Deque<BlockPos> ground = new ArrayDeque<>();
    private CompoundTag read;
    private List<ItemStack> arms = List.of();
    private CompoundTag fell;
    private LongCut cut;
    private float damage;
    private UUID wielder;
    private ApexTerrain terrain;
    private double cutTo;
    private boolean isShut;
    private int thrown;

    public LongCutEntity(EntityType<? extends LongCutEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static LongCutEntity of(ServerPlayer owner, List<ItemStack> swords, float speed, float size) {
        LongCutEntity cut = new LongCutEntity(MagicalEntities.LONG_CUT.get(), owner.serverLevel());
        cut.setPos(owner.position());
        cut.entityData.set(OWNER, owner.getId());
        cut.wielder = owner.getUUID();
        ListTag list = new ListTag();
        swords.forEach(sword -> list.add(sword.save(owner.registryAccess())));
        CompoundTag tag = new CompoundTag();
        tag.put("Arms", list);
        cut.entityData.set(ARMS, tag);
        cut.entityData.set(BEGUN, owner.level().getGameTime());
        cut.entityData.set(SPEED, speed);
        cut.entityData.set(SIZE, (float) Mth.clamp(Math.sqrt(size), 0.7D, 1.35D));
        owner.serverLevel().addFreshEntity(cut);
        return cut;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(ARMS, new CompoundTag());
        builder.define(BEGUN, 0L);
        builder.define(SPEED, 1.0F);
        builder.define(SIZE, 1.0F);
        builder.define(FALL, new CompoundTag());
    }

    // ---- what it is ----

    public int ownerId() {
        return entityData.get(OWNER);
    }

    public List<ItemStack> arms() {
        CompoundTag tag = entityData.get(ARMS);
        if (tag != read) {
            read = tag;
            List<ItemStack> now = new ArrayList<>();
            for (Tag each : tag.getList("Arms", Tag.TAG_COMPOUND)) {
                now.add(ItemStack.parseOptional(registryAccess(), (CompoundTag) each));
            }
            arms = List.copyOf(now);
        }
        return arms;
    }

    /** Ticks it has been in the hands. */
    public double grown(float partial) {
        return Math.max(0.0D, level().getGameTime() + partial - entityData.get(BEGUN));
    }

    public double charge(float partial) {
        LongCut falling = cut();
        return falling != null ? falling.charge() : LongCut.charge(grown(partial) * entityData.get(SPEED));
    }

    public double length(float partial) {
        LongCut falling = cut();
        return falling != null ? falling.length() : LongCut.length(charge(partial), arms().size()) * entityData.get(SIZE);
    }

    /** What is falling, or has; null while it grows. */
    public LongCut cut() {
        CompoundTag tag = entityData.get(FALL);
        if (tag != fell) {
            fell = tag;
            cut = tag.isEmpty() ? null : new LongCut(new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z")),
                    new Vec3(tag.getDouble("WayX"), 0.0D, tag.getDouble("WayZ")), tag.getDouble("Dip"), tag.getDouble("Length"), tag.getDouble("Charge"),
                    tag.getInt("Hangs"));
        }
        return cut;
    }

    /** Ticks since it was let go of. */
    public double falling(float partial) {
        return level().getGameTime() + partial - entityData.get(FALL).getLong("Time");
    }

    /** Ticks since what it fell on was parted, at that point along it; below 0 before. */
    public double parted(float partial) {
        LongCut falling = cut();
        return falling == null ? -1.0D : falling(partial) - falling.lands();
    }

    // ---- let go of ----

    /** It falls as it is, the way its wielder looks. */
    public LongCut fall(ServerPlayer owner, float damage) {
        Vec3 look = owner.getLookAngle();
        LongCut whole = LongCut.of(owner.position(), look, length(0.0F), charge(0.0F));
        Vec3 from = whole.grip(whole.lands());
        double length = TowerGuard.clip(level(), from, from.add(whole.blade(whole.lands()).scale(whole.length()))).distanceTo(from);
        CompoundTag tag = new CompoundTag();
        tag.putLong("Time", level().getGameTime());
        tag.putDouble("X", whole.feet().x);
        tag.putDouble("Y", whole.feet().y);
        tag.putDouble("Z", whole.feet().z);
        tag.putDouble("WayX", whole.way().x);
        tag.putDouble("WayZ", whole.way().z);
        tag.putDouble("Dip", whole.dip());
        tag.putDouble("Length", length);
        tag.putDouble("Charge", whole.charge());
        tag.putInt("Hangs", whole.hangs());
        entityData.set(FALL, tag);
        this.damage = damage;
        terrain = new ApexTerrain((ServerLevel) level(), owner, ApexService.terrainModeFor(owner), LongCut.CAP);
        terrain.perTick(PER_TICK);
        return cut();
    }

    @Override
    public void tick() {
        super.tick();
        LongCut falling = cut();
        Entity owner = level().getEntity(ownerId());
        if (!(level() instanceof ServerLevel level)) {
            if (owner != null && falling == null) {
                setPos(owner.position());
            }
            return;
        }
        if (!(owner instanceof ServerPlayer player) || !player.isAlive()) {
            discard();
            return;
        }
        if (falling == null) {
            setPos(player.position());
            weigh(player, SLOWED);
            return;
        }
        double t = falling(0.0F);
        weigh(player, t < falling.over() ? STILL : 0.0D);
        if (t <= 1.0D && falling.charge() > LongCut.WARNS && hit.isEmpty()) {
            offer(level, player, falling);
        }
        strike(level, player, falling, t);
        if (t >= falling.lands()) {
            part(level, player, falling, t);
        }
        if (t > falling.lands() + LongCut.PARTED + LongCut.LIES && (ground.isEmpty() || t > falling.lands() + LongCut.PARTED + LATE)) {
            discard();
        }
    }

    /** It is heavy, and nobody walks while it falls. */
    private static void weigh(ServerPlayer player, double share) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (share == 0.0D) {
            speed.removeModifier(HELD);
        } else if (!speed.hasModifier(HELD) || speed.getModifier(HELD).amount() != share) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(HELD, share, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    // ---- bodies ----

    private static AABB bounds(LongCut falling) {
        Vec3 far = falling.feet().add(falling.way().scale(falling.length()));
        double tall = falling.length();
        return new AABB(falling.feet(), far).inflate(4.0D).expandTowards(0.0D, tall, 0.0D).expandTowards(0.0D, Math.min(0.0D, falling.line(falling.length()) - falling.feet().y) - 10.0D, 0.0D);
    }

    private void offer(ServerLevel level, ServerPlayer caster, LongCut falling) {
        for (ServerPlayer player : level.players()) {
            Vec3 at = player.getBoundingBox().getCenter();
            if (player != caster && falling.meets(player.getBoundingBox(), 0.0D, falling.lands()) && SkillTargets.isHostile(caster, player)
                    && !KinesisService.spared(caster, player)) {
                MagicCounterService.offerCounter(player, this, at);
            }
        }
    }

    private void strike(ServerLevel level, ServerPlayer caster, LongCut falling, double t) {
        if (t <= falling.hangs() || t > falling.over()) {
            return;
        }
        for (LivingEntity body : KinesisService.enemies(caster, bounds(falling),
                found -> !hit.contains(found.getUUID()) && falling.meets(found.getBoundingBox(), t - 1.0D, t))) {
            hit.add(body.getUUID());
            if (body instanceof ServerPlayer player) {
                MagicCounterService.expirePrompt(player, this);
            }
            SwordLongCut.strike(caster, this, body, arms(), damage * falling.force());
            Vec3 aside = falling.side().scale(falling.across(body.position()) >= 0.0D ? 1.0D : -1.0D);
            SwordLongCut.impel(body, aside.scale(0.5D + 0.9D * falling.charge()).add(0.0D, 0.25D + 0.2D * falling.charge(), 0.0D));
        }
    }

    // ---- the land ----

    private void part(ServerLevel level, ServerPlayer caster, LongCut falling, double t) {
        if (cutTo == 0.0D) {
            float c = (float) falling.charge();
            Vec3 middle = falling.feet().add(falling.way().scale(falling.length() * 0.4D));
            ApexQuake.shake(level, middle, 0.1D + 0.8D * c, 20.0D + falling.length(), 8 + (int) (14 * c));
            level.playSound(null, falling.feet().x, falling.feet().y, falling.feet().z, MagicalSounds.SWORDHAND_SUNDER.get(), SoundSource.PLAYERS,
                    2.0F + 7.0F * c, 1.2F - 0.25F * c);
        }
        if (!isShut && t >= falling.lands() + LongCut.PARTED) {
            isShut = true;
            level.playSound(null, falling.feet().x, falling.feet().y, falling.feet().z, MagicalSounds.SWORDHAND_SHUT.get(), SoundSource.PLAYERS,
                    0.8F + 2.4F * (float) falling.charge(), 1.15F - 0.2F * (float) falling.charge());
        }
        double to = falling.cutTo(t + 1.0D);
        for (LongCut.Column column : falling.columns(cutTo, to)) {
            queue(level, falling, column);
        }
        cutTo = Math.max(to, LongCut.FROM);
        dig(level, falling);
    }

    private void queue(ServerLevel level, LongCut falling, LongCut.Column column) {
        double line = falling.line(column.along());
        int top = Math.min(level.getMaxY(), Mth.floor(line) + LongCut.OVER);
        int bottom = Math.max(level.getMinY(), Mth.floor(line - falling.depth(column.along())));
        if (!level.isLoaded(BlockPos.containing(column.x(), line, column.z()))) {
            return;
        }
        for (int y = top; y >= bottom; y--) {
            BlockPos pos = new BlockPos(column.x(), y, column.z());
            if (mayCut(level, pos, level.getBlockState(pos))) {
                ground.add(pos);
            }
        }
    }

    private static boolean mayCut(ServerLevel level, BlockPos pos, BlockState state) {
        float hardness = state.getDestroySpeed(level, pos);
        return !state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity() && hardness >= 0.0F && hardness <= LongCut.HARDEST;
    }

    private void dig(ServerLevel level, LongCut falling) {
        while (!ground.isEmpty() && terrain != null && terrain.canSpend()) {
            BlockPos pos = ground.poll();
            BlockState state = level.getBlockState(pos);
            if (thrown < THROWN && random.nextInt(14) == 0) {
                FallingBlockEntity block = KinesisService.liftOut(terrain, level, pos, HandBond.RUNG);
                if (block != null) {
                    thrown++;
                    Vec3 aside = falling.side().scale((random.nextBoolean() ? 1.0D : -1.0D) * (0.25D + 0.35D * random.nextDouble()));
                    KinesisService.loose(block, aside.add(falling.way().scale(0.2D * random.nextDouble())).add(0.0D, 0.35D + 0.5D * random.nextDouble(), 0.0D));
                    continue;
                }
            }
            if (terrain.carve(pos) && (pos.asLong() * 31L & 3L) == 0L) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D,
                        7, 0.25D, 0.35D, 0.25D, 0.3D);
            }
        }
    }

    /** It has been taken back or answered, or is not ticked any more. */
    @Override
    public void onRemoval(RemovalReason reason) {
        if (terrain != null) {
            terrain.finish(SCAR_TICKS, null);
            terrain = null;
        }
        // Wherever they are now: in another level it is the same player, with the same weight on them.
        if (level() instanceof ServerLevel level && wielder != null && level.getServer().getPlayerList().getPlayer(wielder) instanceof ServerPlayer player) {
            weigh(player, 0.0D);
        }
        super.onRemoval(reason);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 260.0D * 260.0D;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    // ---- the counter ----

    @Override
    public Entity counterEntity() {
        return this;
    }

    @Override
    public ResourceLocation counterSkillId() {
        return MagicContent.SWORDHAND_LONG_CUT.id();
    }

    @Override
    public MagicAttribute counterAttribute() {
        return MagicContent.SWORDHAND_LONG_CUT.attribute();
    }

    @Override
    public Entity counterOwner() {
        return level() instanceof ServerLevel level ? level.getEntity(ownerId()) : null;
    }

    @Override
    public void onCountered(ServerLevel level, ServerPlayer defender, MagicSkillDefinition counterSkill, Vec3 clashPosition) {
        MagicCounterService.spawnClash(level, clashPosition, COLOR, counterSkill.color());
        discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

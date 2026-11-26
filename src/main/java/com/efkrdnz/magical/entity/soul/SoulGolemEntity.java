package com.efkrdnz.magical.entity.soul;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.magic.service.CasterOwned;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.status.MagicStatus;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ground somebody's hands held, with a soul in it: a figure of whole blocks ({@link GolemPlan}) that fights for who
 * raised it and falls apart when its time, its wielder or its body is gone. Ground that was only lent falls to
 * nothing; what was the wielder's falls as itself, and is the only kind that is saved.
 */
public final class SoulGolemEntity extends PathfinderMob implements CasterOwned {
    private static final EntityDataAccessor<CompoundTag> MADE_OF = SynchedEntityData.defineId(SoulGolemEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> MASTER = SynchedEntityData.defineId(SoulGolemEntity.class, EntityDataSerializers.INT);
    private static final byte SWUNG = 4;
    /** Ticks of a blow, and the one it lands on. */
    public static final int SWING = 14;
    private static final int LANDS = 6;
    public static final int RISING = 24;
    private static final int LOOK_ROUND = 8;
    private static final double GUARDS = 24.0D;
    private static final int STRUCK_AT = 120;
    private static final double FOLLOWS = 10.0D;
    private static final double LEFT_BEHIND = 48.0D;
    private static final double SCATTER = 0.12D;

    private UUID owner;
    private UUID giver;
    /** Which of its blocks fall for good where it ends. */
    private BitSet kept = new BitSet();
    private int left = 1200;
    private float damage = 10.0F;
    private boolean crumbled;
    private int swing;
    private GolemPlan plan = GolemPlan.of(1);
    private List<BlockState> states = List.of();

    public SoulGolemEntity(EntityType<? extends SoulGolemEntity> type, Level level) {
        super(type, level);
        xpReward = 0;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0D).add(Attributes.MOVEMENT_SPEED, 0.26D).add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.STEP_HEIGHT, 1.2D)
                .add(Attributes.ARMOR, 8.0D).add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.0D);
    }

    /** Stands up out of what hung there; null where the world would not have it. */
    public static SoulGolemEntity raise(ServerPlayer owner, Vec3 at, List<BlockState> states, BitSet kept, MagicSkillResolvedStats stats, LivingEntity giver) {
        ServerLevel level = owner.serverLevel();
        SoulGolemEntity golem = new SoulGolemEntity(MagicalEntities.SOUL_GOLEM.get(), level);
        golem.owner = owner.getUUID();
        golem.giver = giver == null ? null : giver.getUUID();
        golem.kept = kept;
        golem.left = stats.durationTicks();
        golem.make(states);
        golem.damage = (float) (stats.damage() * golem.plan.force());
        golem.entityData.set(MASTER, owner.getId());
        golem.setHealth(golem.getMaxHealth());
        golem.moveTo(at.x, stand(level, golem, at), at.z, owner.getYRot(), 0.0F);
        golem.yBodyRot = owner.getYRot();
        golem.yHeadRot = owner.getYRot();
        return level.addFreshEntity(golem) ? golem : null;
    }

    /** Its middle where the ground hung, and raised until it stands in nothing. */
    private static double stand(ServerLevel level, SoulGolemEntity golem, Vec3 at) {
        double y = at.y - golem.getBbHeight() * 0.5D;
        for (int up = 0; up < 32; up++) {
            AABB box = golem.getDimensions(Pose.STANDING).makeBoundingBox(at.x, y + up * 0.5D, at.z).deflate(0.05D);
            if (level.noBlockCollision(golem, box)) {
                return y + up * 0.5D;
            }
        }
        return y;
    }

    private void make(List<BlockState> blocks) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("states", blocks.stream().mapToInt(Block::getId).toArray());
        entityData.set(MADE_OF, tag);
        read();
    }

    private void read() {
        int[] ids = entityData.get(MADE_OF).getIntArray("states");
        List<BlockState> read = new ArrayList<>(ids.length);
        for (int id : ids) {
            read.add(Block.stateById(id));
        }
        states = read;
        plan = GolemPlan.of(Math.max(1, ids.length));
        refreshDimensions();
        if (!level().isClientSide) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(plan.health());
            getAttribute(Attributes.STEP_HEIGHT).setBaseValue(Math.max(1.1D, plan.height() * 0.22D));
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.24D + 0.012D * Math.min(10, plan.height()));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MADE_OF, new CompoundTag());
        builder.define(MASTER, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MADE_OF.equals(key) && level().isClientSide) {
            read();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        GolemPlan of = plan == null ? GolemPlan.of(1) : plan;
        float wide = (float) Math.max(0.8D, Math.min(of.width(), of.height() * 0.5D) * 0.95D);
        return EntityDimensions.scalable(wide, Math.max(0.9F, of.height() - 0.05F)).withEyeHeight(Math.max(0.5F, of.height() * 0.88F));
    }

    // ---- what it is ----

    public GolemPlan plan() {
        return plan;
    }

    /** One to a cell of the plan. */
    public List<BlockState> states() {
        return states;
    }

    @Override
    public UUID casterOwner() {
        return owner;
    }

    /** 0 as it begins a blow to 1 as it ends; below 0 with none. */
    public float swinging(float partial) {
        return swing <= 0 ? -1.0F : (SWING - swing + partial) / SWING;
    }

    // ---- the mind of it ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1D, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (isTimeToAttack() && mob.isWithinMeleeAttackRange(target) && mob.getSensing().hasLineOfSight(target)) {
                    resetAttackCooldown();
                    beginBlow();
                }
            }
        });
        goalSelector.addGoal(2, new FollowMaster());
    }

    /** Where its master is, when there is nothing to do. */
    private final class FollowMaster extends Goal {
        private FollowMaster() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            ServerPlayer master = master();
            return master != null && getTarget() == null && distanceToSqr(master) > FOLLOWS * FOLLOWS;
        }

        @Override
        public void tick() {
            ServerPlayer master = master();
            if (master != null && tickCount % 10 == 0) {
                getNavigation().moveTo(master, 1.15D);
            }
        }
    }

    private ServerPlayer master() {
        return owner != null && level() instanceof ServerLevel level && level.getPlayerByUUID(owner) instanceof ServerPlayer player ? player : null;
    }

    private void beginBlow() {
        swing = SWING;
        level().broadcastEntityEvent(this, SWUNG);
        playSound(MagicalSounds.KINESIS_THROW.get(), 1.0F, 0.6F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SWUNG) {
            swing = SWING;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (swing > 0) {
            swing--;
        }
        if (level().isClientSide || !isAlive()) {
            return;
        }
        ServerPlayer master = master();
        if (--left <= 0 || master == null || master.distanceToSqr(this) > LEFT_BEHIND * LEFT_BEHIND * 4.0D) {
            crumble();
            return;
        }
        if (swing == SWING - LANDS) {
            land(master);
        }
        if (tickCount % LOOK_ROUND == 0) {
            setTarget(prey(master));
            if (master.distanceToSqr(this) > LEFT_BEHIND * LEFT_BEHIND) {
                setTarget(null);
            }
        }
    }

    private LivingEntity prey(ServerPlayer master) {
        LivingEntity struck = master.getLastHurtMob();
        if (struck != null && master.tickCount - master.getLastHurtMobTimestamp() < STRUCK_AT && isPrey(master, struck)) {
            return struck;
        }
        LivingEntity by = master.getLastHurtByMob();
        if (by != null && master.tickCount - master.getLastHurtByMobTimestamp() < STRUCK_AT && isPrey(master, by)) {
            return by;
        }
        LivingEntity mine = getLastHurtByMob();
        if (mine != null && isPrey(master, mine)) {
            return mine;
        }
        LivingEntity after = Bodies.of(level(), Mob.class, getBoundingBox().inflate(GUARDS), mob -> mob.getTarget() == master && isPrey(master, mob)).stream()
                .min(java.util.Comparator.comparingDouble(mob -> mob.distanceToSqr(this))).orElse(null);
        return after != null ? after : getTarget() != null && isPrey(master, getTarget()) ? getTarget() : null;
    }

    private boolean isPrey(ServerPlayer master, LivingEntity body) {
        return body != this && body.level() == level() && body.isAlive() && SkillTargets.isHostile(master, body) && !KinesisService.spared(master, body)
                && body.distanceToSqr(this) < GUARDS * GUARDS * 2.0D;
    }

    /** Both fists: everything before it, harder the more of it there is. */
    private void land(ServerPlayer master) {
        double reach = 1.4D + plan.height() * 0.35D + getBbWidth() * 0.5D;
        Vec3 way = Vec3.directionFromRotation(0.0F, yBodyRot);
        Vec3 at = position().add(way.scale(reach * 0.6D));
        for (LivingEntity body : Bodies.of(level(), LivingEntity.class, new AABB(at, at).inflate(reach * 0.75D, plan.height() * 0.6D + 1.0D, reach * 0.75D),
                body -> isPrey(master, body))) {
            body.invulnerableTime = 0;
            SkillTargets.hurt((ServerLevel) level(), master, body, damage, MagicContent.REAP_ANIMATE, false);
            Vec3 away = body.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
            if (away.lengthSqr() > 1.0E-4D && body.isAlive()) {
                KinesisService.impel(body, away.normalize().scale(0.5D + 0.05D * plan.height()).add(0.0D, 0.25D, 0.0D));
            }
        }
        ServerLevel level = (ServerLevel) level();
        BlockState ground = level.getBlockState(BlockPos.containing(at.x, getY() - 0.5D, at.z));
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, getY() + 0.1D, at.z, 30, reach * 0.3D, 0.1D, reach * 0.3D, 0.1D);
        }
        level.playSound(null, at.x, at.y, at.z, MagicalSounds.KINESIS_IMPACT.get(), SoundSource.PLAYERS, 1.4F, 0.65F);
    }

    // ---- its end ----

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            crumble();
        }
    }

    /** Every block of it falls from where it is. */
    public void crumble() {
        if (crumbled || !(level() instanceof ServerLevel level)) {
            return;
        }
        crumbled = true;
        double yaw = Math.toRadians(yBodyRot);
        for (int i = 0; i < plan.cells().size() && i < states.size(); i++) {
            GolemPlan.Cell cell = plan.cells().get(i);
            double x = -(cell.x() + 0.5D);
            double z = cell.z() + 0.5D;
            Vec3 at = position().add(x * Math.cos(yaw) - z * Math.sin(yaw), cell.y(), x * Math.sin(yaw) + z * Math.cos(yaw));
            fall(level, states.get(i), at, i);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.6F, 0.5F);
        if (giver != null && level.getEntity(giver) instanceof LivingEntity body) {
            MagicStatusService.clear(body, MagicStatus.SOULLESS);
        }
        discard();
    }

    private void fall(ServerLevel level, BlockState state, Vec3 at, int i) {
        if (i % 3 == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y + 0.5D, at.z, 6, 0.3D, 0.3D, 0.3D, 0.05D);
        }
        if (!kept.get(i)) {
            return;
        }
        FallingBlockEntity block = new FallingBlockEntity(EntityType.FALLING_BLOCK, level);
        CompoundTag tag = new CompoundTag();
        tag.put("BlockState", NbtUtils.writeBlockState(state));
        tag.putInt("Time", 1);
        block.load(tag);
        block.setPos(at);
        block.setStartPos(BlockPos.containing(at));
        block.setDeltaMovement(random.nextGaussian() * SCATTER, random.nextDouble() * SCATTER, random.nextGaussian() * SCATTER);
        level.addFreshEntity(block);
    }

    @Override
    public boolean shouldBeSaved() {
        return !kept.isEmpty() && super.shouldBeSaved();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        // By name: the numbers the client is told them by are another block's after the next update.
        ListTag blocks = new ListTag();
        states.forEach(state -> blocks.add(NbtUtils.writeBlockState(state)));
        tag.put("MadeOf", blocks);
        tag.putInt("Left", left);
        tag.putLongArray("Kept", kept.toLongArray());
        tag.putFloat("Damage", damage);
        if (owner != null) {
            tag.putUUID("Master", owner);
        }
        if (giver != null) {
            tag.putUUID("Giver", giver);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        List<BlockState> blocks = new ArrayList<>();
        for (Tag block : tag.getList("MadeOf", Tag.TAG_COMPOUND)) {
            blocks.add(NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), (CompoundTag) block));
        }
        make(blocks);
        left = tag.getInt("Left");
        kept = BitSet.valueOf(tag.getLongArray("Kept"));
        damage = tag.getFloat("Damage");
        owner = tag.hasUUID("Master") ? tag.getUUID("Master") : null;
        giver = tag.hasUUID("Giver") ? tag.getUUID("Giver") : null;
    }

    // ---- what it is not ----

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public int getMaxHeadYRot() {
        return 40;
    }

    @Override
    public float getVoicePitch() {
        return Mth.clamp(1.2F - plan.height() * 0.05F, 0.5F, 1.2F);
    }
}

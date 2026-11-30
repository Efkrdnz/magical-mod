package com.efkrdnz.magical.entity.apex;

import com.efkrdnz.magical.magic.CounterableSkillThreat;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicPassiveContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.apex.ApexCast;
import com.efkrdnz.magical.magic.apex.ApexService;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Unsaved controller shared by the entity-backed Tier 5 catastrophes. */
public abstract class CatastropheEntity extends Entity implements CounterableSkillThreat {
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(CatastropheEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SKILL_INDEX = SynchedEntityData.defineId(CatastropheEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(CatastropheEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<CompoundTag> EXEMPT = SynchedEntityData.defineId(CatastropheEntity.class, EntityDataSerializers.COMPOUND_TAG);

    private static final EntityDataAccessor<String> CAST_PERK = SynchedEntityData.defineId(CatastropheEntity.class, EntityDataSerializers.STRING);
    private UUID ownerUuid;
    private ResourceLocation skillId = MagicContent.STARTER_SKILL;

    protected CatastropheEntity(EntityType<? extends CatastropheEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    protected final void bind(net.minecraft.world.entity.LivingEntity owner, MagicSkillDefinition skill) {
        ownerUuid = owner.getUUID();
        if (owner instanceof ServerPlayer player) {
            entityData.set(CAST_PERK, com.efkrdnz.magical.magic.SkillPerks.variant(player.getData(com.efkrdnz.magical.registry.MagicalAttachments.MAGIC_STATE).perkFor(skill.id())));
        }
        skillId = skill.id();
        entityData.set(OWNER_ID, owner.getId());
        entityData.set(SKILL_INDEX, MagicContent.skillIndex(skill.id()));
        entityData.set(START, owner.level().getGameTime());
        addExempt(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CAST_PERK, "");
        builder.define(OWNER_ID, -1);
        builder.define(SKILL_INDEX, -1);
        builder.define(START, 0L);
        builder.define(EXEMPT, new CompoundTag());
        defineCatastropheData(builder);
    }

    protected void defineCatastropheData(SynchedEntityData.Builder builder) {}

    public final String castPerk() { return entityData.get(CAST_PERK); }

    public final int timelineTick() {
        return tickAt(level().getGameTime());
    }

    /** The timeline tick at a game time; both sides read it off the synced start. */
    public final int tickAt(long gameTime) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, gameTime - entityData.get(START)));
    }

    /** Sets the game time step 0 fell on, for a controller that was never bound to a cast. */
    protected final void startAt(long gameTime) {
        entityData.set(START, gameTime);
    }

    public final MagicSkillDefinition definition() {
        MagicSkillDefinition definition = MagicContent.get(skillId());
        return definition != null ? definition : MagicContent.get(MagicContent.STARTER_SKILL);
    }

    public final ResourceLocation skillId() {
        int index = entityData.get(SKILL_INDEX);
        ResourceLocation synced = index >= 0 ? MagicContent.skillIdByIndex(index) : null;
        return level().isClientSide() && synced != null ? synced : skillId;
    }

    public final Entity owner() {
        if (level() instanceof ServerLevel server) {
            return ownerUuid == null ? null : server.getEntity(ownerUuid);
        }
        return level().getEntity(entityData.get(OWNER_ID));
    }

    public final boolean exempts(int entityId) {
        return Arrays.stream(entityData.get(EXEMPT).getIntArray("Ids")).anyMatch(id -> id == entityId);
    }

    public final void addExempt(Entity entity) {
        int[] ids = entityData.get(EXEMPT).getIntArray("Ids");
        if (Arrays.stream(ids).anyMatch(id -> id == entity.getId())) return;
        int[] next = Arrays.copyOf(ids, ids.length + 1);
        next[ids.length] = entity.getId();
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Ids", next);
        entityData.set(EXEMPT, tag);
    }

    /** Takes a body off the exempt list: a scenario cast is aimed at the very player who called it. */
    public final void removeExempt(Entity entity) {
        int[] ids = Arrays.stream(entityData.get(EXEMPT).getIntArray("Ids")).filter(id -> id != entity.getId()).toArray();
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Ids", ids);
        entityData.set(EXEMPT, tag);
    }

    protected boolean counterOpen() {
        return true;
    }

    @Override public Entity counterEntity() { return this; }
    @Override public ResourceLocation counterSkillId() { return skillId(); }
    @Override public MagicAttribute counterAttribute() { return definition().attribute(); }
    @Override public Entity counterOwner() { return owner(); }

    @Override
    public boolean canBeCounteredBy(LivingEntity defender) {
        return counterOpen() && CounterableSkillThreat.super.canBeCounteredBy(defender);
    }

    @Override
    public void onCountered(ServerLevel level, ServerPlayer defender, MagicSkillDefinition counterSkill, Vec3 clashPosition) {
        acquit(defender, clashPosition, counterSkill.color());
    }

    @Override
    public void onGluttonyCountered(ServerLevel level, ServerPlayer defender, Vec3 clashPosition) {
        acquit(defender, clashPosition, MagicPassiveContent.SIN_GLUTTONY.color());
    }

    /** Lets a defender (and whoever stands within three blocks of them) off this cast, which goes on. */
    public final void acquit(ServerPlayer defender, Vec3 clashPosition, int answerColor) {
        ApexCast cast = ApexService.cast(this);
        if (cast == null) return;
        cast.acquittal().add(defender);
        addExempt(defender);
        MagicCounterService.spawnClash(defender.serverLevel(), clashPosition, definition().color(), answerColor);
        defender.displayClientMessage(Component.translatable("message.magical.apex.acquitted"), true);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) {
            ApexService.stop(this, borrowedScarTicks(), borrowedStillOurs());
        }
        super.remove(reason);
    }

    protected int borrowedScarTicks() { return 0; }
    protected java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> borrowedStillOurs() { return null; }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}

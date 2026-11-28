package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.entity.DivineDividerWaveEntity;
import com.efkrdnz.magical.entity.FlareTriangleEntity;
import com.efkrdnz.magical.entity.MagicBarrageBeamEntity;
import com.efkrdnz.magical.entity.MagicBarrageFieldEntity;
import com.efkrdnz.magical.entity.MagicBarrageShotEntity;
import com.efkrdnz.magical.entity.AbyssalDischargeEntity;
import com.efkrdnz.magical.entity.BlackFlameArcEntity;
import com.efkrdnz.magical.entity.AscendantVerdictEntity;
import com.efkrdnz.magical.entity.BlackFlameBrandEntity;
import com.efkrdnz.magical.entity.BlackFlameFieldEntity;
import com.efkrdnz.magical.entity.BlackFlameProjectileEntity;
import com.efkrdnz.magical.entity.DimensionalGuillotineEntity;
import com.efkrdnz.magical.entity.GabrielHolyFieldEntity;
import com.efkrdnz.magical.entity.JudgementBeamEntity;
import com.efkrdnz.magical.entity.MagicCircleEffectEntity;
import com.efkrdnz.magical.entity.MagicOpponentEntity;
import com.efkrdnz.magical.entity.ForgeEffectEntity;
import com.efkrdnz.magical.entity.ForgeStrikeEntity;
import com.efkrdnz.magical.entity.ForgeZoneEntity;
import com.efkrdnz.magical.entity.SkillClashEffectEntity;
import com.efkrdnz.magical.entity.SingularityEntity;
import com.efkrdnz.magical.entity.SoulBondEntity;
import com.efkrdnz.magical.entity.SovereignAegisEntity;
import com.efkrdnz.magical.entity.SpacePocketPortalEntity;
import com.efkrdnz.magical.entity.SpacePocketRoomEffectEntity;
import com.efkrdnz.magical.entity.SpacePortalEntity;
import com.efkrdnz.magical.entity.SpaceSummonEntity;
import com.efkrdnz.magical.entity.SpaceSubspaceEntity;
import com.efkrdnz.magical.entity.SpellEntityVisibility;
import com.efkrdnz.magical.entity.TowerAuraEntity;
import com.efkrdnz.magical.entity.UnstableCoreEntity;
import com.efkrdnz.magical.entity.RiftShardEntity;
import com.efkrdnz.magical.entity.ConfluenceEntity;
import com.efkrdnz.magical.entity.TrainingDummyEntity;
import com.efkrdnz.magical.entity.TrainingThreatEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MagicalEntities {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MagicalMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.boss.unwaking.UnwakingGodEntity>> UNWAKING_GOD = ENTITY_TYPES.register(
            "unwaking_god", () -> EntityType.Builder.<com.efkrdnz.magical.boss.unwaking.UnwakingGodEntity>of(
                            com.efkrdnz.magical.boss.unwaking.UnwakingGodEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F).clientTrackingRange(10).updateInterval(1).build(key("unwaking_god")));

    public static final DeferredHolder<EntityType<?>, EntityType<MagicOpponentEntity>> MAGIC_OPPONENT = ENTITY_TYPES.register(
            "magic_opponent",
            () -> EntityType.Builder.<MagicOpponentEntity>of(MagicOpponentEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(2)
                    .build(key("magic_opponent")));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackFlameProjectileEntity>> BLACK_FLAME_PROJECTILE = ENTITY_TYPES.register(
            "black_flame_projectile",
            () -> EntityType.Builder.<BlackFlameProjectileEntity>of(BlackFlameProjectileEntity::new, MobCategory.MISC)
                    .sized(0.75F, 0.75F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("black_flame_projectile")));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackFlameFieldEntity>> BLACK_FLAME_FIELD = ENTITY_TYPES.register(
            "black_flame_field",
            () -> EntityType.Builder.<BlackFlameFieldEntity>of(BlackFlameFieldEntity::new, MobCategory.MISC)
                    .sized(10.0F, 5.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("black_flame_field")));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackFlameArcEntity>> BLACK_FLAME_ARC = ENTITY_TYPES.register(
            "black_flame_arc",
            () -> EntityType.Builder.<BlackFlameArcEntity>of(BlackFlameArcEntity::new, MobCategory.MISC)
                    .sized(3.8F, 2.8F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("black_flame_arc")));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackFlameBrandEntity>> BLACK_FLAME_BRAND = ENTITY_TYPES.register(
            "black_flame_brand",
            () -> EntityType.Builder.<BlackFlameBrandEntity>of(BlackFlameBrandEntity::new, MobCategory.MISC)
                    .sized(2.4F, 2.4F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("black_flame_brand")));

    public static final DeferredHolder<EntityType<?>, EntityType<AscendantVerdictEntity>> ASCENDANT_VERDICT = ENTITY_TYPES.register(
            "ascendant_verdict",
            () -> EntityType.Builder.<AscendantVerdictEntity>of(AscendantVerdictEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.6F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("ascendant_verdict")));

    public static final DeferredHolder<EntityType<?>, EntityType<MagicCircleEffectEntity>> MAGIC_CIRCLE_EFFECT = ENTITY_TYPES.register(
            "magic_circle_effect",
            () -> EntityType.Builder.<MagicCircleEffectEntity>of(MagicCircleEffectEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .noSummon()
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("magic_circle_effect")));

    public static final DeferredHolder<EntityType<?>, EntityType<JudgementBeamEntity>> JUDGEMENT_BEAM = ENTITY_TYPES.register(
            "judgement_beam",
            () -> EntityType.Builder.<JudgementBeamEntity>of(JudgementBeamEntity::new, MobCategory.MISC)
                    .sized(34.0F, 70.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("judgement_beam")));

    public static final DeferredHolder<EntityType<?>, EntityType<GabrielHolyFieldEntity>> GABRIEL_HOLY_FIELD = ENTITY_TYPES.register(
            "gabriel_holy_field",
            () -> EntityType.Builder.<GabrielHolyFieldEntity>of(GabrielHolyFieldEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .noSummon()
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("gabriel_holy_field")));

    public static final DeferredHolder<EntityType<?>, EntityType<SkillClashEffectEntity>> SKILL_CLASH_EFFECT = ENTITY_TYPES.register(
            "skill_clash_effect",
            () -> EntityType.Builder.<SkillClashEffectEntity>of(SkillClashEffectEntity::new, MobCategory.MISC)
                    .sized(10.0F, 8.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("skill_clash_effect")));

    public static final DeferredHolder<EntityType<?>, EntityType<AbyssalDischargeEntity>> ABYSSAL_DISCHARGE = ENTITY_TYPES.register(
            "abyssal_discharge",
            () -> EntityType.Builder.<AbyssalDischargeEntity>of(AbyssalDischargeEntity::new, MobCategory.MISC)
                    .sized(26.0F, 7.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("abyssal_discharge")));

    public static final DeferredHolder<EntityType<?>, EntityType<SpaceSummonEntity>> SPACE_SUMMON = ENTITY_TYPES.register(
            "space_summon",
            () -> EntityType.Builder.<SpaceSummonEntity>of(SpaceSummonEntity::new, MobCategory.MISC)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .noSummon()
                    .build(key("space_summon")));

    public static final DeferredHolder<EntityType<?>, EntityType<SpacePortalEntity>> SPACE_PORTAL = ENTITY_TYPES.register(
            "space_portal",
            () -> EntityType.Builder.<SpacePortalEntity>of(SpacePortalEntity::new, MobCategory.MISC)
                    .sized(1.8F, 2.8F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .noSummon()
                    .build(key("space_portal")));

    public static final DeferredHolder<EntityType<?>, EntityType<SpaceSubspaceEntity>> SPACE_SUBSPACE = ENTITY_TYPES.register(
            "space_subspace",
            () -> EntityType.Builder.<SpaceSubspaceEntity>of(SpaceSubspaceEntity::new, MobCategory.MISC)
                    .sized(32.0F, 32.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("space_subspace")));

    public static final DeferredHolder<EntityType<?>, EntityType<SpacePocketPortalEntity>> SPACE_POCKET_PORTAL = ENTITY_TYPES.register(
            "space_pocket_portal",
            () -> EntityType.Builder.<SpacePocketPortalEntity>of(SpacePocketPortalEntity::new, MobCategory.MISC)
                    .sized(4.0F, 5.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("space_pocket_portal")));

    public static final DeferredHolder<EntityType<?>, EntityType<SpacePocketRoomEffectEntity>> SPACE_POCKET_ROOM_EFFECT = ENTITY_TYPES.register(
            "space_pocket_room_effect",
            () -> EntityType.Builder.<SpacePocketRoomEffectEntity>of(SpacePocketRoomEffectEntity::new, MobCategory.MISC)
                    .sized(38.0F, 16.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(5)
                    .build(key("space_pocket_room_effect")));

    public static final DeferredHolder<EntityType<?>, EntityType<SingularityEntity>> SINGULARITY = ENTITY_TYPES.register(
            "singularity",
            () -> EntityType.Builder.<SingularityEntity>of(SingularityEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .noSummon()
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("singularity")));

    public static final DeferredHolder<EntityType<?>, EntityType<DimensionalGuillotineEntity>> DIMENSIONAL_GUILLOTINE = ENTITY_TYPES.register(
            "dimensional_guillotine",
            () -> EntityType.Builder.<DimensionalGuillotineEntity>of(DimensionalGuillotineEntity::new, MobCategory.MISC)
                    .sized(14.0F, 16.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("dimensional_guillotine")));

    public static final DeferredHolder<EntityType<?>, EntityType<SoulBondEntity>> SOUL_BOND = ENTITY_TYPES.register(
            "soul_bond",
            () -> EntityType.Builder.<SoulBondEntity>of(SoulBondEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .noSummon()
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("soul_bond")));

    public static final DeferredHolder<EntityType<?>, EntityType<SovereignAegisEntity>> SOVEREIGN_AEGIS = ENTITY_TYPES.register(
            "sovereign_aegis",
            () -> EntityType.Builder.<SovereignAegisEntity>of(SovereignAegisEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .noSummon()
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("sovereign_aegis")));

    public static final DeferredHolder<EntityType<?>, EntityType<TowerAuraEntity>> TOWER_AURA = ENTITY_TYPES.register(
            "tower_aura",
            () -> EntityType.Builder.<TowerAuraEntity>of(TowerAuraEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(32)
                    .updateInterval(20)
                    .build(key("tower_aura")));

    /** A magical altar's impossible heart; {@code Size} in the summon NBT scales it (UnstableCoreEntity). */
    public static final DeferredHolder<EntityType<?>, EntityType<UnstableCoreEntity>> UNSTABLE_CORE = ENTITY_TYPES.register(
            "unstable_core",
            () -> EntityType.Builder.<UnstableCoreEntity>of(UnstableCoreEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .build(key("unstable_core")));

    /** A crystal with a prism inside and a corona off its silhouette; {@code Size} scales it (RiftShardEntity). */
    public static final DeferredHolder<EntityType<?>, EntityType<RiftShardEntity>> RIFT_SHARD = ENTITY_TYPES.register(
            "rift_shard",
            () -> EntityType.Builder.<RiftShardEntity>of(RiftShardEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .build(key("rift_shard")));

    /** Orbs falling in, merging and shed again as light; {@code Size} scales it (ConfluenceEntity). */
    public static final DeferredHolder<EntityType<?>, EntityType<ConfluenceEntity>> CONFLUENCE = ENTITY_TYPES.register(
            "confluence",
            () -> EntityType.Builder.<ConfluenceEntity>of(ConfluenceEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .build(key("confluence")));

    /** One magical explosion, charge to smoke; never saved (MagicExplosionService). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.blast.MagicExplosionEntity>> MAGIC_EXPLOSION = ENTITY_TYPES.register(
            "magic_explosion",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.blast.MagicExplosionEntity>of(com.efkrdnz.magical.entity.blast.MagicExplosionEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .noSave()
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .build(key("magic_explosion")));

    public static final DeferredHolder<EntityType<?>, EntityType<ForgeStrikeEntity>> FORGE_STRIKE = ENTITY_TYPES.register(
            "forge_strike",
            () -> EntityType.Builder.<ForgeStrikeEntity>of(ForgeStrikeEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("forge_strike")));

    public static final DeferredHolder<EntityType<?>, EntityType<ForgeEffectEntity>> FORGE_EFFECT = ENTITY_TYPES.register(
            "forge_effect",
            () -> EntityType.Builder.<ForgeEffectEntity>of(ForgeEffectEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(10)
                    .build(key("forge_effect")));

    public static final DeferredHolder<EntityType<?>, EntityType<ForgeZoneEntity>> FORGE_ZONE = ENTITY_TYPES.register(
            "forge_zone",
            () -> EntityType.Builder.<ForgeZoneEntity>of(ForgeZoneEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(10)
                    .build(key("forge_zone")));

    private MagicalEntities() {}

    // ---- profile-driven entity families (new roster) ----
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.fx.SpellEffectEntity>> SPELL_EFFECT = ENTITY_TYPES.register(
            "spell_effect",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.fx.SpellEffectEntity>of(com.efkrdnz.magical.entity.fx.SpellEffectEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("spell_effect")));

    /** The blood a blood mage's kill leaves, pooled at the corpse until it streams into them. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.BloodHarvestEntity>> BLOOD_HARVEST = ENTITY_TYPES.register(
            "blood_harvest",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.BloodHarvestEntity>of(com.efkrdnz.magical.entity.BloodHarvestEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.2F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("blood_harvest")));

    /** A creature someone imagined: real only to the minds that believe it, and drawn only for them. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.mind.FigmentEntity>> FIGMENT = ENTITY_TYPES.register(
            "figment",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.mind.FigmentEntity>of(com.efkrdnz.magical.entity.mind.FigmentEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .build(key("figment")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.mind.SleeperEntity>> SLEEPER = ENTITY_TYPES.register(
            "sleeper",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.mind.SleeperEntity>of(com.efkrdnz.magical.entity.mind.SleeperEntity::new, MobCategory.MISC)
                    .sized(1.2F, 0.5F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(key("sleeper")));

    /** A piece of the deep an eldritch mage called up: a tentacle, an eye or a maw. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.fx.EldritchConstructEntity>> ELDRITCH_CONSTRUCT = ENTITY_TYPES.register(
            "eldritch_construct",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.fx.EldritchConstructEntity>of(com.efkrdnz.magical.entity.fx.EldritchConstructEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.5F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("eldritch_construct")));

    /** A flying note of the Riff: the Authority of Sound's only entity. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.sound.SoundNoteEntity>> SOUND_NOTE = ENTITY_TYPES.register(
            "sound_note",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.sound.SoundNoteEntity>of(com.efkrdnz.magical.entity.sound.SoundNoteEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("sound_note")));

    /** One body of a recited incantation: the Authority of Mana's only entity. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.verse.VerseBodyEntity>> VERSE_BODY = ENTITY_TYPES.register(
            "verse_body",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.verse.VerseBodyEntity>of(com.efkrdnz.magical.entity.verse.VerseBodyEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("verse_body")));

    /**
     * The whole of a Sword Summoner's standing formation, in one entity.
     *
     * <p>Twelve blade positions cost zero bytes: {@code ArrayPose} is pure and both sides run it,
     * so this carries the frame and the shape and the client works the rest out. Tracked at 8
     * chunks because the threads and the strain colour are a reading an opponent takes from
     * across an arena, and it is one entity rather than twelve movement packets a tick.
     */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.sword.SwordArrayEntity>> SWORD_ARRAY = ENTITY_TYPES.register(
            "sword_array",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.sword.SwordArrayEntity>of(com.efkrdnz.magical.entity.sword.SwordArrayEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(key("sword_array")));

    /** One blade that has left its bearing: flying, standing in a body, planted, or coming home. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.sword.SwordBladeEntity>> SWORD_BLADE = ENTITY_TYPES.register(
            "sword_blade",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.sword.SwordBladeEntity>of(com.efkrdnz.magical.entity.sword.SwordBladeEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(key("sword_blade")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.fx.SolidConstructEntity>> SOLID_CONSTRUCT = ENTITY_TYPES.register(
            "solid_construct",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.fx.SolidConstructEntity>of(com.efkrdnz.magical.entity.fx.SolidConstructEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("solid_construct")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.fx.ThrownSpellEntity>> THROWN_SPELL = ENTITY_TYPES.register(
            "thrown_spell",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.fx.ThrownSpellEntity>of(com.efkrdnz.magical.entity.fx.ThrownSpellEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("thrown_spell")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.fx.RollingBodyEntity>> ROLLING_BODY = ENTITY_TYPES.register(
            "rolling_body",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.fx.RollingBodyEntity>of(com.efkrdnz.magical.entity.fx.RollingBodyEntity::new, MobCategory.MISC)
                    .sized(1.2F, 1.2F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("rolling_body")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.fx.EffigyEntity>> EFFIGY = ENTITY_TYPES.register(
            "effigy",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.fx.EffigyEntity>of(com.efkrdnz.magical.entity.fx.EffigyEntity::new, MobCategory.MISC)
                    .sized(0.7F, 2.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("effigy")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.fx.SpiritWolfEntity>> SPIRIT_WOLF = ENTITY_TYPES.register(
            "spirit_wolf",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.fx.SpiritWolfEntity>of(com.efkrdnz.magical.entity.fx.SpiritWolfEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.9F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(2)
                    .build(key("spirit_wolf")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.fx.PolymorphShellEntity>> POLYMORPH_SHELL = ENTITY_TYPES.register(
            "polymorph_shell",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.fx.PolymorphShellEntity>of(com.efkrdnz.magical.entity.fx.PolymorphShellEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(2)
                    .build(key("polymorph_shell")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.fx.WrenchedItemEntity>> WRENCHED_ITEM = ENTITY_TYPES.register(
            "wrenched_item",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.fx.WrenchedItemEntity>of(com.efkrdnz.magical.entity.fx.WrenchedItemEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(4)
                    .build(key("wrenched_item")));


    public static final DeferredHolder<EntityType<?>, EntityType<DivineDividerWaveEntity>> DIVINE_DIVIDER_WAVE = ENTITY_TYPES.register(
            "divine_divider_wave",
            () -> EntityType.Builder.<DivineDividerWaveEntity>of(DivineDividerWaveEntity::new, MobCategory.MISC)
                    .sized(18.0F, 100.5F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("divine_divider_wave")));

    public static final DeferredHolder<EntityType<?>, EntityType<MagicBarrageFieldEntity>> MAGIC_BARRAGE_FIELD = ENTITY_TYPES.register(
            "magic_barrage_field",
            () -> EntityType.Builder.<MagicBarrageFieldEntity>of(MagicBarrageFieldEntity::new, MobCategory.MISC)
                    .sized(48.0F, 48.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("magic_barrage_field")));

    public static final DeferredHolder<EntityType<?>, EntityType<MagicBarrageShotEntity>> MAGIC_BARRAGE_SHOT = ENTITY_TYPES.register(
            "magic_barrage_shot",
            () -> EntityType.Builder.<MagicBarrageShotEntity>of(MagicBarrageShotEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("magic_barrage_shot")));

    public static final DeferredHolder<EntityType<?>, EntityType<MagicBarrageBeamEntity>> MAGIC_BARRAGE_BEAM = ENTITY_TYPES.register(
            "magic_barrage_beam",
            () -> EntityType.Builder.<MagicBarrageBeamEntity>of(MagicBarrageBeamEntity::new, MobCategory.MISC)
                    .sized(4.5F, 4.5F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("magic_barrage_beam")));


    public static final DeferredHolder<EntityType<?>, EntityType<FlareTriangleEntity>> FLARE_TRIANGLE = ENTITY_TYPES.register(
            "flare_triangle",
            () -> EntityType.Builder.<FlareTriangleEntity>of(FlareTriangleEntity::new, MobCategory.MISC)
                    .sized(34.0F, 8.0F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(1)
                    .build(key("flare_triangle")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.boss.unwaking.UnwakingCounterThreatEntity>> UNWAKING_COUNTER = ENTITY_TYPES.register(
            "unwaking_counter", () -> EntityType.Builder.<com.efkrdnz.magical.boss.unwaking.UnwakingCounterThreatEntity>of(com.efkrdnz.magical.boss.unwaking.UnwakingCounterThreatEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(4).updateInterval(20).noSave().build(key("unwaking_counter")));

    /** The first floor beast. Base box at scale 1; the rank's scale attribute grows it. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.ThunderhornWolfEntity>> THUNDERHORN_WOLF = ENTITY_TYPES.register(
            "thunderhorn_wolf",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.ThunderhornWolfEntity>of(com.efkrdnz.magical.entity.beast.ThunderhornWolfEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 1.6F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(key("thunderhorn_wolf")));

    /** A Thunderhorn's bolt. Lightning does not outlive a reload. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.ThunderBoltEntity>> THUNDER_BOLT = ENTITY_TYPES.register(
            "thunder_bolt",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.ThunderBoltEntity>of(com.efkrdnz.magical.entity.beast.ThunderBoltEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().noSummon()
                    .build(key("thunder_bolt")));

    /** A Thunderhorn's trail, pack arc, chain link or charged ground. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.ThunderArcEntity>> THUNDER_ARC = ENTITY_TYPES.register(
            "thunder_arc",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.ThunderArcEntity>of(com.efkrdnz.magical.entity.beast.ThunderArcEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(20).noSave().noSummon()
                    .build(key("thunder_arc")));

    /** The second floor beast. Base box at scale 1 (1.9 at the back); the rank's scale attribute grows it. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.IroncladBearEntity>> IRONCLAD_BEAR = ENTITY_TYPES.register(
            "ironclad_bear",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.IroncladBearEntity>of(com.efkrdnz.magical.entity.beast.IroncladBearEntity::new, MobCategory.MONSTER)
                    .sized(1.5F, 1.9F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(key("ironclad_bear")));

    /** An Ironclad's plate off its body: thrown, or fallen round an Ironfall. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.IronPlateEntity>> IRON_PLATE = ENTITY_TYPES.register(
            "iron_plate",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.IronPlateEntity>of(com.efkrdnz.magical.entity.beast.IronPlateEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(1).noSave().noSummon()
                    .build(key("iron_plate")));

    /** The ring of stone an Ironclad's slam throws. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.StoneRingEntity>> STONE_RING = ENTITY_TYPES.register(
            "stone_ring",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.StoneRingEntity>of(com.efkrdnz.magical.entity.beast.StoneRingEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(20).noSave().noSummon()
                    .build(key("stone_ring")));

    /** The Ironclad Bear's Fault Line: the ground split toward its quarry, drawn as spikes; edits no block. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.FaultLineEntity>> FAULT_LINE = ENTITY_TYPES.register(
            "fault_line",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.FaultLineEntity>of(com.efkrdnz.magical.entity.beast.FaultLineEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(20).noSave().noSummon()
                    .build(key("fault_line")));

    /** The third floor beast. Base box at scale 1 (1.4 at the shoulder); the rank's scale attribute grows it. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.AshmaneLionEntity>> ASHMANE_LION = ENTITY_TYPES.register(
            "ashmane_lion",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.AshmaneLionEntity>of(com.efkrdnz.magical.entity.beast.AshmaneLionEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 1.5F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(key("ashmane_lion")));

    /** An Ashmane's Sun Lance or one of its Corona Rays: the lion drives it, a client draws it. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.LionBeamEntity>> LION_BEAM = ENTITY_TYPES.register(
            "lion_beam",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.LionBeamEntity>of(com.efkrdnz.magical.entity.beast.LionBeamEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(1).noSave().noSummon()
                    .build(key("lion_beam")));

    /** An Ashmane's spat ember. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.EmberEntity>> EMBER = ENTITY_TYPES.register(
            "ember",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.EmberEntity>of(com.efkrdnz.magical.entity.beast.EmberEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F).clientTrackingRange(8).updateInterval(1).noSave().noSummon()
                    .build(key("ember")));

    /** An Ashmane's burning ground, or its Sun Roar's ring. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.LionFireEntity>> LION_FIRE = ENTITY_TYPES.register(
            "lion_fire",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.LionFireEntity>of(com.efkrdnz.magical.entity.beast.LionFireEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(20).noSave().noSummon()
                    .build(key("lion_fire")));

    /** The fifth floor beast. Base box on the body, not the wings, at scale 1 (1.94 to the top of the head). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.RimeplumeOwlEntity>> RIMEPLUME_OWL = ENTITY_TYPES.register(
            "rimeplume_owl",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.RimeplumeOwlEntity>of(com.efkrdnz.magical.entity.beast.RimeplumeOwlEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.9F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(key("rimeplume_owl")));

    /** A Rimeplume's ice quill, in flight or stuck in the ground. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.IceQuillEntity>> ICE_QUILL = ENTITY_TYPES.register(
            "ice_quill",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.IceQuillEntity>of(com.efkrdnz.magical.entity.beast.IceQuillEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).noSave().noSummon()
                    .build(key("ice_quill")));

    /** The ice a body is frozen solid in. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.FrostShellEntity>> FROST_SHELL = ENTITY_TYPES.register(
            "frost_shell",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.FrostShellEntity>of(com.efkrdnz.magical.entity.beast.FrostShellEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(1).noSave().noSummon()
                    .build(key("frost_shell")));

    /** A Rimeplume's ice thrust up out of the ground: Frostfall's nova, or what the Glacial Gaze leaves. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.beast.IceSpikesEntity>> ICE_SPIKES = ENTITY_TYPES.register(
            "ice_spikes",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.beast.IceSpikesEntity>of(com.efkrdnz.magical.entity.beast.IceSpikesEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(20).noSave().noSummon()
                    .build(key("ice_spikes")));

    public static final DeferredHolder<EntityType<?>, EntityType<TrainingDummyEntity>> TRAINING_DUMMY = ENTITY_TYPES.register(
            "training_dummy",
            () -> EntityType.Builder.<TrainingDummyEntity>of(TrainingDummyEntity::new, MobCategory.MISC)
                    .sized(0.7F, 1.95F)
                    .clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)
                    .updateInterval(2)
                    .build(key("training_dummy")));

    // One window per cast, so it never saves and never needs to be seen: the prompt is the HUD's.
    public static final DeferredHolder<EntityType<?>, EntityType<TrainingThreatEntity>> TRAINING_THREAT = ENTITY_TYPES.register(
            "training_threat",
            () -> EntityType.Builder.<TrainingThreatEntity>of(TrainingThreatEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(4).updateInterval(20).noSave()
                    .build(key("training_threat")));

    // Event Horizon's core. Never saved: a well a restart found standing would pull with nobody's
    // cast behind it, and the gravity it cuts is transient anyway. Tracked ten chunks out, because a
    // client pulls its own player toward it from anywhere in a field up to 150 across.
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.apex.EventHorizonEntity>> EVENT_HORIZON = ENTITY_TYPES.register(
            "event_horizon",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.apex.EventHorizonEntity>of(com.efkrdnz.magical.entity.apex.EventHorizonEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build(key("event_horizon")));

    // Final Judgement's column. Never saved, like every catastrophe; sent every other tick, because a
    // locked anchor follows its body and a walking pillar moves in steps of 0.06.
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.apex.FinalJudgementEntity>> FINAL_JUDGEMENT = ENTITY_TYPES.register(
            "final_judgement",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.apex.FinalJudgementEntity>of(com.efkrdnz.magical.entity.apex.FinalJudgementEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    // the seals hang a hundred blocks across at the top of the world: seen from far off
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(key("final_judgement")));

    // The Cyclone's controller, on the storm's foot. Never saved; tracked sixteen chunks out and sent
    // every other tick like Final Judgement, because the funnel reaches the top of the world and drifts.
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.apex.CycloneEntity>> CYCLONE = ENTITY_TYPES.register(
            "cyclone",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.apex.CycloneEntity>of(com.efkrdnz.magical.entity.apex.CycloneEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(key("cyclone")));

    // Celestial Meridian's sphere. Never saved; tracked twelve chunks out, because the sphere is up to
    // three hundred across and its ring and its sun and moon are meant to be seen from anywhere in it.
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.apex.CelestialMeridianEntity>> CELESTIAL_MERIDIAN = ENTITY_TYPES.register(
            "celestial_meridian",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.apex.CelestialMeridianEntity>of(com.efkrdnz.magical.entity.apex.CelestialMeridianEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(12)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build(key("celestial_meridian")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.apex.TenThousandYearsEntity>> TEN_THOUSAND_YEARS = ENTITY_TYPES.register(
            "ten_thousand_years",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.apex.TenThousandYearsEntity>of(com.efkrdnz.magical.entity.apex.TenThousandYearsEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(12)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build(key("ten_thousand_years")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.apex.AscensionEntity>> ASCENSION = ENTITY_TYPES.register(
            "ascension",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.apex.AscensionEntity>of(com.efkrdnz.magical.entity.apex.AscensionEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(12)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build(key("ascension")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.rend.AirCrackEntity>> AIR_CRACK = ENTITY_TYPES.register(
            "air_crack",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.rend.AirCrackEntity>of(com.efkrdnz.magical.entity.rend.AirCrackEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build(key("air_crack")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.rend.AirShatterEntity>> AIR_SHATTER = ENTITY_TYPES.register(
            "air_shatter",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.rend.AirShatterEntity>of(com.efkrdnz.magical.entity.rend.AirShatterEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(12)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build(key("air_shatter")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.resound.ThunderclapEntity>> THUNDERCLAP = ENTITY_TYPES.register(
            "thunderclap",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.resound.ThunderclapEntity>of(com.efkrdnz.magical.entity.resound.ThunderclapEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(12)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build(key("thunderclap")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.steel.SwordHostEntity>> SWORD_HOST = ENTITY_TYPES.register(
            "sword_host",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.steel.SwordHostEntity>of(com.efkrdnz.magical.entity.steel.SwordHostEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(key("sword_host")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.steel.LongCutEntity>> LONG_CUT = ENTITY_TYPES.register(
            "long_cut",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.steel.LongCutEntity>of(com.efkrdnz.magical.entity.steel.LongCutEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(14)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(key("long_cut")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.steel.PincushionEntity>> PINCUSHION = ENTITY_TYPES.register(
            "pincushion",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.steel.PincushionEntity>of(com.efkrdnz.magical.entity.steel.PincushionEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(key("pincushion")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.steel.HurledWeaponEntity>> HURLED_WEAPON = ENTITY_TYPES.register(
            "hurled_weapon",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.steel.HurledWeaponEntity>of(com.efkrdnz.magical.entity.steel.HurledWeaponEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(4)
                    .noSave()
                    .noSummon()
                    .build(key("hurled_weapon")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.rend.TearEntity>> TEAR = ENTITY_TYPES.register(
            "tear",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.rend.TearEntity>of(com.efkrdnz.magical.entity.rend.TearEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(12)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build(key("tear")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.soul.PulledSoulEntity>> PULLED_SOUL = ENTITY_TYPES.register(
            "pulled_soul",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.soul.PulledSoulEntity>of(com.efkrdnz.magical.entity.soul.PulledSoulEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build(key("pulled_soul")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.soul.SoulGolemEntity>> SOUL_GOLEM = ENTITY_TYPES.register(
            "soul_golem",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.soul.SoulGolemEntity>of(com.efkrdnz.magical.entity.soul.SoulGolemEntity::new, MobCategory.MISC)
                    .sized(1.0F, 2.0F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .noSummon()
                    .build(key("soul_golem")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.puppet.BoulderEntity>> BOULDER = ENTITY_TYPES.register(
            "boulder",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.puppet.BoulderEntity>of(com.efkrdnz.magical.entity.puppet.BoulderEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSummon()
                    .build(key("boulder")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.puppet.CradleEntity>> CRADLE = ENTITY_TYPES.register(
            "cradle",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.puppet.CradleEntity>of(com.efkrdnz.magical.entity.puppet.CradleEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build(key("cradle")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.puppet.GreatPuppetEntity>> GREAT_PUPPET = ENTITY_TYPES.register(
            "great_puppet",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.puppet.GreatPuppetEntity>of(com.efkrdnz.magical.entity.puppet.GreatPuppetEntity::new, MobCategory.MISC)
                    .sized(2.0F, 4.0F)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build(key("great_puppet")));
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.apex.LastHourEntity>> LAST_HOUR = ENTITY_TYPES.register(
            "last_hour",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.apex.LastHourEntity>of(com.efkrdnz.magical.entity.apex.LastHourEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(12)
                    .updateInterval(10)
                    .noSave()
                    .noSummon()
                    .build(key("last_hour")));

    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.entity.primordial.PrimordialEntity>> PRIMORDIAL = ENTITY_TYPES.register(
            "primordial",
            () -> EntityType.Builder.<com.efkrdnz.magical.entity.primordial.PrimordialEntity>of(com.efkrdnz.magical.entity.primordial.PrimordialEntity::new, MobCategory.MISC)
                    .sized(1, 1).clientTrackingRange(32).updateInterval(2).noSave().noSummon().build(key("primordial")));

    /** A thrown shell of the Inscription Table: somebody's item, so it is kept. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.efkrdnz.magical.inscription.ThrownShellEntity>> THROWN_SHELL = ENTITY_TYPES.register(
            "thrown_shell",
            () -> EntityType.Builder.<com.efkrdnz.magical.inscription.ThrownShellEntity>of(com.efkrdnz.magical.inscription.ThrownShellEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).fireImmune().clientTrackingRange(6).updateInterval(2).noSummon().build(key("thrown_shell")));

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
    }

    private static ResourceKey<EntityType<?>> key(String path) {
        return ResourceKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, path));
    }
}

package com.efkrdnz.magical.client;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.DivineDividerWaveRenderer;
import com.efkrdnz.magical.client.renderer.FlareTriangleRenderer;
import com.efkrdnz.magical.client.renderer.MagicBarrageBeamRenderer;
import com.efkrdnz.magical.client.renderer.MagicBarrageFieldRenderer;
import com.efkrdnz.magical.client.renderer.MagicBarrageShotRenderer;
import com.efkrdnz.magical.client.renderer.AbyssalDischargeRenderer;
import com.efkrdnz.magical.client.renderer.AstralGateRenderer;
import com.efkrdnz.magical.client.renderer.AstralGateSpecialRenderer;
import com.efkrdnz.magical.client.renderer.AstralStepRenderer;
import com.efkrdnz.magical.client.renderer.ChronosEndRenderer;
import com.efkrdnz.magical.client.renderer.BlackFlameArcRenderer;
import com.efkrdnz.magical.client.renderer.BlackFlameBrandRenderer;
import com.efkrdnz.magical.client.renderer.BlackFlameFieldRenderer;
import com.efkrdnz.magical.client.renderer.BlackFlameProjectileRenderer;
import com.efkrdnz.magical.client.renderer.DimensionalGuillotineRenderer;
import com.efkrdnz.magical.client.renderer.GabrielHolyFieldRenderer;
import com.efkrdnz.magical.client.renderer.ForgeEffectRenderer;
import com.efkrdnz.magical.client.renderer.ForgeStrikeRenderer;
import com.efkrdnz.magical.client.renderer.forge.ForgeZoneRenderer;
import com.efkrdnz.magical.client.renderer.JudgementBeamRenderer;
import com.efkrdnz.magical.client.renderer.MagicCircleRenderer;
import com.efkrdnz.magical.client.renderer.MagicOpponentRenderer;
import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.SacrificialCoreRenderer;
import com.efkrdnz.magical.client.renderer.SacrificialCoreSpecialRenderer;
import com.efkrdnz.magical.client.screen.MagicPyramidScreen;
import com.efkrdnz.magical.client.screen.ArcaneWorkbenchScreen;
import com.efkrdnz.magical.client.screen.forge.BlacksmithForgeScreen;
import com.efkrdnz.magical.client.screen.GreedVaultScreen;
import com.efkrdnz.magical.client.screen.SpaceArsenalStorageScreen;
import com.efkrdnz.magical.client.screen.SpaceWalkerScreen;
import com.efkrdnz.magical.client.renderer.SkillClashEffectRenderer;
import com.efkrdnz.magical.client.renderer.SingularityRenderer;
import com.efkrdnz.magical.client.renderer.SoulBondRenderer;
import com.efkrdnz.magical.client.renderer.SovereignAegisRenderer;
import com.efkrdnz.magical.client.renderer.SpacePocketPortalRenderer;
import com.efkrdnz.magical.client.renderer.SpacePocketRoomEffectRenderer;
import com.efkrdnz.magical.client.renderer.SpaceSubspaceRenderer;
import com.efkrdnz.magical.client.renderer.SpaceSummonRenderer;
import com.efkrdnz.magical.client.renderer.SpacePortalRenderer;
import com.efkrdnz.magical.client.renderer.TowerAuraRenderer;
import com.efkrdnz.magical.entity.GabrielHolyFieldEntity;
import com.efkrdnz.magical.forge.ForgeMaterials;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicPassiveContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.network.MagicalNetwork;
import com.efkrdnz.magical.registry.MagicalBlockEntities;
import com.efkrdnz.magical.registry.MagicalEntities;
import com.efkrdnz.magical.registry.MagicalMenus;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class MagicalClientEvents {
    private MagicalClientEvents() {}

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(MagicalMenus.ARCANE_WORKBENCH.get(), ArcaneWorkbenchScreen::new);
        event.register(MagicalMenus.MAGIC_PYRAMID.get(), MagicPyramidScreen::new);
        event.register(MagicalMenus.GREED_VAULT.get(), GreedVaultScreen::new);
        event.register(MagicalMenus.SPACE_WALKER.get(), SpaceWalkerScreen::new);
        event.register(MagicalMenus.CLASS_SELECT.get(), com.efkrdnz.magical.client.screen.ClassSelectScreen::new);
        event.register(MagicalMenus.RACE_SELECT.get(), com.efkrdnz.magical.client.screen.RaceSelectScreen::new);
        event.register(MagicalMenus.CLASS_TREE.get(), com.efkrdnz.magical.client.screen.ClassTreeScreen::new);
        event.register(MagicalMenus.SPACE_ARSENAL_STORAGE.get(), SpaceArsenalStorageScreen::new);
        event.register(MagicalMenus.BLACKSMITH_FORGE.get(), BlacksmithForgeScreen::new);
        event.register(MagicalMenus.TRAINING_DUMMY.get(), com.efkrdnz.magical.client.screen.TrainingDummyScreen::new);
        event.register(MagicalMenus.SWORD_RACK.get(), com.efkrdnz.magical.client.screen.sword.SwordRackScreen::new);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        for (var mapping : MagicalKeyMappings.CAST_SLOTS) {
            event.register(mapping);
        }
        event.register(MagicalKeyMappings.OPEN_CODEX);
        event.register(MagicalKeyMappings.OPEN_WHEEL);
        event.register(MagicalKeyMappings.REFILL_BARRIER);
        event.register(MagicalKeyMappings.OPEN_GRIMOIRE);
        event.register(MagicalKeyMappings.HOLD_WHEEL);
        event.register(MagicalKeyMappings.WORK_INSCRIPTION);
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) {
        MagicalRenderTypes.registerShaders(event);
        com.efkrdnz.magical.client.renderer.fx.MagicalFxRenderTypes.registerShaders(event);
        com.efkrdnz.magical.client.renderer.primordial.PrimordialRenderTypes.registerShaders(event);
    }

    /** The mod's four tinted sprites, one class moving them four ways, and the sigil. See {@code MagicalParticles}. */
    @SubscribeEvent
    public static void registerParticleProviders(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) {
        event.registerSpecial(com.efkrdnz.magical.registry.MagicalParticles.DRACONIC_RING.get(),
                new com.efkrdnz.magical.client.particle.DraconicRingParticle.Provider());
        event.registerSpriteSet(com.efkrdnz.magical.registry.MagicalParticles.SIGIL.get(),
                com.efkrdnz.magical.client.particle.SigilParticle.Provider::new);
        event.registerSpriteSet(com.efkrdnz.magical.registry.MagicalParticles.RUNE.get(),
                sprites -> new com.efkrdnz.magical.client.particle.TintedSpriteParticle.Provider(sprites, com.efkrdnz.magical.client.particle.TintedSpriteParticle.Motion.RUNE));
        event.registerSpriteSet(com.efkrdnz.magical.registry.MagicalParticles.SHARD.get(),
                sprites -> new com.efkrdnz.magical.client.particle.TintedSpriteParticle.Provider(sprites, com.efkrdnz.magical.client.particle.TintedSpriteParticle.Motion.SHARD));
        event.registerSpriteSet(com.efkrdnz.magical.registry.MagicalParticles.MOTE.get(),
                sprites -> new com.efkrdnz.magical.client.particle.TintedSpriteParticle.Provider(sprites, com.efkrdnz.magical.client.particle.TintedSpriteParticle.Motion.MOTE));
        event.registerSpriteSet(com.efkrdnz.magical.registry.MagicalParticles.WISP.get(),
                sprites -> new com.efkrdnz.magical.client.particle.TintedSpriteParticle.Provider(sprites, com.efkrdnz.magical.client.particle.TintedSpriteParticle.Motion.WISP));
        event.registerSpriteSet(com.efkrdnz.magical.registry.MagicalParticles.NOTE.get(),
                sprites -> new com.efkrdnz.magical.client.particle.TintedSpriteParticle.Provider(sprites, com.efkrdnz.magical.client.particle.TintedSpriteParticle.Motion.NOTE));
        event.registerSpriteSet(com.efkrdnz.magical.registry.MagicalParticles.FEATHER.get(),
                sprites -> new com.efkrdnz.magical.client.particle.TintedSpriteParticle.Provider(sprites, com.efkrdnz.magical.client.particle.TintedSpriteParticle.Motion.FEATHER));
        event.registerSpriteSet(com.efkrdnz.magical.registry.MagicalParticles.FOLD_TEAR.get(),
                sprites -> new com.efkrdnz.magical.client.particle.TintedSpriteParticle.Provider(sprites, com.efkrdnz.magical.client.particle.TintedSpriteParticle.Motion.TEAR));
        event.registerSpriteSet(com.efkrdnz.magical.registry.MagicalParticles.FORGE_MATTER.get(),
                com.efkrdnz.magical.client.particle.ForgeMatterParticle.Provider::new);
    }

    @SubscribeEvent
    public static void registerRenderBuffers(net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent event) {
        com.efkrdnz.magical.client.renderer.fx.MagicalFxRenderTypes.registerRenderBuffers(event);
        com.efkrdnz.magical.client.renderer.MagicalRenderTypes.registerRenderBuffers(event);
    }

    @SubscribeEvent
    public static void onClientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(com.efkrdnz.magical.client.renderer.fx.FxTextures::register);
        event.enqueueWork(() -> com.efkrdnz.magical.entity.mind.FigmentEntity.clientSees =
                com.efkrdnz.magical.client.mind.ClientMind::sees);
        com.efkrdnz.magical.client.renderer.fx.paint.custom.MagicalPainters.register();
    }

    @SubscribeEvent
    public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "chronos_end"),
                new ChronosSkyEffects());
        event.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "tower_liminal"),
                new LiminalSkyEffects());
        event.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "torn_firmament"),
                new FirmamentSkyEffects());
    }

    @SubscribeEvent
    public static void registerSpecialModelRenderers(RegisterSpecialModelRendererEvent event) {
        event.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "sacrificial_core"),
                SacrificialCoreSpecialRenderer.Unbaked.MAP_CODEC);
        event.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "astral_gate"),
                AstralGateSpecialRenderer.Unbaked.MAP_CODEC);
    }

    @SubscribeEvent
    public static void registerSelectItemModelProperties(
            net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent event) {
        event.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "verse_type"),
                com.efkrdnz.magical.client.item.VerseTypeProperty.TYPE);
    }

    @SubscribeEvent
    public static void addReloadListeners(net.neoforged.neoforge.client.event.AddClientReloadListenersEvent event) {
        event.addListener(com.efkrdnz.magical.client.model.eldritch.EldritchModels.KEY,
                new com.efkrdnz.magical.client.model.eldritch.EldritchModels());
        event.addListener(com.efkrdnz.magical.client.model.golem.GolemModels.KEY,
                new com.efkrdnz.magical.client.model.golem.GolemModels());
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        com.efkrdnz.magical.client.inscription.WornPlates.add(event);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MagicalEntities.THROWN_SHELL.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(MagicalEntities.UNWAKING_GOD.get(), com.efkrdnz.magical.client.renderer.UnwakingGodRenderer::new);
        event.registerEntityRenderer(MagicalEntities.UNWAKING_COUNTER.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.FIGMENT.get(), com.efkrdnz.magical.client.mind.FigmentRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SLEEPER.get(), com.efkrdnz.magical.client.mind.SleeperRenderer::new);
        event.registerEntityRenderer(MagicalEntities.MAGIC_OPPONENT.get(), MagicOpponentRenderer::new);
        event.registerEntityRenderer(MagicalEntities.TRAINING_DUMMY.get(), com.efkrdnz.magical.client.renderer.TrainingDummyRenderer::new);
        event.registerEntityRenderer(MagicalEntities.GOLEM.get(), com.efkrdnz.magical.client.renderer.golem.GolemRenderer::new);
        event.registerEntityRenderer(MagicalEntities.GOLEM_TITAN.get(), com.efkrdnz.magical.client.renderer.golem.GolemRenderer::new);
        event.registerEntityRenderer(MagicalEntities.GOLEM_BOLT.get(), com.efkrdnz.magical.client.renderer.blast.GolemBoltRenderer::new);
        event.registerEntityRenderer(MagicalEntities.TRAINING_THREAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.EVENT_HORIZON.get(), com.efkrdnz.magical.client.renderer.apex.EventHorizonRenderer::new);
        event.registerEntityRenderer(MagicalEntities.FINAL_JUDGEMENT.get(), com.efkrdnz.magical.client.renderer.apex.FinalJudgementRenderer::new);
        event.registerEntityRenderer(MagicalEntities.CYCLONE.get(), com.efkrdnz.magical.client.renderer.apex.CycloneRenderer::new);
        event.registerEntityRenderer(MagicalEntities.CELESTIAL_MERIDIAN.get(), com.efkrdnz.magical.client.renderer.apex.MeridianRenderer::new);
        event.registerEntityRenderer(MagicalEntities.TEN_THOUSAND_YEARS.get(), com.efkrdnz.magical.client.renderer.apex.TenThousandYearsRenderer::new);
        // Ascension draws nothing of its own: what is seen is the world it lifts, and vanilla dust.
        event.registerEntityRenderer(MagicalEntities.ASCENSION.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.AIR_CRACK.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.AIR_SHATTER.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.THUNDERCLAP.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.HURLED_WEAPON.get(), com.efkrdnz.magical.client.swordhand.HurledWeaponRenderer::new);
        event.registerEntityRenderer(MagicalEntities.TEAR.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MagicalEntities.PRIMORDIAL.get(), com.efkrdnz.magical.client.renderer.primordial.PrimordialRenderer::new);
        event.registerEntityRenderer(MagicalEntities.LAST_HOUR.get(), com.efkrdnz.magical.client.renderer.apex.LastHourRenderer::new);
        event.registerEntityRenderer(MagicalEntities.BLACK_FLAME_PROJECTILE.get(), BlackFlameProjectileRenderer::new);
        event.registerEntityRenderer(MagicalEntities.DIVINE_DIVIDER_WAVE.get(), DivineDividerWaveRenderer::new);
        event.registerEntityRenderer(MagicalEntities.FLARE_TRIANGLE.get(), FlareTriangleRenderer::new);
        event.registerEntityRenderer(MagicalEntities.MAGIC_BARRAGE_FIELD.get(), MagicBarrageFieldRenderer::new);
        event.registerEntityRenderer(MagicalEntities.MAGIC_BARRAGE_SHOT.get(), MagicBarrageShotRenderer::new);
        event.registerEntityRenderer(MagicalEntities.MAGIC_BARRAGE_BEAM.get(), MagicBarrageBeamRenderer::new);
        event.registerEntityRenderer(MagicalEntities.BLACK_FLAME_FIELD.get(), BlackFlameFieldRenderer::new);
        event.registerEntityRenderer(MagicalEntities.BLACK_FLAME_ARC.get(), BlackFlameArcRenderer::new);
        event.registerEntityRenderer(MagicalEntities.BLACK_FLAME_BRAND.get(), BlackFlameBrandRenderer::new);
        event.registerEntityRenderer(MagicalEntities.ASCENDANT_VERDICT.get(), com.efkrdnz.magical.client.renderer.AscendantVerdictRenderer::new);
        event.registerEntityRenderer(MagicalEntities.MAGIC_CIRCLE_EFFECT.get(), MagicCircleRenderer::new);
        event.registerEntityRenderer(MagicalEntities.JUDGEMENT_BEAM.get(), JudgementBeamRenderer::new);
        event.registerEntityRenderer(MagicalEntities.GABRIEL_HOLY_FIELD.get(), GabrielHolyFieldRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SKILL_CLASH_EFFECT.get(), SkillClashEffectRenderer::new);
        event.registerEntityRenderer(MagicalEntities.ABYSSAL_DISCHARGE.get(), AbyssalDischargeRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SPACE_SUBSPACE.get(), SpaceSubspaceRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SPACE_SUMMON.get(), SpaceSummonRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SPACE_PORTAL.get(), SpacePortalRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SPACE_POCKET_PORTAL.get(), SpacePocketPortalRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SPACE_POCKET_ROOM_EFFECT.get(), SpacePocketRoomEffectRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SINGULARITY.get(), SingularityRenderer::new);
        event.registerEntityRenderer(MagicalEntities.DIMENSIONAL_GUILLOTINE.get(), DimensionalGuillotineRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SOUL_BOND.get(), SoulBondRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SOVEREIGN_AEGIS.get(), SovereignAegisRenderer::new);
        event.registerEntityRenderer(MagicalEntities.TOWER_AURA.get(), TowerAuraRenderer::new);
        event.registerEntityRenderer(MagicalEntities.UNSTABLE_CORE.get(), com.efkrdnz.magical.client.renderer.unstable.UnstableCoreRenderer::new);
        event.registerEntityRenderer(MagicalEntities.LACUNA_GLOBE.get(), com.efkrdnz.magical.client.renderer.lacuna.LacunaGlobeRenderer::new);
        event.registerEntityRenderer(MagicalEntities.LACUNA.get(), com.efkrdnz.magical.client.renderer.lacuna.LacunaRenderer::new);
        event.registerEntityRenderer(MagicalEntities.LACUNA_MONOLITH.get(), com.efkrdnz.magical.client.renderer.lacuna.LacunaMonolithRenderer::new);
        event.registerEntityRenderer(MagicalEntities.RIFT_SHARD.get(), com.efkrdnz.magical.client.renderer.rift.RiftShardRenderer::new);
        event.registerEntityRenderer(MagicalEntities.CONFLUENCE.get(), com.efkrdnz.magical.client.renderer.confluence.ConfluenceRenderer::new);
        event.registerEntityRenderer(MagicalEntities.MAGIC_EXPLOSION.get(), com.efkrdnz.magical.client.renderer.blast.MagicExplosionRenderer::new);
        event.registerEntityRenderer(MagicalEntities.FORGE_STRIKE.get(), ForgeStrikeRenderer::new);
        event.registerEntityRenderer(MagicalEntities.FORGE_EFFECT.get(), ForgeEffectRenderer::new);
        event.registerEntityRenderer(MagicalEntities.FORGE_ZONE.get(), ForgeZoneRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SPELL_EFFECT.get(), com.efkrdnz.magical.client.renderer.fx.ProfileRendererShell::new);
        event.registerEntityRenderer(MagicalEntities.BLOOD_HARVEST.get(), com.efkrdnz.magical.client.renderer.BloodHarvestRenderer::new);
        event.registerEntityRenderer(MagicalEntities.ELDRITCH_CONSTRUCT.get(), com.efkrdnz.magical.client.renderer.eldritch.EldritchConstructRenderer::new);
        event.registerEntityRenderer(MagicalEntities.VERSE_BODY.get(), com.efkrdnz.magical.client.renderer.verse.VerseBodyRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SOUND_NOTE.get(), com.efkrdnz.magical.client.renderer.sound.SoundNoteRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SWORD_ARRAY.get(), com.efkrdnz.magical.client.renderer.sword.SwordArrayRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SWORD_BLADE.get(), com.efkrdnz.magical.client.renderer.sword.SwordBladeRenderer::new);
        event.registerEntityRenderer(MagicalEntities.SOLID_CONSTRUCT.get(), com.efkrdnz.magical.client.renderer.fx.ProfileRendererShell::new);
        event.registerEntityRenderer(MagicalEntities.THROWN_SPELL.get(), com.efkrdnz.magical.client.renderer.fx.ProfileRendererShell::new);
        event.registerEntityRenderer(MagicalEntities.ROLLING_BODY.get(), com.efkrdnz.magical.client.renderer.fx.ProfileRendererShell::new);
        event.registerEntityRenderer(MagicalEntities.EFFIGY.get(), com.efkrdnz.magical.client.renderer.fx.ProfileRendererShell::new);
        event.registerEntityRenderer(MagicalEntities.SPIRIT_WOLF.get(), com.efkrdnz.magical.client.renderer.fx.ProfileRendererShell::new);
        event.registerEntityRenderer(MagicalEntities.POLYMORPH_SHELL.get(), com.efkrdnz.magical.client.renderer.fx.ProfileRendererShell::new);
        event.registerEntityRenderer(MagicalEntities.WRENCHED_ITEM.get(), com.efkrdnz.magical.client.renderer.fx.WrenchedItemRenderer::new);
        event.registerBlockEntityRenderer(MagicalBlockEntities.ASTRAL_GATE.get(), AstralGateRenderer::new);
        event.registerBlockEntityRenderer(MagicalBlockEntities.INSCRIBED_SLAB.get(), com.efkrdnz.magical.client.inscription.InscribedSlabRenderer::new);
        event.registerBlockEntityRenderer(MagicalBlockEntities.MACHINE.get(), com.efkrdnz.magical.client.inscription.MachineRenderer::new);
        event.registerBlockEntityRenderer(MagicalBlockEntities.MANA_CELL.get(), com.efkrdnz.magical.client.machine.ManaCellRenderer::new);
        event.registerBlockEntityRenderer(MagicalBlockEntities.NEBULA_VEIL.get(), com.efkrdnz.magical.client.renderer.NebulaVeilRenderer::new);
        event.registerBlockEntityRenderer(MagicalBlockEntities.SACRIFICIAL_CORE.get(), SacrificialCoreRenderer::new);
    }

    @EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
    public static final class Hud {
        private static final float FLIGHT_FADE_SPEED = 0.08F;
        // Looking past this pitch (degrees below the horizon) thins the flight circle so the ground shows.
        private static final float FLIGHT_LOOK_DOWN_PITCH = 45.0F;
        private static final float FLIGHT_LOOK_DOWN_OPACITY = 0.35F;
        private static float manaFlightFade;
        private static Vec3 lastManaFlightPosition = Vec3.ZERO;

        private Hud() {}

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft minecraft = Minecraft.getInstance();
            ClientUnwakingEncounter.tick(minecraft);
            if (minecraft.player == null || minecraft.screen != null) {
                ClientCounterPrompt.tickAndConsumeWheel(minecraft, false);
                MagicWheelOverlay.tick(minecraft, false);
                if (SpaceManipulationOverlay.active()) {
                    SpaceManipulationOverlay.finish();
                }
                if (FractureOverlay.active()) {
                    FractureOverlay.finish();
                }
                if (CausalAnchorOverlay.active()) {
                    // Cancelled rather than finished: a screen opening over the hold is not the
                    // wielder choosing a body, and spending the Mark on whatever the rail happened
                    // to be resting on would be the exact fumble the hold exists to prevent.
                    CausalAnchorOverlay.cancel();
                }
                if (SwordStanceOverlay.isActive()) {
                    // Cancelled rather than released, for the Causal Anchor's reason: a screen
                    // opening over the picker is not the wielder letting go, and a release takes
                    // whatever the row happened to be resting on, which starts a clock.
                    SwordStanceOverlay.cancel();
                }
                FirstPersonEffects.tick(minecraft);
                com.efkrdnz.magical.client.fx.TransientVisuals.tick();
                com.efkrdnz.magical.client.inscription.ClientInscriptions.tick(minecraft);
                com.efkrdnz.magical.client.fx.SpellParticles.tick();
                if (minecraft.level != null && !minecraft.isPaused()) {
                    com.efkrdnz.magical.client.fx.SpellAccents.tickTrails(minecraft.level);
                }
                // Still ticked with a screen open: it drops any pending press or running charge
                // rather than firing it the moment the screen closes.
                ForgeComboInput.tick(minecraft);
                com.efkrdnz.magical.client.inscription.InscriptionInput.tick(minecraft);
                com.efkrdnz.magical.client.hud.HudState.tick(minecraft);
                return;
            }
            FirstPersonEffects.tick(minecraft);
            com.efkrdnz.magical.client.fx.TransientVisuals.tick();
            com.efkrdnz.magical.client.inscription.ClientInscriptions.tick(minecraft);
            com.efkrdnz.magical.client.fx.SpellParticles.tick();
            if (minecraft.level != null && !minecraft.isPaused()) {
                com.efkrdnz.magical.client.fx.SpellAccents.tickTrails(minecraft.level);
            }
            ClientStatusState.tick(minecraft);
            com.efkrdnz.magical.client.hud.ClientCooldowns.tick(minecraft);
            GenericHoldInput.tick(minecraft);
            ForgeComboInput.tick(minecraft);
            com.efkrdnz.magical.client.inscription.InscriptionInput.tick(minecraft);
            for (int i = 0; i < MagicalKeyMappings.CAST_SLOTS.length; i++) {
                if (MagicBarrageInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // Circle Arsenal uses hold/release instead of press-to-cast.
                    }
                    continue;
                }
                if (SpaceAuthorityInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // Authority skills use hold/release instead of press-to-cast.
                    }
                    continue;
                }
                if (ChaosAuthorityInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // A Fracture is five gates read left to right, not a press.
                    }
                    continue;
                }
                if (com.efkrdnz.magical.client.mind.DaydreamInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // Daydream is a toggle the client owns; nothing is cast.
                    }
                    continue;
                }
                if (CausalityAuthorityInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // A Mark is chosen off the bodies in reach, not taken off the crosshair.
                    }
                    continue;
                }
                if (SwordStanceInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // A stance is chosen and released; the press that opened it is not a cast.
                    }
                    continue;
                }
                if (SpaceOffenseInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // Spatial Arsenal uses hold/release subskill selection.
                    }
                    continue;
                }
                if (SoulVowInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // Soul Vow uses hold/release subskill selection.
                    }
                    continue;
                }
                if (SovereignAegisInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // Sovereign Aegis uses hold/release subskill selection.
                    }
                    continue;
                }
                if (BlackFlamesInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // Black Flames uses hold/release subskill selection.
                    }
                    continue;
                }
                if (BloodShapeInput.tickSlot(minecraft, i)) {
                    while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                        // Blood Manipulation fires on a number press, never on the ability key.
                    }
                    continue;
                }
                while (MagicalKeyMappings.CAST_SLOTS[i].consumeClick()) {
                    MagicalNetwork.sendCastRequest(i, minecraft.player != null && minecraft.player.isShiftKeyDown());
                }
            }
            while (MagicalKeyMappings.OPEN_CODEX.consumeClick()) {
                MagicalNetwork.sendOpenCodexRequest();
            }
            // The parry gets the key first and consumes it on the press that answers a prompt, so
            // the switcher cannot open during a counter window. That ordering is the whole reason
            // one key can serve both.
            boolean counterConsumesWheel = ClientCounterPrompt.tickAndConsumeWheel(minecraft, MagicalKeyMappings.OPEN_WHEEL.isDown());
            MagicWheelOverlay.tick(minecraft, counterConsumesWheel ? false : MagicalKeyMappings.OPEN_WHEEL.isDown());
            while (MagicalKeyMappings.REFILL_BARRIER.consumeClick()) {
                MagicalNetwork.sendBarrierRefillRequest();
            }
            // The screen reads only the synced state, so the client opens it on its own.
            while (MagicalKeyMappings.OPEN_GRIMOIRE.consumeClick()) {
                com.efkrdnz.magical.client.screen.grimoire.GrimoireScreen.open();
            }
            // Last, after every input handler, so the snapshot sees this tick's charge and holds.
            com.efkrdnz.magical.client.hud.HudState.tick(minecraft);
        }

        @SubscribeEvent
        public static void renderLevelOverlays(RenderLevelStageEvent event) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.level == null) {
                return;
            }
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
                renderHolyFieldsBeforeEntities(event, minecraft);
                com.efkrdnz.magical.client.fx.TransientVisuals.renderThroughTerrain(event, minecraft);
                com.efkrdnz.magical.client.renderer.causality.AnchorMarkRenderer.render(event, minecraft);
                com.efkrdnz.magical.client.mind.BeliefSightRenderer.render(event, minecraft);
                return;
            }
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
                com.efkrdnz.magical.client.kinesis.finish.FinishRenderer.bodies(event, minecraft);
                return;
            }
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                com.efkrdnz.magical.client.mind.IllusionRenderer.render(event, minecraft);
                com.efkrdnz.magical.client.mind.DraftRenderer.render(event, minecraft);
                com.efkrdnz.magical.client.mind.FlawRenderer.render(event, minecraft);
                return;
            }
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
                return;
            }
            AstralStepRenderer.render(event, minecraft);
            ChronosEndRenderer.render(event, minecraft);
            com.efkrdnz.magical.client.fx.TransientVisuals.render(event, minecraft);
            com.efkrdnz.magical.client.kinesis.GhostHandRenderer.render(event, minecraft);
            {
                Vec3 cameraPosition = event.getCamera().getPosition();
                float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
                event.getPoseStack().pushPose();
                com.efkrdnz.magical.client.fx.SpellParticles.render(event.getPoseStack(), minecraft.renderBuffers().bufferSource(), event.getCamera(), partial);
                event.getPoseStack().popPose();
            }
            if (minecraft.options.hideGui) {
                return;
            }
            MagicBarrageInput.renderPreview(event, minecraft);
            PlayerMagicState data = ClientMagicState.get();
            float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            boolean vanillaFlight = minecraft.player.isCreative() || minecraft.player.isSpectator();
            boolean activeFlight = !vanillaFlight && data.isPassiveEnabled(MagicPassiveContent.MANA_FLIGHT.id()) && minecraft.player.getAbilities().flying;
            if (activeFlight) {
                manaFlightFade = Math.min(1.0F, manaFlightFade + FLIGHT_FADE_SPEED);
                lastManaFlightPosition = minecraft.player.getPosition(partialTick);
            } else {
                manaFlightFade = Math.max(0.0F, manaFlightFade - FLIGHT_FADE_SPEED);
                if (manaFlightFade <= 0.0F) {
                    return;
                }
            }
            Vec3 cameraPosition = event.getCamera().getPosition();
            event.getPoseStack().pushPose();
            event.getPoseStack().translate(lastManaFlightPosition.x - cameraPosition.x, lastManaFlightPosition.y - cameraPosition.y + 0.08D, lastManaFlightPosition.z - cameraPosition.z);
            MultiBufferSource.BufferSource buffer = minecraft.renderBuffers().bufferSource();
            float easedFade = manaFlightFade * manaFlightFade * (3.0F - 2.0F * manaFlightFade);
            boolean lookingDown = activeFlight && minecraft.player.getViewXRot(partialTick) > FLIGHT_LOOK_DOWN_PITCH;
            float opacity = 0.88F * easedFade * (lookingDown ? FLIGHT_LOOK_DOWN_OPACITY : 1.0F);
            MagicCircleRenderer.renderManaFlightCircle(event.getPoseStack(), buffer, 0.8F + easedFade * 0.08F, opacity, minecraft.player.tickCount + partialTick, lookingDown);
            buffer.endBatch();
            event.getPoseStack().popPose();
        }

        private static void renderHolyFieldsBeforeEntities(RenderLevelStageEvent event, Minecraft minecraft) {
            Vec3 cameraPosition = event.getCamera().getPosition();
            float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            MultiBufferSource.BufferSource buffer = minecraft.renderBuffers().bufferSource();
            boolean rendered = false;
            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (!(entity instanceof GabrielHolyFieldEntity field) || !field.shouldRender(cameraPosition.x, cameraPosition.y, cameraPosition.z)) {
                    continue;
                }
                double extent = Math.max(10.0D, field.radius() * 3.0D + 5.0D);
                if (!event.getFrustum().isVisible(new net.minecraft.world.phys.AABB(
                        field.getX() - extent, field.getY() - 1.0D, field.getZ() - extent,
                        field.getX() + extent, field.getY() + 24.0D, field.getZ() + extent))) {
                    continue;
                }
                GabrielHolyFieldRenderer.renderThroughBlocksBeforeEntities(field, event.getPoseStack(), buffer, cameraPosition, partialTick);
                rendered = true;
            }
            if (rendered) {
                buffer.endBatch(MagicalRenderTypes.magicCircle());
            }
        }

        @SubscribeEvent
        public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
            FirstPersonEffects.applyCamera(event);
            ChronosEndRenderer.applyCutShake(event);
        }

        @SubscribeEvent
        public static void onFov(ViewportEvent.ComputeFov event) {
            FirstPersonEffects.applyFov(event);
        }

        @SubscribeEvent
        public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
            if (dispatchScroll(event.getScrollDeltaY())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onMouseButton(InputEvent.MouseButton.Pre event) {
            if (dispatchMouseButton(event.getButton(), event.getAction())) {
                event.setCanceled(true);
            }
        }

        /**
         * Offers a wheel turn to every hold overlay, first one to claim it wins.
         *
         * <p>Split out of the event handler so the capture harness can drive the same chain: a hold
         * overlay is a scroll and two buttons, and until this existed a capture could only ever
         * photograph its opening state.
         */
        public static boolean dispatchScroll(double scrollDeltaY) {
            return com.efkrdnz.magical.client.mind.DaydreamMode.handleScroll(scrollDeltaY)
                    || com.efkrdnz.magical.client.kinesis.KinesisGestureInput.handleScroll(scrollDeltaY)
                    || SovereignAegisInput.handleScroll(scrollDeltaY)
                    || BlackFlamesInput.handleScroll(scrollDeltaY)
                    || SpaceOffenseInput.handleScroll(scrollDeltaY)
                    || SoulVowInput.handleScroll(scrollDeltaY)
                    || SpaceManipulationOverlay.handleScroll(scrollDeltaY)
                    || FractureOverlay.handleScroll(scrollDeltaY)
                    || CausalAnchorOverlay.handleScroll(scrollDeltaY)
                    || SwordStanceOverlay.handleScroll(scrollDeltaY)
                    || MagicWheelOverlay.handleScroll(scrollDeltaY);
        }

        /** The same for a mouse button, in the same order the event handler used. */
        public static boolean dispatchMouseButton(int button, int action) {
            return com.efkrdnz.magical.client.mind.DaydreamMode.handleMouseButton(button, action)
                    || CausalAnchorOverlay.handleMouseButton(button, action)
                    || FractureOverlay.handleMouseButton(button, action)
                    || SpaceManipulationOverlay.handleMouseButton(button, action)
                    || SwordStanceOverlay.handleMouse(button, action)
                    || com.efkrdnz.magical.client.kinesis.KinesisGestureInput.handleMouseButton(button, action)
                    // Last, because it claims a bare click rather than one inside an overlay: every
                    // hold above owns the mouse while it is open, and One Blade's two presses are
                    // only ever offered a button no open overlay wanted.
                    || dispatchOneBladeStrike(button, action);
        }

        /**
         * The fused blade's two presses, while the One Blade key is still held.
         *
         * <p>One Blade is the only skill in the kit whose <em>use</em> is a mouse button: the hold
         * forms the greatsword and the clicks are the slash and the blast. There is no client-side
         * record of the fusion at all - {@code OneBladeSkill}'s map lives on the server - so this
         * asks the only question a client can answer honestly, "is the key that carries One Blade
         * down right now", and lets the server refuse everything else. A click that arrives with no
         * fusion behind it does nothing and costs nothing: {@code slash} and {@code blast} both
         * return false on an absent or unformed {@code Fusion} before they look at mana.
         *
         * <p>The click is cancelled either way, because a swing that also mined the block in front
         * of the wielder while they were cutting with a nine-block sword is the worse failure.
         */
        private static boolean dispatchOneBladeStrike(int button, int action) {
            if (action != org.lwjgl.glfw.GLFW.GLFW_PRESS) {
                return false;
            }
            boolean right = button == org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;
            if (!right && button != org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                return false;
            }
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.screen != null || !oneBladeHeld()) {
                return false;
            }
            // Right is the sneak-press by hand, so the blast is reachable without crouching in the
            // middle of a fight; sneaking with the left button is the spec's own wording.
            MagicalNetwork.sendOneBladeStrike(right || minecraft.player.isShiftKeyDown());
            return true;
        }

        /** True while a loadout slot carrying One Blade has its key down. */
        private static boolean oneBladeHeld() {
            for (int slot = 0; slot < MagicalKeyMappings.CAST_SLOTS.length; slot++) {
                if (MagicContent.ONE_BLADE.id().equals(ClientMagicState.get().equippedSkill(slot))
                        && MagicalKeyMappings.CAST_SLOTS[slot].isDown()) {
                    return true;
                }
            }
            return false;
        }


        // The number row is claimed in MagicalHotbarGuard, on ClientTickEvent.Pre. It used to be
        // taken here on InputEvent.Key, which cannot suppress the press: the click is already
        // queued on the mapping by the time the event fires, so the hotbar moved anyway.

        @SubscribeEvent
        public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
            Minecraft minecraft = Minecraft.getInstance();
            if (!event.isAttack() || event.getHand() != InteractionHand.MAIN_HAND || minecraft.player == null || minecraft.screen != null) {
                return;
            }
            com.efkrdnz.magical.client.inscription.InscriptionInput.onAttack();
            ItemStack held = minecraft.player.getMainHandItem();
            if (!ForgeMaterials.isForgeable(held)) {
                return;
            }
            if (ClientMagicState.get().hasBlackFlamesImbue() && held.getItem() instanceof SwordItem) {
                MagicalNetwork.sendBlackFlamesSwing();
            }
            // A forged weapon turns this press into the next step of its combo. Nothing is cancelled:
            // the click still swings, mines or misses exactly as vanilla decides, and an unforged
            // weapon never gets past the check inside ForgeComboInput.
            ForgeComboInput.onAttackKeyTriggered(minecraft);
        }
    }
}

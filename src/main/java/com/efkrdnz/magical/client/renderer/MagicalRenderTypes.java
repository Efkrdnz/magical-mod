package com.efkrdnz.magical.client.renderer;

import com.efkrdnz.magical.MagicalMod;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

public final class MagicalRenderTypes {
    private static final ShaderProgram SINGULARITY_LENS_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_singularity_lens"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram EVENT_HORIZON_FIELD_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_event_horizon_field"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram STELLAR_GLOW_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_stellar_glow"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram WHITE_HOLE_WAVE_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_white_hole_wave"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram SPATIAL_RIFT_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_spatial_rift"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram ASTRAL_STEP_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_astral_step"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram ASTRAL_GATE_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_astral_gate"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram NEBULA_VEIL_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_nebula_veil"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram MANA_FLOW_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_mana_flow"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram LACUNA_WALL_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_lacuna_wall"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram UNSTABLE_CORE_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_unstable_core"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram RIFT_SHARD_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_rift_shard"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram RIFT_CORONA_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_rift_corona"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram CONFLUENCE_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_confluence"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram BLAST_GLOW_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_blast_glow"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram BLAST_SMOKE_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_blast_smoke"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram SACRIFICIAL_CORE_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_sacrificial_core"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram TOWER_AURA_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_tower_aura"),
            MagicalVertexFormats.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram CHRONO_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_chrono"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram CHRONO_VORTEX_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_chrono_vortex"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram CHRONO_RIFT_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_chrono_rift"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram CHRONO_CLOCK_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_chrono_clock"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram FUSION_ORB_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_fusion_orb"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram FUSION_BEAM_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_fusion_beam"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram FORGE_IMPACT_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_forge_impact"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static final ShaderProgram MAGICAL_TOOLTIP_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_magical_tooltip"),
            DefaultVertexFormat.POSITION_TEX_COLOR,
            ShaderDefines.EMPTY);
    private static RenderType singularityLens;
    private static RenderType eventHorizonField;
    private static RenderType stellarGlow;
    private static RenderType whiteHoleWave;
    private static RenderType spatialRift;
    private static RenderType magicCircle;
    private static RenderType astralStep;
    private static RenderType astralGate;
    private static RenderType sacrificialCore;
    private static RenderType nebulaVeil;
    private static RenderType unstableCore;
    private static RenderType lacunaSky;
    private static RenderType lacunaGlass;
    private static RenderType manaFlow;
    private static RenderType riftShard;
    private static RenderType riftCorona;
    private static RenderType confluence;
    private static RenderType blastGlow;
    private static RenderType blastSmoke;
    private static RenderType towerAura;
    private static RenderType chrono;
    private static RenderType chronoVortex;
    private static RenderType chronoRift;
    private static RenderType chronoClock;
    private static RenderType fusionOrb;
    private static RenderType fusionBeam;
    /** The generated smear atlas every forged blade is painted from: scripts/forge-sprites.py. */
    private static final ResourceLocation FORGE_SMEAR =
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/effect/forge_smear.png");
    private static RenderType forgeSmear;
    private static RenderType forgeGlint;
    private static RenderType forgeImpact;
    private static RenderType magicalTooltip;

    private MagicalRenderTypes() {}

    public static void registerShaders(RegisterShadersEvent event) {
        event.registerShader(SINGULARITY_LENS_PROGRAM);
        event.registerShader(SPATIAL_RIFT_PROGRAM);
        event.registerShader(EVENT_HORIZON_FIELD_PROGRAM);
        event.registerShader(STELLAR_GLOW_PROGRAM);
        event.registerShader(WHITE_HOLE_WAVE_PROGRAM);
        event.registerShader(ASTRAL_STEP_PROGRAM);
        event.registerShader(ASTRAL_GATE_PROGRAM);
        event.registerShader(NEBULA_VEIL_PROGRAM);
        event.registerShader(UNSTABLE_CORE_PROGRAM);
        event.registerShader(LACUNA_WALL_PROGRAM);
        event.registerShader(MANA_FLOW_PROGRAM);
        event.registerShader(RIFT_SHARD_PROGRAM);
        event.registerShader(RIFT_CORONA_PROGRAM);
        event.registerShader(CONFLUENCE_PROGRAM);
        event.registerShader(BLAST_GLOW_PROGRAM);
        event.registerShader(BLAST_SMOKE_PROGRAM);
        com.efkrdnz.magical.client.renderer.blast.BlastShock.registerShaders(event);
        event.registerShader(SACRIFICIAL_CORE_PROGRAM);
        event.registerShader(TOWER_AURA_PROGRAM);
        event.registerShader(CHRONO_PROGRAM);
        event.registerShader(CHRONO_VORTEX_PROGRAM);
        event.registerShader(CHRONO_RIFT_PROGRAM);
        event.registerShader(CHRONO_CLOCK_PROGRAM);
        event.registerShader(FUSION_ORB_PROGRAM);
        event.registerShader(FUSION_BEAM_PROGRAM);
        event.registerShader(FORGE_IMPACT_PROGRAM);
        event.registerShader(MAGICAL_TOOLTIP_PROGRAM);
        com.efkrdnz.magical.client.rend.RendRenderer.registerShaders(event);
        com.efkrdnz.magical.client.soul.SpiritSight.registerShaders(event);
        com.efkrdnz.magical.client.soul.SoulSightRenderer.registerShaders(event);
        com.efkrdnz.magical.client.resound.ResoundScene.registerShaders(event);
        com.efkrdnz.magical.client.swordhand.SlitRenderer.registerShaders(event);
        com.efkrdnz.magical.client.puppet.StrandRenderer.registerShaders(event);
    }

    public static RenderType singularityLens() {
        if (singularityLens == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(SINGULARITY_LENS_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            singularityLens = RenderType.create(
                    "magical_singularity_lens",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    state);
        }
        return singularityLens;
    }

    public static RenderType spatialRift() {
        if (spatialRift == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(SPATIAL_RIFT_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            spatialRift = RenderType.create(
                    "magical_spatial_rift",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    state);
        }
        return spatialRift;
    }

    public static RenderType magicCircle() {
        if (magicCircle == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            magicCircle = RenderType.create(
                    "magical_magic_circle",
                    DefaultVertexFormat.POSITION_COLOR,
                    VertexFormat.Mode.QUADS,
                    3072,
                    false,
                    true,
                    state);
        }
        return magicCircle;
    }

    public static RenderType astralStep() {
        if (astralStep == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(ASTRAL_STEP_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            astralStep = RenderType.create(
                    "magical_astral_step",
                    MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    4096,
                    false,
                    true,
                    state);
        }
        return astralStep;
    }

    /**
     * The Nebula Veil's faces: opaque and depth-writing, because a veil is a solid block, back
     * faces culled (every face winds outward, VeilFaces.drawOrder), and lit by nothing but itself. Its shader state hands the shader the player and a clock every
     * time it binds (NebulaVeilShaderState), which a replay after an Iris pack binds afresh too;
     * its format is the mod's own, which Iris leaves alone.
     */
    public static RenderType nebulaVeil() {
        if (nebulaVeil == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new NebulaVeilShaderState(NEBULA_VEIL_PROGRAM))
                    .setCullState(RenderStateShard.CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .createCompositeState(false);
            nebulaVeil = RenderType.create(
                    "magical_nebula_veil",
                    MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    false,
                    state);
        }
        return nebulaVeil;
    }

    /**
     * The Unstable Core: additive light, depth-tested so the world still hides it but never
     * depth-writing, so its layers show through one another, which is half of why it reads as
     * impossible. On the mod's own format, for Iris (DeferredWorldShaders).
     */
    /**
     * Mana in a machine (a cell's column, a turret's orb and thread): additive, depth-tested and never
     * depth-writing, on the mod's own format for Iris (DeferredWorldShaders).
     */
    public static RenderType manaFlow() {
        if (manaFlow == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(MANA_FLOW_PROGRAM))
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            manaFlow = RenderType.create("magical_mana_flow", MagicalVertexFormats.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1024, false, false,
                    state);
        }
        return manaFlow;
    }

    /**
     * The Lacuna's globe seen from inside: an opaque sky that writes depth, so whatever stands
     * outside the globe, terrain or body, is hidden behind it while what is inside draws over it.
     */
    public static RenderType lacunaSky() {
        if (lacunaSky == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new com.efkrdnz.magical.client.renderer.lacuna.LacunaShaderState(LACUNA_WALL_PROGRAM))
                    .setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .createCompositeState(false);
            lacunaSky = RenderType.create("magical_lacuna_sky", MagicalVertexFormats.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS,
                    262144, false, false, state);
        }
        return lacunaSky;
    }

    /** The Lacuna's globe seen from outside: glass round a world in miniature, premultiplied. */
    public static RenderType lacunaGlass() {
        if (lacunaGlass == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new com.efkrdnz.magical.client.renderer.lacuna.LacunaShaderState(LACUNA_WALL_PROGRAM))
                    .setTransparencyState(new RenderStateShard.TransparencyStateShard("magical_lacuna_premultiplied", () -> {
                        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(
                                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                    }, () -> {
                        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
                        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
                    }))
                    .setCullState(RenderStateShard.CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            lacunaGlass = RenderType.create("magical_lacuna_glass", MagicalVertexFormats.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS,
                    262144, false, true, state);
        }
        return lacunaGlass;
    }

    public static RenderType unstableCore() {
        if (unstableCore == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(UNSTABLE_CORE_PROGRAM))
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            unstableCore = RenderType.create(
                    "magical_unstable_core",
                    MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    2048,
                    false,
                    false,
                    state);
        }
        return unstableCore;
    }

    /**
     * The Rift Shard's crystals: opaque, depth-writing facets wound outward with back faces culled,
     * the prism inside read off the screen (rendertype_rift_shard.fsh). On the mod's own format.
     */
    public static RenderType riftShard() {
        if (riftShard == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(RIFT_SHARD_PROGRAM))
                    .setCullState(RenderStateShard.CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .createCompositeState(false);
            riftShard = RenderType.create("magical_rift_shard", MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS, 1024, false, false, state);
        }
        return riftShard;
    }

    /** The Rift Shard's corona: additive fins off its silhouette, depth-tested, never depth-writing. */
    public static RenderType riftCorona() {
        if (riftCorona == null) {
            riftCorona = additiveEffect("magical_rift_corona", RIFT_CORONA_PROGRAM, 1024);
        }
        return riftCorona;
    }

    /** The Confluence's orbs, heart, trails, shells and jets: additive, depth-tested, never depth-writing. */
    public static RenderType confluence() {
        if (confluence == null) {
            confluence = additiveEffect("magical_confluence", CONFLUENCE_PROGRAM, 4096);
        }
        return confluence;
    }

    /** A magical explosion's light: flash, fireball, shock, rays, glyphs, pillar. Additive, depth-tested, never depth-writing. */
    public static RenderType blastGlow() {
        if (blastGlow == null) {
            blastGlow = additiveEffect("magical_blast_glow", BLAST_GLOW_PROGRAM, 8192);
        }
        return blastGlow;
    }

    /** A magical explosion's cloud, spray and dust: alpha-blended, so it may be dark; depth-tested, never depth-writing. */
    public static RenderType blastSmoke() {
        if (blastSmoke == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(BLAST_SMOKE_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            blastSmoke = RenderType.create("magical_blast_smoke", MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS, 8192, false, true, state);
        }
        return blastSmoke;
    }

    private static RenderType additiveEffect(String name, ShaderProgram program, int bufferSize) {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
                .setShaderState(new RenderStateShard.ShaderStateShard(program))
                .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                .setCullState(RenderStateShard.NO_CULL)
                .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                .setOverlayState(RenderStateShard.NO_OVERLAY)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .createCompositeState(false);
        return RenderType.create(name, MagicalVertexFormats.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, bufferSize, false, false, state);
    }

    public static RenderType astralGate() {
        if (astralGate == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(ASTRAL_GATE_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            astralGate = RenderType.create(
                    "magical_astral_gate",
                    MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    2048,
                    false,
                    true,
                    state);
        }
        return astralGate;
    }

    public static RenderType sacrificialCore() {
        if (sacrificialCore == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(SACRIFICIAL_CORE_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            sacrificialCore = RenderType.create(
                    "magical_sacrificial_core",
                    MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    2048,
                    false,
                    true,
                    state);
        }
        return sacrificialCore;
    }

    public static RenderType towerAura() {
        if (towerAura == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(TOWER_AURA_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            towerAura = RenderType.create(
                    "magical_tower_aura",
                    MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    8192,
                    false,
                    true,
                    state);
        }
        return towerAura;
    }

    private static final RenderType UNWAKING_SURFACE = RenderType.create("magical_unwaking_surface",
            DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,16384,false,true,
            RenderType.CompositeState.builder().setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY).setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).createCompositeState(false));
    public static RenderType unwakingSurface() { return UNWAKING_SURFACE; }

    public static RenderType chrono() {
        if (chrono == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(CHRONO_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            chrono = RenderType.create(
                    "magical_chrono",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    16384,
                    false,
                    true,
                    state);
        }
        return chrono;
    }

    public static RenderType chronoVortex() {
        if (chronoVortex == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(CHRONO_VORTEX_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            chronoVortex = RenderType.create(
                    "magical_chrono_vortex",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    true,
                    state);
        }
        return chronoVortex;
    }

    public static RenderType chronoRift() {
        if (chronoRift == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(CHRONO_RIFT_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            chronoRift = RenderType.create(
                    "magical_chrono_rift",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    true,
                    state);
        }
        return chronoRift;
    }

    /** Additive radial energy glow (orbs, cores, shards, sparks). */
    public static RenderType fusionOrb() {
        if (fusionOrb == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(FUSION_ORB_PROGRAM))
                    .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            fusionOrb = RenderType.create(
                    "magical_fusion_orb",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    8192,
                    false,
                    true,
                    state);
        }
        return fusionOrb;
    }

    /** Additive longitudinal energy tube (beams, trails, arcs, rings, pillars). */
    public static RenderType fusionBeam() {
        if (fusionBeam == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(FUSION_BEAM_PROGRAM))
                    .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            fusionBeam = RenderType.create(
                    "magical_fusion_beam",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    16384,
                    false,
                    true,
                    state);
        }
        return fusionBeam;
    }

    /**
     * A forged blade as matter: the smear atlas on vanilla's own textured shader, blended
     * translucently, so a blade keeps its hue over daylight and a dark element reads as dark
     * rather than vanishing the way anything additive does.
     */
    public static RenderType forgeSmear() {
        if (forgeSmear == null) {
            forgeSmear = forgeAtlas("magical_forge_smear", RenderStateShard.TRANSLUCENT_TRANSPARENCY, true);
        }
        return forgeSmear;
    }

    /**
     * The light a lit blade gives off: the same atlas, blended additively, carrying only the hot lip
     * of the element that glows. Flushed after the smear, so it lands on top of it.
     */
    public static RenderType forgeGlint() {
        if (forgeGlint == null) {
            forgeGlint = forgeAtlas("magical_forge_glint", RenderStateShard.LIGHTNING_TRANSPARENCY, false);
        }
        return forgeGlint;
    }

    private static RenderType forgeAtlas(String name, RenderStateShard.TransparencyStateShard transparency,
            boolean sort) {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
                .setShaderState(RenderStateShard.POSITION_TEXTURE_COLOR_SHADER)
                .setTextureState(new RenderStateShard.TextureStateShard(FORGE_SMEAR, TriState.FALSE, false))
                .setTransparencyState(transparency)
                .setCullState(RenderStateShard.NO_CULL)
                .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                .setOverlayState(RenderStateShard.NO_OVERLAY)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .createCompositeState(false);
        return RenderType.create(name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 16384,
                false, sort, state);
    }

    /**
     * The two forge atlas types each get a buffer of their own, so a form can hold the smear and
     * the glint consumer at once. On the shared buffer, asking for the second would end the first.
     */
    public static void registerRenderBuffers(RegisterRenderBuffersEvent event) {
        event.registerRenderBuffer(forgeSmear());
        event.registerRenderBuffer(forgeGlint());
    }

    /** Additive impact disc: cracked rim, hot core and turning spokes on a unit-disc quad. */
    public static RenderType forgeImpact() {
        if (forgeImpact == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(FORGE_IMPACT_PROGRAM))
                    .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            forgeImpact = RenderType.create(
                    "magical_forge_impact",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    16384,
                    false,
                    true,
                    state);
        }
        return forgeImpact;
    }

    public static RenderType chronoClock() {
        if (chronoClock == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(CHRONO_CLOCK_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            chronoClock = RenderType.create(
                    "magical_chrono_clock",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    true,
                    state);
        }
        return chronoClock;
    }

    public static RenderType eventHorizonField() {
        if (eventHorizonField == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(EVENT_HORIZON_FIELD_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            eventHorizonField = RenderType.create(
                    "magical_event_horizon_field",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    state);
        }
        return eventHorizonField;
    }

    public static RenderType stellarGlow() {
        if (stellarGlow == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(STELLAR_GLOW_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            stellarGlow = RenderType.create(
                    "magical_stellar_glow",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    state);
        }
        return stellarGlow;
    }

    public static RenderType whiteHoleWave() {
        if (whiteHoleWave == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(WHITE_HOLE_WAVE_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            whiteHoleWave = RenderType.create(
                    "magical_white_hole_wave",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    true,
                    state);
        }
        return whiteHoleWave;
    }

    /**
     * The panel behind a magical weapon's tooltip.
     *
     * <p>Drawn into the same buffer source {@code GuiGraphics} holds, during
     * {@code RenderTooltipEvent.Pre}, and flushed there and then - vanilla paints its own background
     * over this spot a few lines later, so the order matters more than the depth does.
     *
     * <p>No depth write, because the frame sprite and every line of text land on top of it at a
     * higher z and must not have to fight a depth value this panel left behind.
     */
    public static RenderType magicalTooltip() {
        if (magicalTooltip == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(MAGICAL_TOOLTIP_PROGRAM))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            magicalTooltip = RenderType.create(
                    "magical_tooltip",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    false,
                    state);
        }
        return magicalTooltip;
    }
}

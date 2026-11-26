package com.efkrdnz.magical.client.renderer.primordial;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/**
 * The Primordials' render types. Every one is on a format the mod owns, so an Iris pack leaves
 * its layout alone (MagicalVertexFormats), and every one is drawn through DeferredWorldShaders.
 *
 * <ul>
 *   <li>{@link #star()} - premultiplied: black takes what is behind it, light adds. Depth-tested,
 *       never depth-writing.</li>
 *   <li>{@link #sun()} - Dawn's sun, blended as the star is.</li>
 *   <li>{@link #glow()} - additive light for flashes, beams and sparks.</li>
 *   <li>{@link #voidShell()} - opaque and depth-writing: a sphere of nothing that hides the blocks
 *       it has not yet taken. It reads the terrain depth copy (PrimordialDepth) for its seam.</li>
 *   <li>{@link #decal()} - boxes wound inward whose far faces paint the terrain behind each pixel,
 *       found from the depth copy; premultiplied, never depth-writing.</li>
 *   <li>{@link #deep()} - the Deep's water and what swims in it: straight alpha over the world, never
 *       depth-writing, reading the depth copy for how much water lies behind each pixel.</li>
 *   <li>{@link #before()} - Before's dome and fronts, the same way: the depth copy finds where the
 *       shell and the fronts meet the ground, which is the only place either is bright.</li>
 * </ul>
 */
public final class PrimordialRenderTypes {
    /** {@code POSITION_TEX_COLOR} with a normal, for the limb of the shell. */
    public static final VertexFormat SHELL_FORMAT = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("UV0", VertexFormatElement.UV0)
            .add("Color", VertexFormatElement.COLOR)
            .add("Normal", VertexFormatElement.NORMAL)
            .padding(1)
            .build();

    /** A box of a decal: its corner, plus the centre, kind, radius and parameter carried flat. */
    public static final VertexFormat DECAL_FORMAT = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("UV0", VertexFormatElement.UV0)
            .add("Color", VertexFormatElement.COLOR)
            .add("UV1", VertexFormatElement.UV1)
            .add("UV2", VertexFormatElement.UV2)
            .build();

    private static final ShaderProgram STAR = program("rendertype_primordial_star", MagicalVertexFormats.POSITION_TEX_COLOR);
    private static final ShaderProgram SUN = program("rendertype_primordial_sun", MagicalVertexFormats.POSITION_TEX_COLOR);
    private static final ShaderProgram GLOW = program("rendertype_primordial_glow", MagicalVertexFormats.POSITION_TEX_COLOR);
    private static final ShaderProgram VOID = program("rendertype_primordial_void", SHELL_FORMAT);
    private static final ShaderProgram DECAL = program("rendertype_primordial_decal", DECAL_FORMAT);
    private static final ShaderProgram DEEP = program("rendertype_primordial_deep", DECAL_FORMAT);
    private static final ShaderProgram BEFORE = program("rendertype_before_shell", DECAL_FORMAT);

    private static final RenderStateShard.TransparencyStateShard PREMULTIPLIED = new RenderStateShard.TransparencyStateShard(
            "magical_premultiplied",
            () -> {
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                        GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            },
            () -> {
                RenderSystem.disableBlend();
                RenderSystem.defaultBlendFunc();
            });

    /** dst * (1 + src): light that brightens what is under it in its own colour. */
    private static final RenderStateShard.TransparencyStateShard MULTIPLY_LIGHT = new RenderStateShard.TransparencyStateShard(
            "magical_multiply_light",
            () -> {
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ONE,
                        GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
            },
            () -> {
                RenderSystem.disableBlend();
                RenderSystem.defaultBlendFunc();
            });

    /** Binds the terrain depth copy as Sampler0. */
    private static final RenderStateShard.EmptyTextureStateShard TERRAIN_DEPTH = new RenderStateShard.EmptyTextureStateShard(
            () -> RenderSystem.setShaderTexture(0, PrimordialDepth.textureId()),
            () -> {});

    private static RenderType star;
    private static RenderType sun;
    private static RenderType glow;
    private static RenderType voidShell;
    private static RenderType decal;
    private static RenderType sunlight;
    private static RenderType deep;
    private static RenderType before;

    private PrimordialRenderTypes() {}

    private static ShaderProgram program(String name, VertexFormat format) {
        return new ShaderProgram(ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/" + name), format, ShaderDefines.EMPTY);
    }

    public static void registerShaders(RegisterShadersEvent event) {
        event.registerShader(STAR);
        event.registerShader(SUN);
        event.registerShader(GLOW);
        event.registerShader(VOID);
        event.registerShader(DECAL);
        event.registerShader(DEEP);
        event.registerShader(BEFORE);
    }

    public static RenderType star() {
        if (star == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(STAR))
                    .setTransparencyState(PREMULTIPLIED)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            star = RenderType.create("magical_primordial_star", MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS, 256, false, false, state);
        }
        return star;
    }

    /** Dawn's sun: premultiplied like the star, so the Black Sun's disc can be a true black. */
    public static RenderType sun() {
        if (sun == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(SUN))
                    .setTransparencyState(PREMULTIPLIED)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            sun = RenderType.create("magical_primordial_sun", MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS, 256, false, false, state);
        }
        return sun;
    }

    public static RenderType glow() {
        if (glow == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GLOW))
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            glow = RenderType.create("magical_primordial_glow", MagicalVertexFormats.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS, 2048, false, false, state);
        }
        return glow;
    }

    public static RenderType voidShell() {
        if (voidShell == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(VOID))
                    .setTextureState(TERRAIN_DEPTH)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .createCompositeState(false);
            voidShell = RenderType.create("magical_primordial_void", SHELL_FORMAT,
                    VertexFormat.Mode.QUADS, 8192, false, false, state);
        }
        return voidShell;
    }

    public static RenderType decal() {
        if (decal == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(DECAL))
                    .setTextureState(TERRAIN_DEPTH)
                    .setTransparencyState(PREMULTIPLIED)
                    .setCullState(RenderStateShard.CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            decal = RenderType.create("magical_primordial_decal", DECAL_FORMAT,
                    VertexFormat.Mode.QUADS, 1024, false, false, state);
        }
        return decal;
    }

    /** The decal program with a multiplying blend, for light laid on the terrain (Dawn's sun). */
    public static RenderType sunlight() {
        if (sunlight == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(DECAL))
                    .setTextureState(TERRAIN_DEPTH)
                    .setTransparencyState(MULTIPLY_LIGHT)
                    .setCullState(RenderStateShard.CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            sunlight = RenderType.create("magical_primordial_sunlight", DECAL_FORMAT,
                    VertexFormat.Mode.QUADS, 256, false, false, state);
        }
        return sunlight;
    }

    /** The Deep's sea, its wave and what is seen in it: blended over the world, both faces drawn. */
    public static RenderType deep() {
        if (deep == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(DEEP))
                    .setTextureState(TERRAIN_DEPTH)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            deep = RenderType.create("magical_primordial_deep", DECAL_FORMAT,
                    VertexFormat.Mode.QUADS, 262144, false, false, state);
        }
        return deep;
    }

    /** Before's dome and its fronts: a film and lines of light over the world, both faces drawn. */
    public static RenderType before() {
        if (before == null) {
            RenderType.CompositeState state = RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(BEFORE))
                    .setTextureState(TERRAIN_DEPTH)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                    .setOverlayState(RenderStateShard.NO_OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false);
            before = RenderType.create("magical_primordial_before", DECAL_FORMAT,
                    VertexFormat.Mode.QUADS, 131072, false, false, state);
        }
        return before;
    }
}

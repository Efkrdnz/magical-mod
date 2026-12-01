package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.renderer.MagicalVertexFormats;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** What souls and the cords of them are drawn with: one program, a render type to a texture. */
final class SoulRenderTypes {
    private static final ShaderProgram PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_soul"), MagicalVertexFormats.SOUL, ShaderDefines.EMPTY);
    /** The same corners, coloured by weight and with no fog: Soul Sight. */
    private static final ShaderProgram SEEN_PROGRAM = new ShaderProgram(
            ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "core/rendertype_soul_seen"), MagicalVertexFormats.SOUL, ShaderDefines.EMPTY);
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final Function<ResourceLocation, RenderType> BODIES = Util.memoize(texture -> create("magical_soul", texture, true));
    private static final Function<ResourceLocation, RenderType> SEEN = Util.memoize(SoulRenderTypes::seenThrough);
    private static RenderType cord;

    private SoulRenderTypes() {}

    static void register(RegisterShadersEvent event) {
        event.registerShader(PROGRAM);
        event.registerShader(SEEN_PROGRAM);
    }

    /** In the shape of something that has this texture; null for one nobody knows of. */
    static RenderType body(ResourceLocation texture) {
        return BODIES.apply(texture == null ? WHITE : texture);
    }

    /** As {@link #body}, seen through whatever is in the way: Soul Sight. */
    static RenderType seen(ResourceLocation texture) {
        return SEEN.apply(texture == null ? WHITE : texture);
    }

    private static RenderType seenThrough(ResourceLocation texture) {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
                .setShaderState(new RenderStateShard.ShaderStateShard(SEEN_PROGRAM))
                .setTextureState(new RenderStateShard.TextureStateShard(texture, TriState.FALSE, false))
                .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                .setCullState(RenderStateShard.NO_CULL)
                .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                .setOverlayState(RenderStateShard.NO_OVERLAY)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .createCompositeState(false);
        return RenderType.create("magical_soul_seen", MagicalVertexFormats.SOUL, VertexFormat.Mode.QUADS, 1536, false, true, state);
    }

    static RenderType cord() {
        if (cord == null) {
            cord = create("magical_soul_cord", WHITE, false);
        }
        return cord;
    }

    private static RenderType create(String name, ResourceLocation texture, boolean isSolid) {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
                .setShaderState(new RenderStateShard.ShaderStateShard(PROGRAM))
                .setTextureState(new RenderStateShard.TextureStateShard(texture, TriState.FALSE, false))
                .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                .setCullState(RenderStateShard.NO_CULL)
                .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                .setOverlayState(RenderStateShard.NO_OVERLAY)
                .setWriteMaskState(isSolid ? RenderStateShard.COLOR_DEPTH_WRITE : RenderStateShard.COLOR_WRITE)
                .createCompositeState(false);
        return RenderType.create(name, MagicalVertexFormats.SOUL, VertexFormat.Mode.QUADS, 1536, false, true, state);
    }
}

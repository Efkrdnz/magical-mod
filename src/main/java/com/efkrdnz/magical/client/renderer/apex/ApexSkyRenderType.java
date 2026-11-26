package com.efkrdnz.magical.client.renderer.apex;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.TriState;

/**
 * The type a catastrophe's sky is drawn on - Judgement's seals, rims and halo, the Meridian's hours,
 * sun and moon: vanilla's {@code position_tex_color} shader (no fog, no lightmap), real alpha blending,
 * both faces, colour written and depth left alone. Not {@code entityTranslucentEmissive}, because that
 * one fogs: these hang a hundred blocks and more from whoever looks, near the edge of render distance,
 * and fog washed them to the sky's colour - pale blue at noon, near black at midnight - whatever their
 * tint. No new shader.
 */
public final class ApexSkyRenderType {
    /** Five seals of 64 vertices, the rims and the halo, or twelve hours and two bodies: a few thousand vertices at most. */
    private static final int BUFFER_BYTES = 65536;
    private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>();

    private ApexSkyRenderType() {}

    public static RenderType of(ResourceLocation texture) {
        return TYPES.computeIfAbsent(texture, ApexSkyRenderType::create);
    }

    private static RenderType create(ResourceLocation texture) {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
                .setShaderState(RenderStateShard.POSITION_TEXTURE_COLOR_SHADER)
                .setTextureState(new RenderStateShard.TextureStateShard(texture, TriState.TRUE, false))
                .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                .setCullState(RenderStateShard.NO_CULL)
                .setLightmapState(RenderStateShard.NO_LIGHTMAP)
                .setOverlayState(RenderStateShard.NO_OVERLAY)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .createCompositeState(false);
        return RenderType.create("magical_apex_sky", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS,
                BUFFER_BYTES, false, true, state);
    }
}

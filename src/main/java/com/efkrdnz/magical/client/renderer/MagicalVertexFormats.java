package com.efkrdnz.magical.client.renderer;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

/**
 * Vertex layouts the mod owns. Each matches a vanilla one element for element but is its own
 * object, because Iris recognises vanilla's format singletons by identity and extends them while a
 * shader pack renders: a buffer of the mod's on an owned format keeps the layout its shader
 * declares.
 */
public final class MagicalVertexFormats {
    /** {@code DefaultVertexFormat.POSITION_TEX_COLOR}, owned. */
    public static final VertexFormat POSITION_TEX_COLOR = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("UV0", VertexFormatElement.UV0)
            .add("Color", VertexFormatElement.COLOR)
            .build();

    /**
     * {@code DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP}, owned: the subspace boundary, whose
     * lightmap carries the packed magic vertex rather than light.
     */
    public static final VertexFormat POSITION_COLOR_TEX_LIGHTMAP = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("Color", VertexFormatElement.COLOR)
            .add("UV0", VertexFormatElement.UV0)
            .add("UV2", VertexFormatElement.UV2)
            .build();

    /** {@code DefaultVertexFormat.NEW_ENTITY}, owned: what would be the overlay and the light carry a soul's own place and age. */
    public static final VertexFormat SOUL = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("Color", VertexFormatElement.COLOR)
            .add("UV0", VertexFormatElement.UV0)
            .add("UV1", VertexFormatElement.UV1)
            .add("UV2", VertexFormatElement.UV2)
            .add("Normal", VertexFormatElement.NORMAL)
            .padding(1)
            .build();

    private MagicalVertexFormats() {}
}

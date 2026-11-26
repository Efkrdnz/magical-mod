package com.efkrdnz.magical.client.kinesis.finish;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Listens to whatever an entity's own renderer draws, a modded one's and its layers' too, and keeps the faces. */
final class CorpseRecorder implements MultiBufferSource {
    private static final int SOURCE_LIMIT = 24000;

    /** One corner as it was handed over. */
    static final class Corner {
        float x;
        float y;
        float z;
        int color = -1;
        float u;
        float v;
        int overlay;
        int light;
        float nx;
        float ny = 1.0F;
        float nz;
    }

    private final Map<RenderType, Pen> pens = new LinkedHashMap<>();
    private int corners;

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return pens.computeIfAbsent(type, any -> new Pen(type.mode() == VertexFormat.Mode.QUADS && !type.isOutline()));
    }

    /** Four corners to a face, in the order they were drawn. */
    Map<RenderType, List<Corner>> drawn() {
        Map<RenderType, List<Corner>> drawn = new LinkedHashMap<>();
        pens.forEach((type, pen) -> {
            if (pen.corners.size() >= 4) {
                drawn.put(type, pen.corners);
            }
        });
        return drawn;
    }

    private final class Pen implements VertexConsumer {
        private final boolean isKept;
        private final List<Corner> corners = new ArrayList<>();
        private Corner now = new Corner();

        private Pen(boolean isKept) {
            this.isKept = isKept;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            now = new Corner();
            now.x = x;
            now.y = y;
            now.z = z;
            if (isKept && CorpseRecorder.this.corners++ < SOURCE_LIMIT) {
                corners.add(now);
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            now.color = alpha << 24 | (red & 255) << 16 | (green & 255) << 8 | blue & 255;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            now.u = u;
            now.v = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            now.overlay = u & 65535 | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            now.light = u & 65535 | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            now.nx = x;
            now.ny = y;
            now.nz = z;
            return this;
        }
    }
}

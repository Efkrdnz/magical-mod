package com.efkrdnz.magical.client.renderer.iris;

import com.efkrdnz.magical.MagicalMod;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * Draws the mod's own world shaders after an Iris shader pack is done with the world, instead of
 * inside it. A pack draws the world into its own targets and runs its own programs over them, and
 * a core shader the pack does not know is either overwritten or lit as though it were terrain; so
 * while a pack is on, a renderer that asks {@link #buffer} is handed a store instead of the real
 * buffer, the shadow pass is handed nothing, and at {@code AFTER_LEVEL} - once the pack has written
 * its final image - every stored batch is drawn onto the main target under the camera it was built
 * for. Iris keeps the world's depth in the main depth attachment, so what stands in front of an
 * effect still hides it; but an effect's own depth writes do not take there, so quads are replayed
 * farthest first (CapturedBatch#sortQuadsBackToFront) and a nearer one is drawn over a farther one
 * by order alone. With no pack, {@link #buffer} is the ordinary buffer and none of this runs.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class DeferredWorldShaders {
    private static final int MAX_BATCHES = 4096;
    private static final int MAX_VERTICES = 1_000_000;
    private static final int MAX_POOLED_BATCHES = 128;

    private static final List<CapturedBatch> CAPTURED = new ArrayList<>();
    private static final Deque<CapturedBatch> POOL = new ArrayDeque<>();
    private static final VertexConsumer DISCARD = new DiscardingConsumer();
    private static final CapturedBatch.Budget BUDGET = DeferredWorldShaders::takeVertex;

    /**
     * The camera rotation the world was drawn with, taken at {@code AFTER_SKY}: the matrix
     * NeoForge hands {@code AFTER_LEVEL} as its model-view is the projection, not the camera.
     */
    private static Matrix4f worldModelView;
    private static int capturedVertices;

    private DeferredWorldShaders() {}

    /** The buffer a world-shader renderer should write to this frame. */
    public static VertexConsumer buffer(MultiBufferSource buffers, RenderType renderType) {
        if (!IrisCompat.isShaderPackInUse()) {
            return buffers.getBuffer(renderType);
        }
        if (IrisCompat.isRenderingShadowPass() || CAPTURED.size() >= MAX_BATCHES || capturedVertices >= MAX_VERTICES) {
            return DISCARD;
        }
        CapturedBatch last = CAPTURED.isEmpty() ? null : CAPTURED.get(CAPTURED.size() - 1);
        if (last != null && last.renderType() == renderType) {
            return last.consumer();
        }
        CapturedBatch batch = POOL.pollFirst();
        if (batch == null) {
            batch = new CapturedBatch(BUDGET);
        }
        batch.prepare(renderType);
        CAPTURED.add(batch);
        return batch.consumer();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void captureCamera(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY
                && IrisCompat.isShaderPackInUse() && !IrisCompat.isRenderingShadowPass()) {
            worldModelView = new Matrix4f(event.getModelViewMatrix());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void replay(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        if (CAPTURED.isEmpty() || !IrisCompat.isShaderPackInUse() || worldModelView == null) {
            clear();
            return;
        }
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        ProjectionType projectionType = RenderSystem.getProjectionType();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            modelView.identity().mul(worldModelView);
            RenderSystem.setProjectionMatrix(new Matrix4f(event.getProjectionMatrix()), ProjectionType.PERSPECTIVE);
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            for (CapturedBatch batch : CAPTURED) {
                if (batch.renderType().mode() == VertexFormat.Mode.QUADS) {
                    batch.sortQuadsBackToFront();
                }
                batch.replay(buffers.getBuffer(batch.renderType()));
                buffers.endBatch(batch.renderType());
            }
        } finally {
            modelView.popMatrix();
            RenderSystem.setProjectionMatrix(projection, projectionType);
            clear();
        }
    }

    @SubscribeEvent
    public static void dropWhenIdle(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null || !IrisCompat.isShaderPackInUse()) {
            clear();
            worldModelView = null;
        }
    }

    private static boolean takeVertex() {
        return capturedVertices++ < MAX_VERTICES;
    }

    private static void clear() {
        for (CapturedBatch batch : CAPTURED) {
            batch.clear();
            if (POOL.size() < MAX_POOLED_BATCHES) {
                POOL.addLast(batch);
            }
        }
        CAPTURED.clear();
        capturedVertices = 0;
    }

    private static final class DiscardingConsumer implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}

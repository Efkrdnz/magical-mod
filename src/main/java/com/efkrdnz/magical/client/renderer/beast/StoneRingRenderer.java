package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.beast.bear.IroncladRules;
import com.efkrdnz.magical.entity.beast.StoneRingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The ring of stone: chunks of the ground the slam landed on, hopping out along the front and
 * tumbling as they go, then falling back and shrinking away. Each chunk is the real block, small, so
 * a ring thrown on sand is sand and one on deepslate is deepslate. No block in the world changes.
 */
public class StoneRingRenderer extends EntityRenderer<StoneRingEntity, StoneRingRenderer.State> {
    public static final class State extends EntityRenderState {
        BlockState block = Blocks.STONE.defaultBlockState();
        float radius;
        float age;
        int seed;
        boolean charged;
    }

    private final BlockRenderDispatcher blocks;

    public StoneRingRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StoneRingEntity ring, State state, float partialTick) {
        super.extractRenderState(ring, state, partialTick);
        state.block = ring.block();
        state.radius = ring.radius();
        state.age = ring.age() + partialTick;
        state.seed = ring.getId();
        state.charged = ring.charged();
    }

    @Override
    protected AABB getBoundingBoxForCulling(StoneRingEntity ring) {
        double r = ring.radius() + 2;
        return new AABB(ring.getX() - r, ring.getY() - 1, ring.getZ() - r, ring.getX() + r, ring.getY() + 3, ring.getZ() + r);
    }

    private static float hash(int seed, int i) {
        int h = seed * 0x9E3779B1 + i * 0x85EBCA77;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFF) / 65535.0F;
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        int life = IroncladRules.RING_TICKS;
        float front = (float) StoneRingEntity.front(state.radius, Math.min(state.age, life));
        // After the front has run out the chunks fall back and shrink away over six ticks.
        float fade = state.age <= life ? 1.0F : Math.max(0.0F, 1.0F - (state.age - life) / 6.0F);
        if (fade <= 0.0F || front < 0.2F) {
            return;
        }
        int n = Mth.clamp((int) Math.ceil(Math.PI * 2 * front / 0.9), 8, 90);
        for (int i = 0; i < n; i++) {
            float a = (float) (Math.PI * 2 * (i + hash(state.seed, i) * 0.6) / n);
            float r = front - hash(state.seed, i + 1000) * 0.9F;
            if (r < 0.1F) {
                continue;
            }
            float hop = (state.age * 0.3F + hash(state.seed, i + 2000)) % 1.0F;
            float height = state.age <= life ? 0.9F * Mth.sin(hop * Mth.PI) : 0.0F;
            float size = (0.32F + 0.3F * hash(state.seed, i + 3000)) * fade;
            pose.pushPose();
            pose.translate(Mth.cos(a) * r, height - 0.1F, Mth.sin(a) * r);
            pose.mulPose(Axis.YP.rotationDegrees(hash(state.seed, i + 4000) * 360.0F));
            pose.mulPose(Axis.XP.rotationDegrees(state.age * 25.0F * (hash(state.seed, i + 5000) - 0.5F) + 30.0F * hash(state.seed, i)));
            pose.scale(size, size, size);
            pose.translate(-0.5F, -0.5F, -0.5F);
            blocks.renderSingleBlock(state.block, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(state, pose, buffers, light);
    }
}

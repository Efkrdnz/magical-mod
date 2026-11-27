package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.beast.bear.IroncladRules;
import com.efkrdnz.magical.entity.beast.FaultLineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Fault Line: two rows of spikes of the ground's own block thrust up along the line, leaning out
 * from the split, rising as the front reaches them, standing, then sinking back ({@link
 * IroncladRules#spike}). Each spike stands on the ground at its own column, so the line climbs a step
 * and drops into a dip. No block in the world changes.
 */
public class FaultLineRenderer extends EntityRenderer<FaultLineEntity, FaultLineRenderer.State> {
    /** Blocks between one pair of spikes and the next. */
    private static final double STEP = 0.7;
    private static final int MOST = 64;

    public static final class State extends EntityRenderState {
        BlockState block = Blocks.STONE.defaultBlockState();
        Vec3 dir = new Vec3(0, 0, 1);
        float length;
        float size;
        float age;
        int seed;
        boolean burst;
        final float[] ground = new float[MOST + 1];
        final int[] light = new int[MOST + 1];
        int samples;
    }

    private final BlockRenderDispatcher blocks;

    public FaultLineRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FaultLineEntity line, State state, float partialTick) {
        super.extractRenderState(line, state, partialTick);
        state.block = line.block();
        state.dir = line.dir();
        state.length = line.length();
        state.size = line.size();
        state.age = line.age() + partialTick;
        state.seed = line.getId();
        state.burst = line.bursts();
        Level level = line.level();
        int n = Math.min(MOST, (int) Math.ceil(state.length / STEP));
        state.samples = n;
        for (int i = 0; i <= n; i++) {
            Vec3 p = line.position().add(state.dir.scale(i * STEP));
            double y = FaultLineEntity.groundY(level, p.x, p.z, line.getY());
            state.ground[i] = (float) (y - line.getY());
            BlockPos at = BlockPos.containing(p.x, y + 0.5, p.z);
            state.light[i] = LightTexture.pack(level.getBrightness(LightLayer.BLOCK, at), level.getBrightness(LightLayer.SKY, at));
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(FaultLineEntity line) {
        Vec3 a = line.position();
        Vec3 b = a.add(line.dir().scale(line.length()));
        return new AABB(a, b).inflate(3.0, 4.0, 3.0);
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
        Vec3 dir = state.dir;
        Vec3 side = new Vec3(dir.z, 0, -dir.x);
        float yaw = (float) (Mth.atan2(dir.x, dir.z) * Mth.RAD_TO_DEG);
        float grow = (float) Math.sqrt(state.size);
        double width = IroncladRules.FAULT_WIDTH * grow;
        for (int i = 1; i <= state.samples; i++) {
            double along = i * STEP;
            double reached = along / IroncladRules.FAULT_SPEED;
            float rise = (float) IroncladRules.spike(state.age - reached);
            if (rise <= 0.01F) {
                continue;
            }
            // Taller toward the middle of the line's run and at the end of a burst.
            boolean end = state.burst && i >= state.samples - 2;
            for (int k = 0; k < 2; k++) {
                int salt = i * 2 + k;
                float out = (k == 0 ? 1 : -1) * (float) (width * (0.25 + 0.5 * hash(state.seed, salt)));
                float peak = grow * (1.4F + 1.8F * hash(state.seed, salt + 500)) * (end ? 1.6F : 1.0F);
                float thick = grow * (0.45F + 0.35F * hash(state.seed, salt + 900));
                Vec3 at = dir.scale(along + (hash(state.seed, salt + 1300) - 0.5) * STEP * 0.6).add(side.scale(out));
                pose.pushPose();
                pose.translate(at.x, state.ground[i] - 0.15F, at.z);
                pose.mulPose(Axis.YP.rotationDegrees(yaw + hash(state.seed, salt + 1700) * 40.0F - 20.0F));
                // Leaning out from the split, the way broken crust is pushed up and over.
                pose.mulPose(Axis.ZP.rotationDegrees((k == 0 ? -1 : 1) * (12.0F + 18.0F * hash(state.seed, salt + 2100))));
                pose.scale(thick, peak * rise, thick);
                pose.translate(-0.5F, 0.0F, -0.5F);
                blocks.renderSingleBlock(state.block, pose, buffers, state.light[i], OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
        super.render(state, pose, buffers, light);
    }
}

package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.entity.soul.SoulGolemEntity;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Cell;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Part;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/** A golem of whatever blocks it was raised out of, each drawn as itself; the soul in it looks out of its head. */
public final class SoulGolemRenderer extends EntityRenderer<SoulGolemEntity, SoulGolemRenderer.GolemState> {
    private static final Part[] PARTS = Part.values();
    private static final float STAGGER = 10.0F;
    private static final float EYE = 0.16F;

    public static final class GolemState extends EntityRenderState {
        private GolemPlan plan = GolemPlan.of(1);
        private List<BlockState> states = List.of();
        private float yaw;
        private float headYaw;
        private float headPitch;
        private float walk;
        private float stride;
        private float swing;
        private float age;
        private float hurt;
    }

    private final BlockRenderDispatcher blocks;

    public SoulGolemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
        this.shadowRadius = 0.8F;
    }

    @Override
    public GolemState createRenderState() {
        return new GolemState();
    }

    @Override
    public void extractRenderState(SoulGolemEntity golem, GolemState state, float partial) {
        super.extractRenderState(golem, state, partial);
        state.plan = golem.plan();
        state.states = golem.states();
        state.yaw = Mth.rotLerp(partial, golem.yBodyRotO, golem.yBodyRot);
        state.headYaw = Mth.wrapDegrees(Mth.rotLerp(partial, golem.yHeadRotO, golem.yHeadRot) - state.yaw);
        state.headPitch = golem.getXRot(partial);
        // A tall one takes long strides.
        float length = Math.max(1.0F, state.plan.height() * 0.45F);
        state.walk = golem.walkAnimation.position(partial) / length;
        state.stride = Math.min(1.0F, golem.walkAnimation.speed(partial));
        state.swing = golem.swinging(partial);
        state.age = golem.tickCount + partial;
        state.hurt = golem.hurtTime > 0 ? (golem.hurtTime - partial) / 10.0F : 0.0F;
    }

    @Override
    protected float getShadowRadius(GolemState state) {
        return Math.min(2.5F, state.plan.width() * 0.35F);
    }

    @Override
    public void render(GolemState state, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.yaw));
        // The plan is ahead positive with x to its left once it is turned about.
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.translate(0.0D, 0.06D * Math.abs(Mth.sin(state.walk)) * state.stride, 0.0D);
        for (Part part : PARTS) {
            part(state, part, pose, buffers, light);
        }
        pose.popPose();
        super.render(state, pose, buffers, light);
    }

    private void part(GolemState state, Part part, PoseStack pose, MultiBufferSource buffers, int light) {
        List<Cell> cells = state.plan.cells();
        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;
        float left = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float back = Float.MAX_VALUE;
        float front = -Float.MAX_VALUE;
        for (Cell cell : cells) {
            if (cell.part() == part) {
                low = Math.min(low, cell.y());
                high = Math.max(high, cell.y() + 1);
                left = Math.min(left, (float) cell.x());
                right = Math.max(right, (float) cell.x() + 1);
                back = Math.min(back, (float) cell.z());
                front = Math.max(front, (float) cell.z() + 1);
            }
        }
        if (high < low) {
            return;
        }
        boolean hangs = part != Part.HEAD && part != Part.TRUNK;
        float x = (left + right) * 0.5F;
        float y = hangs ? high : low;
        float z = part == Part.TRUNK ? 0.0F : (back + front) * 0.5F;
        pose.pushPose();
        pose.translate(x, y, z);
        turn(state, part, pose);
        for (int i = 0; i < cells.size() && i < state.states.size(); i++) {
            Cell cell = cells.get(i);
            BlockState block = state.states.get(i);
            if (cell.part() == part && block.getRenderShape() == RenderShape.MODEL) {
                block(state, i, cell, block, x, y, z, pose, buffers, light);
            }
        }
        if (part == Part.HEAD) {
            face(state, pose, buffers.getBuffer(RenderType.lightning()), right - left, high - low, front - z);
        }
        pose.popPose();
    }

    private static void turn(GolemState state, Part part, PoseStack pose) {
        float step = Mth.sin(state.walk * 1.2F) * 0.6F * state.stride;
        float breath = Mth.sin(state.age * 0.06F) * 0.03F;
        switch (part) {
            case HEAD -> {
                pose.mulPose(Axis.YP.rotationDegrees(-state.headYaw));
                pose.mulPose(Axis.XP.rotationDegrees(state.headPitch * 0.7F));
            }
            case TRUNK -> pose.mulPose(Axis.XP.rotation(lean(state) + 0.5F * Math.max(0.0F, state.hurt) * -0.2F));
            case LEFT_LEG -> pose.mulPose(Axis.XP.rotation(step));
            case RIGHT_LEG -> pose.mulPose(Axis.XP.rotation(-step));
            case LEFT_ARM -> arm(state, pose, -step, 0.06F + breath);
            case RIGHT_ARM -> arm(state, pose, step, -0.06F - breath);
        }
    }

    private static void arm(GolemState state, PoseStack pose, float step, float out) {
        pose.mulPose(Axis.ZP.rotation(out));
        pose.mulPose(Axis.XP.rotation(state.swing < 0.0F ? step * 0.8F : raised(state.swing)));
    }

    /** Both arms, over the head and down. */
    private static float raised(float swing) {
        if (swing < 0.34F) {
            float u = swing / 0.34F;
            return -2.7F * u * (2.0F - u);
        }
        if (swing < 0.46F) {
            float u = (swing - 0.34F) / 0.12F;
            return -2.7F + 2.2F * u * u;
        }
        float u = (swing - 0.46F) / 0.54F;
        return -0.5F * (1.0F - u * u);
    }

    private static float lean(GolemState state) {
        return state.swing < 0.0F ? 0.0F : 0.12F * Mth.sin(Math.min(1.0F, state.swing * 1.6F) * Mth.PI);
    }

    /** As it rises each block comes to its own place out of the heap that was held. */
    private void block(GolemState state, int i, Cell cell, BlockState block, float x, float y, float z, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float wait = cell.y() / Math.max(1.0F, state.plan.height()) * STAGGER;
        float u = Mth.clamp((state.age - wait) / (SoulGolemEntity.RISING - STAGGER), 0.0F, 1.0F);
        u = u * u * (3.0F - 2.0F * u);
        float spin = 0.0F;
        if (u < 1.0F) {
            float turn = i * 2.399963F;
            float ball = (float) Math.cbrt(state.states.size()) * 0.5F;
            float up = (i * 0.618034F % 1.0F - 0.5F) * 2.0F;
            float round = Mth.sqrt(1.0F - up * up) * ball;
            float hx = Mth.cos(turn + state.age * 0.1F) * round;
            float hz = Mth.sin(turn + state.age * 0.1F) * round;
            float hy = state.plan.height() * 0.5F + up * ball;
            pose.translate((1.0F - u) * (hx - (float) cell.x()), (1.0F - u) * (hy - cell.y()), (1.0F - u) * (hz - (float) cell.z()));
            spin = (1.0F - u) * 240.0F;
        }
        pose.translate((float) cell.x() - x, cell.y() - y, (float) cell.z() - z);
        if (spin > 0.0F) {
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(spin));
            pose.mulPose(Axis.XP.rotationDegrees(spin * 0.7F));
            pose.translate(-0.5F, -0.5F, -0.5F);
        }
        blocks.renderSingleBlock(block, pose, buffers, light, OverlayTexture.pack(0.0F, state.hurt > 0.0F));
        pose.popPose();
    }

    /** Two eyes, with what is in there glowing round them. */
    private static void face(GolemState state, PoseStack pose, VertexConsumer light, float wide, float tall, float ahead) {
        float lit = Mth.clamp((state.age - SoulGolemEntity.RISING * 0.8F) / 8.0F, 0.0F, 1.0F);
        if (lit <= 0.0F) {
            return;
        }
        float flicker = 0.85F + 0.15F * Mth.sin(state.age * 0.31F) * Mth.sin(state.age * 0.17F);
        Matrix4f at = pose.last().pose();
        float size = EYE * Math.min(wide, tall);
        for (int side = -1; side <= 1; side += 2) {
            float x = side * wide * 0.22F;
            float y = tall * 0.55F;
            for (int layer = 0; layer < 4; layer++) {
                float half = size * (0.55F + 0.55F * layer);
                int alpha = (int) (lit * flicker * (layer == 0 ? 255.0F : 90.0F / (layer + 0.5F)));
                int red = layer == 0 ? 215 : 60;
                float z = ahead + 0.02F + 0.006F * layer;
                quad(light, at, x, y, z, half, half * 0.75F, red, 255, layer == 0 ? 250 : 235, alpha);
            }
        }
    }

    private static void quad(VertexConsumer light, Matrix4f at, float x, float y, float z, float w, float h, int red, int green, int blue, int alpha) {
        light.addVertex(at, x - w, y - h, z).setColor(red, green, blue, alpha);
        light.addVertex(at, x + w, y - h, z).setColor(red, green, blue, alpha);
        light.addVertex(at, x + w, y + h, z).setColor(red, green, blue, alpha);
        light.addVertex(at, x - w, y + h, z).setColor(red, green, blue, alpha);
    }
}

package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.entity.beast.ThunderBoltEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;

/** A spat bolt: a short jagged streak behind its head, re-kinked every tick. */
public class ThunderBoltRenderer extends EntityRenderer<ThunderBoltEntity, ThunderBoltRenderer.State> {
    public static final class State extends EntityRenderState {
        Vec3 back = Vec3.ZERO;
        int id;
        long time;
    }

    public ThunderBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ThunderBoltEntity bolt, State state, float partialTick) {
        super.extractRenderState(bolt, state, partialTick);
        Vec3 v = bolt.getDeltaMovement();
        if (v.lengthSqr() < 1.0E-4) {
            v = Vec3.directionFromRotation(bolt.getXRot(), bolt.getYRot());
        }
        state.back = v.normalize().scale(-1.8);
        state.id = bolt.getId();
        state.time = bolt.level().getGameTime();
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 eye = camera.subtract(state.x, state.y, state.z);
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Vec3 head = new Vec3(0, 0.2, 0);
        JaggedLightning.draw(pose, out, head, head.add(state.back), eye, state.id * 53L + state.time, 0.18,
                0.45F, 0.1F, ThunderArcRenderer.GLOW, ThunderArcRenderer.CORE, 1.0F);
        JaggedLightning.draw(pose, out, head, head.add(state.back.scale(0.6)), eye, state.id * 59L + state.time + 3, 0.25,
                0.25F, 0.05F, ThunderArcRenderer.GLOW, ThunderArcRenderer.CORE, 0.6F);
    }
}

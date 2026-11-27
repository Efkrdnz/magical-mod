package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.entity.beast.EmberEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;

/** The ember a lion spits: a small knot of fire, its trail the particles the entity sheds. */
public class EmberRenderer extends EntityRenderer<EmberEntity, EntityRenderState> {
    public EmberRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void render(EntityRenderState state, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 eye = camera.subtract(state.x, state.y, state.z);
        FireSprites.flame(pose, FireSprites.buffer(buffers), new Vec3(0, -0.25, 0), eye, 0.5, 0.55, ((int) state.ageInTicks) % 2 == 0, false);
        super.render(state, pose, buffers, light);
    }
}

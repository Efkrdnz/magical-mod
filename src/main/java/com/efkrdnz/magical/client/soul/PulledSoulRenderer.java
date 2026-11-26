package com.efkrdnz.magical.client.soul;

import com.efkrdnz.magical.client.soul.SoulRenderer.Look;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity;
import com.efkrdnz.magical.entity.soul.PulledSoulEntity.State;
import com.efkrdnz.magical.magic.kinesis.soul.Cord;
import com.efkrdnz.magical.magic.kinesis.soul.PullPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A soul that is out of somebody, and the cord back to them. */
public final class PulledSoulRenderer extends EntityRenderer<PulledSoulEntity, PulledSoulRenderer.SoulState> {
    private static final float GOING_HOME = 22.0F;

    public static final class SoulState extends EntityRenderState {
        private PulledSoulEntity soul;
    }

    public PulledSoulRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public SoulState createRenderState() {
        return new SoulState();
    }

    @Override
    public void extractRenderState(PulledSoulEntity soul, SoulState state, float partial) {
        super.extractRenderState(soul, state, partial);
        state.soul = soul;
        state.partialTick = partial;
    }

    /** Its cord may be seen where it is not. */
    @Override
    public boolean shouldRender(PulledSoulEntity soul, Frustum frustum, double x, double y, double z) {
        return soul.state() != State.MISSED && soul.shouldRender(x, y, z);
    }

    @Override
    public void render(SoulState state, PoseStack pose, MultiBufferSource buffers, int light) {
        PulledSoulEntity soul = state.soul;
        LivingEntity body = soul == null ? null : soul.body();
        if (body == null || soul.state() == State.REACHING || soul.state() == State.MISSED) {
            return;
        }
        float partial = state.partialTick;
        float since = soul.stateAge(partial);
        Vec3 camera = entityRenderDispatcher.camera.getPosition();
        Vec3 feet = soul.getPosition(partial).subtract(camera);
        Vec3 chest = SoulRenderer.chest(body, camera, partial);
        Vec3 own = feet.add(0.0D, soul.getBbHeight() * 0.64D, 0.0D);
        float strain = (float) Cord.strain(own.distanceTo(chest));
        float age = soul.tickCount + partial;
        boolean isOut = soul.state().isOut();
        float alpha = soul.state() == State.OUT ? Mth.clamp(since / (PullPose.COMES * 0.4F), 0.15F, 1.0F)
                : soul.state() == State.RETURNING ? Mth.clamp(1.15F - since / GOING_HOME, 0.2F, 1.0F) : 1.0F;
        // Near the lens it would be the whole view.
        alpha *= Mth.clamp((float) (own.length() - 0.5D) / 1.4F, 0.15F, 1.0F);
        float flail = isOut ? Math.max(0.55F, 1.0F - since / 70.0F) : 0.35F;
        SoulRenderer.cord(buffers, chest, own.subtract(0.0D, soul.getBbHeight() * 0.2D, 0.0D), strain, age, alpha);
        SoulRenderer.draw(pose, buffers, feet, body,
                new Look(soul.getYRot(partial), age, flail, strain, SoulRenderer.blink(soul.struckAge(partial)), alpha, chest), partial);
        super.render(state, pose, buffers, light);
    }
}

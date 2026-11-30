package com.efkrdnz.magical.client.renderer.blast;

import com.efkrdnz.magical.client.renderer.MagicalRenderTypes;
import com.efkrdnz.magical.client.renderer.iris.DeferredWorldShaders;
import com.efkrdnz.magical.entity.golem.GolemBoltEntity;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastLook;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A golem's bolt: a small fireball of its attribute in flight, drawn with the blast's own light
 * ({@code rendertype_blast_glow}) - a boiling body, its white heart and a halo, the same three layers
 * the bang it carries will open with - and a tail of light back along its flight. No new shader and
 * nothing allocated per quad; everything goes through {@link DeferredWorldShaders} for Iris.
 */
public final class GolemBoltRenderer extends EntityRenderer<GolemBoltEntity, GolemBoltRenderer.State> {
    // Kinds as rendertype_blast_glow.fsh reads them (MagicExplosionRenderer names the same numbers).
    private static final int BODY = 1;
    private static final int CORE = 2;
    private static final int HALO = 3;
    private static final int RAY = 6;
    /** A lobe's sphere fills 1/1.3 of its quad. */
    private static final float LOBE_QUAD = 1.3F;
    private static final float TAIL = 4.0F;

    public static final class State extends EntityRenderState {
        MagicAttribute attribute = MagicAttribute.ARCANE;
        float size;
        Vec3 motion = Vec3.ZERO;
        float halfHeight;
        int seed;
    }

    public GolemBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GolemBoltEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.attribute = entity.attribute();
        state.size = entity.size();
        state.motion = entity.getDeltaMovement();
        state.halfHeight = entity.getBbHeight() * 0.5F;
        state.seed = entity.getId();
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0F, state.halfHeight, 0.0F);
        Matrix4f pose = poseStack.last().pose();
        Vector3f eye = new Matrix4f(pose).invert().transformPosition(new Vector3f());
        BlastLook look = BlastLook.of(state.attribute);
        BlastPainter paint = new BlastPainter(DeferredWorldShaders.buffer(buffer, MagicalRenderTypes.blastGlow()), pose, eye);
        Vector3f at = new Vector3f();
        float radius = Math.max(0.2F, state.size * 0.45F);
        int seed = state.seed & 15;
        double speed = state.motion.length();
        if (speed > 1.0E-4D) {
            Vector3f back = new Vector3f((float) (-state.motion.x / speed), (float) (-state.motion.y / speed), (float) (-state.motion.z / speed))
                    .mul(radius * TAIL);
            paint.ribbon(at, back, radius * 0.7F, 0.0F, RAY, seed, 0.0F, look.flame(), 0.75F);
        }
        paint.billboard(at, radius * LOBE_QUAD, BODY, seed, 1.0F, look.flame(), 0.9F);
        paint.billboard(at, radius * 0.7F * LOBE_QUAD, CORE, seed, 1.0F, look.core(), 1.0F);
        paint.billboard(at, radius * 1.7F * LOBE_QUAD, HALO, seed, 1.0F, look.rim(), 0.55F);
        poseStack.popPose();
        super.render(state, poseStack, buffer, packedLight);
    }
}

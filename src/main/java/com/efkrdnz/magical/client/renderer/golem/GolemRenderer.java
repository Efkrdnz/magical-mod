package com.efkrdnz.magical.client.renderer.golem;

import com.efkrdnz.magical.client.model.geo.GeoModelBaker;
import com.efkrdnz.magical.client.model.golem.GolemModels;
import com.efkrdnz.magical.entity.golem.GolemEntity;
import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastLook;
import com.efkrdnz.magical.magic.golem.GolemRank;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/**
 * Draws a golem from its Blockbench export ({@link GolemModels}): the body in its greyscale texture
 * tinted toward the attribute's flame, then the glow layer full bright in the attribute's light, both
 * scaled by the golem's {@code SCALE} attribute and posed by {@link GolemPose}.
 *
 * <p><b>The contract with the model</b> is seven bone names, every one optional - a bone the export
 * does not have is simply not moved: {@code body} (pitches into a slam), {@code head} (looks where the
 * golem looks), {@code arm_left}/{@code arm_right} (walk, blow, cast, slam), {@code leg_left}/{@code
 * leg_right} (walk), and {@code core} (swells and dims with the runes). Every turn is added to the
 * bone's rest pose from the export, the feet stand at the file's y 0 and its front is -Z, as Blockbench
 * draws a Bedrock entity. Texture the body in greys: the tint is a multiply, so white takes the
 * attribute's colour fully and black keeps none of it.
 */
public final class GolemRenderer extends EntityRenderer<GolemEntity, GolemRenderer.State> {
    public static final String BODY = "body";
    public static final String HEAD = "head";
    public static final String ARM_LEFT = "arm_left";
    public static final String ARM_RIGHT = "arm_right";
    public static final String LEG_LEFT = "leg_left";
    public static final String LEG_RIGHT = "leg_right";
    public static final String CORE = "core";
    /** How far toward the attribute's flame the stone is tinted. */
    private static final float BODY_TINT = 0.42F;
    private static final float SHADOW = 0.75F;
    /** The runes are the attribute's flame lifted this far toward its white core, and never burn below the floor. */
    private static final float GLOW_WHITE = 0.45F;
    private static final float GLOW_FLOOR = 0.7F;

    public static final class State extends LivingEntityRenderState {
        MagicAttribute attribute = MagicAttribute.ARCANE;
        float blow;
        float cast;
        float slam;
        final GolemPose pose = new GolemPose();
    }

    public GolemRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = SHADOW;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected float getShadowRadius(State state) {
        return SHADOW * state.scale;
    }

    @Override
    public void extractRenderState(GolemEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.attribute = entity.attribute();
        state.bodyRot = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        state.yRot = Mth.wrapDegrees(Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot) - state.bodyRot);
        state.xRot = entity.getXRot(partialTick);
        state.deathTime = entity.deathTime > 0 ? entity.deathTime + partialTick : 0.0F;
        state.walkAnimationPos = entity.walkAnimation.position(partialTick);
        state.walkAnimationSpeed = entity.walkAnimation.speed(partialTick);
        state.scale = entity.getScale();
        state.hasRedOverlay = entity.hurtTime > 0 || entity.deathTime > 0;
        state.blow = entity.blow(partialTick);
        GolemRank rank = entity.rank();
        int slam = entity.slamLeft();
        state.slam = slam > 0 ? Mth.clamp(1.0F - (slam - partialTick) / rank.slamWindup(), 0.0F, 1.0F) : 0.0F;
        int cast = entity.castLeft();
        state.cast = cast > 0 ? Mth.clamp(1.0F - (cast - partialTick) / GolemEntity.CAST_TICKS, 0.0F, 1.0F) : 0.0F;
        state.pose.set(state.walkAnimationPos, state.walkAnimationSpeed, state.yRot, state.xRot, state.blow, state.cast, state.slam, state.ageInTicks);
    }

    @Override
    public void render(State state, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        GolemModels.Entry entry = GolemModels.get(state.attribute);
        if (entry != null && !state.isInvisible) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
            if (state.deathTime > 0.0F) {
                // Toppling as a mob dies, if the death blast leaves anything to see topple.
                float fall = Math.min(1.0F, Mth.sqrt((state.deathTime - 1.0F) / 20.0F * 1.6F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(fall * 90.0F));
            }
            poseStack.scale(-state.scale, -state.scale, state.scale);
            GeoModelBaker.Baked baked = entry.baked();
            pose(baked, state.pose);
            BlastLook look = BlastLook.of(state.attribute);
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
            int body = 0xFF000000 | mix(0xFFFFFF, look.flame(), BODY_TINT);
            baked.root().render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(entry.texture())), packedLight, overlay, body);
            if (entry.glow() != null) {
                int light = scale(mix(look.flame(), look.core(), GLOW_WHITE), GLOW_FLOOR + (1.0F - GLOW_FLOOR) * state.pose.glow);
                baked.root().render(poseStack, buffers.getBuffer(RenderType.eyes(entry.glow())), packedLight, overlay, 0xFF000000 | light);
            }
            poseStack.popPose();
        }
        super.render(state, poseStack, buffers, packedLight);
    }

    private static void pose(GeoModelBaker.Baked baked, GolemPose pose) {
        turn(baked.part(HEAD), pose.headX, pose.headY, 0.0F);
        turn(baked.part(BODY), pose.bodyX, 0.0F, 0.0F);
        turn(baked.part(ARM_RIGHT), pose.armRightX, 0.0F, pose.armRightZ);
        turn(baked.part(ARM_LEFT), pose.armLeftX, 0.0F, pose.armLeftZ);
        turn(baked.part(LEG_RIGHT), pose.legRightX, 0.0F, 0.0F);
        turn(baked.part(LEG_LEFT), pose.legLeftX, 0.0F, 0.0F);
        ModelPart core = baked.part(CORE);
        if (core != null) {
            float swell = 0.9F + 0.25F * pose.glow;
            core.xScale = swell;
            core.yScale = swell;
            core.zScale = swell;
        }
    }

    /** The rest pose from the export, plus the turn: a bone the export lacks is left alone. */
    private static void turn(ModelPart part, float x, float y, float z) {
        if (part == null) {
            return;
        }
        PartPose rest = part.getInitialPose();
        part.xRot = rest.xRot() + x;
        part.yRot = rest.yRot() + y;
        part.zRot = rest.zRot() + z;
    }

    static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return r << 16 | g << 8 | bl;
    }

    private static int scale(int rgb, float k) {
        float c = Math.max(0.0F, Math.min(1.0F, k));
        return Math.round((rgb >> 16 & 255) * c) << 16 | Math.round((rgb >> 8 & 255) * c) << 8 | Math.round((rgb & 255) * c);
    }
}

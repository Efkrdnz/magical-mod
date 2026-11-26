package com.efkrdnz.magical.client.renderer.apex;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.apex.CycloneClient;
import com.efkrdnz.magical.entity.apex.CycloneEntity;
import com.efkrdnz.magical.magic.apex.Cyclone;
import com.efkrdnz.magical.magic.primordial.CycloneFeed;
import com.efkrdnz.magical.magic.primordial.StormElement;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;

/**
 * The Cyclone, drawn as matter rather than light: the funnel is stacked sections of tilted, textured
 * cubes ringed round the axis, each section turning on its own at {@link Cyclone#segmentAngle} (the
 * speed is the Speed stat) and leaning by {@link Cyclone#sway}; every third section carries a looser
 * ring of wisps, and the crown a shelf of flat slabs. One generated sheet ({@code scripts/cyclone-art.py})
 * tinted grey when calm and the element colour when fed, darker with every stack, on
 * {@link ApexSkyRenderType} (vanilla position_tex_color, no fog), because the funnel reaches the top
 * of the world and fog would wash it to the sky. No shader of its own. It grows bottom to top with the
 * charge and unravels top down when let go. The debris the server tore is drawn as the blocks
 * themselves at 0.8, riding {@link Cyclone#debrisPos}.
 */
public final class CycloneRenderer extends EntityRenderer<CycloneEntity, CycloneRenderer.State> {
    private static final ResourceLocation STREAK = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "textures/entity/apex/cyclone_streak.png");
    private static final int CALM = 0x8E8A80;
    private static final int BAND = 16;
    private static final int WISPS = 8;
    private static final int SHELF = 12;
    private static final double NEAR = 96.0D;
    private static final double FAR = 160.0D;
    private static final float TILT = 14.0F;
    private static final int MAX_DEBRIS = 256;
    private static final float DEBRIS_SCALE = 0.8F;

    public CycloneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(CycloneEntity entity) {
        return entity.cullingBox();
    }

    @Override
    public void extractRenderState(CycloneEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        int tick = entity.tickAt(entity.level().getGameTime());
        float time = tick + partialTick;
        state.time = time;
        state.spin = (float) entity.spin();
        state.height = (float) entity.height();
        CycloneFeed.State feed = entity.state();
        state.stacks = feed.stacks();
        state.element = feed.element();
        if (entity.phase() == CycloneEntity.FORMING) {
            state.shown = Mth.clamp(time / Math.max(1, entity.chargeTicks()), 0.0F, 1.0F);
        } else if (entity.phase() == CycloneEntity.DISPELLING) {
            state.shown = Mth.clamp(1.0F - (time - entity.phaseAt()) / Cyclone.DISPEL_TICKS, 0.0F, 1.0F);
        } else {
            state.shown = 1.0F;
        }
        Vec3 camera = entityRenderDispatcher.camera.getPosition().subtract(entity.getPosition(partialTick));
        state.distance = Math.sqrt(camera.x * camera.x + camera.z * camera.z);
        boolean bright = feed.element() == StormElement.EMBER || feed.element() == StormElement.RADIANT || feed.element() == StormElement.ARCANE;
        state.light = bright ? 1.0F : Mth.clamp(1.0F - entity.level().getSkyDarken() / 15.0F, 0.3F, 1.0F);
        state.debris.clear();
        state.debrisAt.clear();
        if (entity.phase() == CycloneEntity.FORMED) {
            for (Cyclone.Debris piece : CycloneClient.debris(entity, tick)) {
                if (state.debris.size() >= MAX_DEBRIS) {
                    break;
                }
                double[] at = Cyclone.debrisPos(piece, time, state.spin);
                state.debris.add(Block.stateById(piece.stateId()));
                state.debrisAt.add(new float[] {(float) at[0], (float) at[1], (float) at[2], piece.seed() % 360});
            }
        }
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        if (state.shown > 0.0F) {
            funnel(buffer.getBuffer(ApexSkyRenderType.of(STREAK)), pose, state);
        }
        debris(pose, buffer, state, packedLight);
        super.render(state, pose, buffer, packedLight);
    }

    /** The tint: grey when calm, the element when fed, darker per stack, dimmed at night unless it burns. */
    private static int tint(State state) {
        int base = state.element == StormElement.DUST ? CALM : state.element.color();
        float dark = (1.0F - 0.15F * Math.max(0, state.stacks - 1)) * state.light;
        int r = (int) (((base >> 16) & 255) * dark);
        int g = (int) (((base >> 8) & 255) * dark);
        int b = (int) ((base & 255) * dark);
        return (r << 16) | (g << 8) | b;
    }

    private static void funnel(VertexConsumer consumer, PoseStack pose, State state) {
        int n = Cyclone.segments(state.height);
        int step = state.distance > FAR ? 2 : 1;
        int band = state.distance > NEAR ? BAND / 2 : BAND;
        int tint = tint(state);
        int top = Mth.ceil(n * state.shown);
        for (int i = 0; i < top; i += step) {
            float h = (i + 0.5F * step) * Cyclone.SEGMENT;
            float r = (float) Cyclone.radiusAt(h, state.height);
            float angle = (float) Cyclone.segmentAngle(i, n, state.time, state.spin);
            double[] sway = Cyclone.sway(i, n, state.time);
            float tall = Cyclone.SEGMENT * step * 0.92F;
            float thick = 1.4F + r * 0.08F;
            ring(consumer, pose, band, r, h, angle, sway, Mth.TWO_PI * r / band * 0.95F, tall, thick, 0.0F, 0.5F, tint, 170);
            if (i % 3 == 0) {
                ring(consumer, pose, WISPS, r * 1.28F, h + 1.5F, -angle * 0.7F, sway, Mth.TWO_PI * r * 1.28F / WISPS * 0.55F,
                        tall * 0.45F, thick * 0.5F, 0.5F, 0.75F, tint, 120);
            }
            if (i >= n - 2) {
                ring(consumer, pose, SHELF, r * 1.12F, h + tall * 0.5F, angle * 0.6F, sway, Mth.TWO_PI * r * 1.12F / SHELF * 1.1F,
                        1.0F, r * 0.35F, 0.75F, 1.0F, tint, 140);
            }
        }
    }

    /** {@code count} cubes ringed at radius {@code r}, height {@code h}, long along the tangent and tipped in. */
    private static void ring(VertexConsumer consumer, PoseStack pose, int count, float r, float h, float angle,
            double[] sway, float length, float tall, float thick, float v0, float v1, int tint, int alpha) {
        for (int k = 0; k < count; k++) {
            float a = angle + Mth.TWO_PI * k / count;
            pose.pushPose();
            pose.translate(Mth.cos(a) * r + (float) sway[0], h, Mth.sin(a) * r + (float) sway[1]);
            pose.mulPose(Axis.YP.rotation(-a));
            pose.mulPose(Axis.XP.rotationDegrees(TILT));
            float u0 = (k % 4) * 0.25F;
            cube(consumer, pose.last().pose(), thick * 0.5F, tall * 0.5F, length * 0.5F, u0, u0 + 0.25F, v0, v1, tint, alpha);
            pose.popPose();
        }
    }

    /** A box of half-sizes x (radial), y and z (tangent), its sides shaded so it reads as solid. */
    private static void cube(VertexConsumer c, Matrix4f m, float x, float y, float z, float u0, float u1, float v0, float v1, int tint, int alpha) {
        quad(c, m, x, -y, -z, x, -y, z, x, y, z, x, y, -z, u0, u1, v0, v1, tint, alpha, 0.85F);
        quad(c, m, -x, -y, z, -x, -y, -z, -x, y, -z, -x, y, z, u0, u1, v0, v1, tint, alpha, 0.7F);
        quad(c, m, -x, -y, -z, x, -y, -z, x, y, -z, -x, y, -z, u0, u1, v0, v1, tint, alpha, 0.75F);
        quad(c, m, x, -y, z, -x, -y, z, -x, y, z, x, y, z, u0, u1, v0, v1, tint, alpha, 0.75F);
        quad(c, m, -x, y, -z, x, y, -z, x, y, z, -x, y, z, u0, u1, v0, v1, tint, alpha, 1.0F);
        quad(c, m, -x, -y, z, x, -y, z, x, -y, -z, -x, -y, -z, u0, u1, v0, v1, tint, alpha, 0.55F);
    }

    private static void quad(VertexConsumer c, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3, float u0, float u1, float v0, float v1,
            int tint, int alpha, float shade) {
        int r = (int) (((tint >> 16) & 255) * shade);
        int g = (int) (((tint >> 8) & 255) * shade);
        int b = (int) ((tint & 255) * shade);
        c.addVertex(m, x0, y0, z0).setUv(u0, v1).setColor(r, g, b, alpha);
        c.addVertex(m, x1, y1, z1).setUv(u1, v1).setColor(r, g, b, alpha);
        c.addVertex(m, x2, y2, z2).setUv(u1, v0).setColor(r, g, b, alpha);
        c.addVertex(m, x3, y3, z3).setUv(u0, v0).setColor(r, g, b, alpha);
    }

    private static void debris(PoseStack pose, MultiBufferSource buffer, State state, int packedLight) {
        var blocks = Minecraft.getInstance().getBlockRenderer();
        for (int i = 0; i < state.debris.size(); i++) {
            BlockState block = state.debris.get(i);
            if (block.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            float[] at = state.debrisAt.get(i);
            pose.pushPose();
            pose.translate(at[0], at[1], at[2]);
            pose.mulPose(Axis.YP.rotationDegrees(at[3] + state.time * 9.0F));
            pose.mulPose(Axis.XP.rotationDegrees(at[3] * 0.5F + state.time * 6.0F));
            pose.scale(DEBRIS_SCALE, DEBRIS_SCALE, DEBRIS_SCALE);
            pose.translate(-0.5F, -0.5F, -0.5F);
            blocks.renderSingleBlock(block, pose, buffer, packedLight, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
    }

    public static final class State extends EntityRenderState {
        private float time;
        private float spin = (float) Cyclone.W0;
        private float height = 1.0F;
        private float shown;
        private float light = 1.0F;
        private double distance;
        private int stacks;
        private StormElement element = StormElement.DUST;
        private final List<BlockState> debris = new ArrayList<>();
        private final List<float[]> debrisAt = new ArrayList<>();
    }
}

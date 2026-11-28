package com.efkrdnz.magical.client.renderer.beast;

import com.efkrdnz.magical.beast.owl.RimeplumeRules;
import com.efkrdnz.magical.entity.beast.FaultLineEntity;
import com.efkrdnz.magical.entity.beast.IceSpikesEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The owl's ice: spikes of packed and blue ice thrust up out of the ground, leaning away from where
 * the owl stood, each rising as the nova's front or the beam reaches it ({@link
 * RimeplumeRules#iceSpike}), standing, and sinking back. Where each one stands, how tall and how it
 * leans is worked out once per entity and kept on it, every spike on its own column's ground.
 */
public class IceSpikesRenderer extends EntityRenderer<IceSpikesEntity, IceSpikesRenderer.State> {
    private static final int MOST = 360;
    private static final BlockState PACKED = Blocks.PACKED_ICE.defaultBlockState();
    private static final BlockState BLUE = Blocks.BLUE_ICE.defaultBlockState();

    /** Every spike: offset from the centre, ground height, when it is reached, size and lean. */
    private record Spikes(float[] x, float[] y, float[] z, float[] reached, float[] height, float[] thick,
                          float[] yaw, float[] lean, boolean[] blue, int count) {
    }

    public static final class State extends EntityRenderState {
        Spikes spikes;
        float age;
    }

    private final BlockRenderDispatcher blocks;

    public IceSpikesRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(IceSpikesEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        if (!(entity.clientSpikes instanceof Spikes)) {
            entity.clientSpikes = build(entity);
        }
        state.spikes = (Spikes) entity.clientSpikes;
        state.age = entity.age() + partialTick;
    }

    private static float hash(int seed, int i) {
        int h = seed * 0x9E3779B1 + i * 0x85EBCA77;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFF) / 65535.0F;
    }

    private static Spikes build(IceSpikesEntity entity) {
        float[] x = new float[MOST], y = new float[MOST], z = new float[MOST], reached = new float[MOST];
        float[] height = new float[MOST], thick = new float[MOST], yaw = new float[MOST], lean = new float[MOST];
        boolean[] blue = new boolean[MOST];
        int n = 0;
        int seed = entity.getId();
        float size = (float) Math.sqrt(Math.max(0.3F, entity.size()));
        double r = entity.radius();
        Level level = entity.level();
        if (entity.kind() == IceSpikesEntity.Kind.RING) {
            double step = Math.max(1.3, r / 8.0);
            for (double rho = 1.2; rho <= r && n < MOST; rho += step) {
                int around = Math.max(5, (int) Math.ceil(Math.PI * 2 * rho / (step * 1.15)));
                for (int k = 0; k < around && n < MOST; k++) {
                    int salt = n * 7 + 3;
                    double a = (k + hash(seed, salt) * 0.7) / around * Math.PI * 2;
                    double d = rho + (hash(seed, salt + 1) - 0.5) * step * 0.6;
                    double f = 1.0 - Math.sqrt(Math.max(0.0, 1.0 - Math.min(1.0, d / r)));
                    reached[n] = (float) (f * RimeplumeRules.NOVA_FRONT);
                    // Tallest near the middle, where the owl struck, and smaller out to the rim.
                    height[n] = size * (1.6F + 1.8F * hash(seed, salt + 2)) * (float) (1.3 - 0.6 * d / r);
                    place(entity, level, n, d, a, x, y, z, thick, yaw, lean, blue, seed, salt, size);
                    n++;
                }
            }
        } else {
            double arcRad = Math.toRadians(Math.abs(entity.arc()));
            double step = 0.9;
            int along = Math.max(2, (int) Math.ceil(arcRad * r / step));
            for (int k = 0; k <= along && n < MOST; k++) {
                for (int row = 0; row < 2 && n < MOST; row++) {
                    int salt = n * 7 + 5;
                    double t = (k + hash(seed, salt) * 0.5) / along;
                    double yawDeg = entity.angleFrom() + entity.arc() * Math.min(1.0, t);
                    // Minecraft's yaw: 0 is +Z, turning toward -X.
                    double a = Math.toRadians(yawDeg) + Math.PI / 2;
                    double d = r + (row == 0 ? -0.6 : 0.6) + (hash(seed, salt + 1) - 0.5) * 0.8;
                    reached[n] = (float) (Math.min(1.0, t) * entity.sweep());
                    height[n] = size * (1.5F + 1.6F * hash(seed, salt + 2));
                    place(entity, level, n, d, a, x, y, z, thick, yaw, lean, blue, seed, salt, size);
                    n++;
                }
            }
        }
        return new Spikes(x, y, z, reached, height, thick, yaw, lean, blue, n);
    }

    private static void place(IceSpikesEntity entity, Level level, int n, double d, double a, float[] x, float[] y, float[] z,
                              float[] thick, float[] yaw, float[] lean, boolean[] blue, int seed, int salt, float size) {
        double px = Math.cos(a) * d;
        double pz = Math.sin(a) * d;
        x[n] = (float) px;
        z[n] = (float) pz;
        y[n] = (float) (FaultLineEntity.groundY(level, entity.getX() + px, entity.getZ() + pz, entity.getY()) - entity.getY());
        thick[n] = size * (0.2F + 0.2F * hash(seed, salt + 3));
        // Leaning out, away from where the owl stood, so the ice reads as thrown up by what came down.
        yaw[n] = (float) Math.toDegrees(Math.atan2(px, pz));
        lean[n] = 6.0F + 14.0F * hash(seed, salt + 4);
        blue[n] = hash(seed, salt + 5) < 0.15F;
    }

    @Override
    protected AABB getBoundingBoxForCulling(IceSpikesEntity entity) {
        double r = entity.radius() + 3;
        return new AABB(entity.getX() - r, entity.getY() - 2, entity.getZ() - r, entity.getX() + r, entity.getY() + 5, entity.getZ() + r);
    }

    @Override
    public void render(State state, PoseStack pose, MultiBufferSource buffers, int light) {
        Spikes s = state.spikes;
        if (s == null) {
            return;
        }
        for (int i = 0; i < s.count(); i++) {
            float rise = (float) RimeplumeRules.iceSpike(state.age - s.reached()[i]);
            if (rise <= 0.01F) {
                continue;
            }
            pose.pushPose();
            pose.translate(s.x()[i], s.y()[i] - 0.2F, s.z()[i]);
            pose.mulPose(Axis.YP.rotationDegrees(s.yaw()[i]));
            pose.mulPose(Axis.XP.rotationDegrees(s.lean()[i]));
            pose.mulPose(Axis.YP.rotationDegrees(45.0F));
            float t = s.thick()[i];
            pose.scale(t, s.height()[i] * rise, t);
            pose.translate(-0.5F, 0.0F, -0.5F);
            blocks.renderSingleBlock(s.blue()[i] ? BLUE : PACKED, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(state, pose, buffers, light);
    }
}

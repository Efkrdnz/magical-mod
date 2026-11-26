package com.efkrdnz.magical.client.puppet;

import com.efkrdnz.magical.entity.puppet.GreatPuppetEntity;
import com.efkrdnz.magical.magic.kinesis.puppet.GiantPose;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Cell;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Part;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Great Puppet, every block of it drawn as itself: up out of the disc it was taken from as it gathers, then turned
 * with the part it is in as its strings work it. Once it has come down it is drawn no more; what is left of it is in the
 * world.
 */
public final class GreatPuppetRenderer extends EntityRenderer<GreatPuppetEntity, GreatPuppetRenderer.GiantState> {
    /** Of the gathering, how long the last block waits before it comes. */
    private static final double STAGGER = 22.0D;

    public static final class GiantState extends EntityRenderState {
        private GolemPlan plan;
        private List<BlockState> states = List.of();
        private GiantPose pose;
        private float yaw;
        private double t;
        private boolean isGone;
    }

    private final BlockRenderDispatcher blocks;

    public GreatPuppetRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
        this.shadowRadius = 0.0F;
    }

    @Override
    public GiantState createRenderState() {
        return new GiantState();
    }

    @Override
    public boolean shouldRender(GreatPuppetEntity giant, Frustum frustum, double x, double y, double z) {
        return giant.plan() != null && frustum.isVisible(giant.getBoundingBox().inflate(giant.tall(), giant.tall() * 1.5D, giant.tall()));
    }

    @Override
    public void extractRenderState(GreatPuppetEntity giant, GiantState state, float partial) {
        super.extractRenderState(giant, state, partial);
        state.plan = giant.plan();
        state.states = giant.states();
        state.t = giant.timelineTick() + partial;
        state.yaw = giant.facing();
        int down = giant.downAt();
        state.isGone = state.plan == null || down >= 0 && state.t - down >= GreatPuppetEntity.DOWN_LANDS;
        state.pose = state.isGone ? null : giant.pose(state.t);
    }

    @Override
    public void render(GiantState state, PoseStack pose, MultiBufferSource buffers, int light) {
        if (state.isGone || state.pose == null) {
            return;
        }
        Map<Part, Quaternionf> turns = turns(state.pose);
        List<Cell> cells = state.plan.cells();
        int count = Math.min(cells.size(), state.states.size());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        for (int i = 0; i < count; i++) {
            BlockState block = state.states.get(i);
            if (block.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            Cell cell = cells.get(i);
            Vec3 middle = new Vec3(cell.x() + 0.5D, cell.y() + 0.5D, cell.z() + 0.5D);
            Vec3 at = state.pose.place(cell.part(), middle);
            float spin = 0.0F;
            if (state.t < GreatPuppetEntity.GATHER) {
                // Up out of the disc: a block for its place, by the golden angle, the lowest first.
                double wait = cell.y() / Math.max(1.0D, state.plan.height()) * STAGGER;
                double u = Mth.clamp((state.t - wait) / (GreatPuppetEntity.GATHER - STAGGER), 0.0D, 1.0D);
                if (u <= 0.0D) {
                    continue;
                }
                u = u * u * (3.0D - 2.0D * u);
                double turn = i * 2.399963D;
                double r = GreatPuppetEntity.RADIUS * Math.sqrt((i + 0.5D) / count);
                Vec3 from = new Vec3(Math.cos(turn) * r, -0.5D, Math.sin(turn) * r);
                Vec3 arc = new Vec3(0.0D, Math.sin(Math.PI * u) * 3.0D, 0.0D);
                at = from.lerp(at, u).add(arc);
                spin = (float) ((1.0D - u) * 300.0D);
            }
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(turns.get(cell.part()));
            if (spin > 0.0F) {
                pose.mulPose(Axis.YP.rotationDegrees(spin));
                pose.mulPose(Axis.XP.rotationDegrees(spin * 0.6F));
            }
            pose.translate(-0.5D, -0.5D, -0.5D);
            blocks.renderSingleBlock(block, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(state, pose, buffers, light);
    }

    /** How each part is turned: from the way it was built to the way it points, then the whole of it leant. */
    private static Map<Part, Quaternionf> turns(GiantPose pose) {
        Map<Part, Quaternionf> turns = new EnumMap<>(Part.class);
        Quaternionf lean = new Quaternionf().rotationX((float) pose.lean());
        for (Part part : Part.values()) {
            GiantPose.Limb limb = pose.limbs().get(part);
            Quaternionf turn = new Quaternionf(lean);
            if (limb != null) {
                Vec3 rest = GiantPose.rest(part);
                turn.mul(new Quaternionf().rotationTo(new Vector3f((float) rest.x, (float) rest.y, (float) rest.z),
                        new Vector3f((float) limb.dir().x, (float) limb.dir().y, (float) limb.dir().z)));
            }
            turns.put(part, turn);
        }
        return turns;
    }
}

package com.efkrdnz.magical.client.renderer.fx.paint.custom;

import com.efkrdnz.magical.client.renderer.fx.FxBudget;
import com.efkrdnz.magical.client.renderer.fx.FxContext;
import com.efkrdnz.magical.client.renderer.fx.paint.CustomPainters;
import com.efkrdnz.magical.magic.apex.MassCodec;
import com.efkrdnz.magical.magic.visual.Silhouette;
import com.efkrdnz.magical.magic.visual.VisualProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * A mass of real blocks in flight - the ground an Event Horizon swallows - read off the effect's
 * synced data ({@link MassCodec}) and drawn through the block renderer at their offsets, turning at
 * the effect's spin. A glowing mass is full bright; any other takes the light of where it is.
 */
public final class MassPainters {
    private MassPainters() {}

    public static void register() {
        CustomPainters.register("block_mass", MassPainters::mass);
    }

    public static void mass(FxContext ctx, VisualProfile profile, Silhouette s) {
        CompoundTag data = ctx.data;
        Level level = Minecraft.getInstance().level;
        if (data == null || level == null) {
            return;
        }
        int light = data.getBoolean(MassCodec.GLOW) ? LightTexture.FULL_BRIGHT : LevelRenderer.getLightColor(level, BlockPos.containing(ctx.origin));
        FxBudget.countQuads(drawMass(ctx.pose, ctx.buffers, data, light, ctx.age) * 6);
    }

    /**
     * Draws a mass of real blocks from {@link MassCodec} data at the pose's origin, turning at its
     * spin; returns how many blocks it drew. Shared with Final Judgement, whose masses ride its beam.
     */
    public static int drawMass(PoseStack pose, MultiBufferSource buffers, CompoundTag data, int light, float age) {
        int[] states = data.getIntArray(MassCodec.STATES);
        int[] offsets = data.getIntArray(MassCodec.OFFSETS);
        if (states.length == 0 || offsets.length != states.length) {
            return 0;
        }
        float scale = data.contains(MassCodec.SCALE) ? data.getFloat(MassCodec.SCALE) : 1.0F;
        float spin = data.getFloat(MassCodec.SPIN);
        pose.pushPose();
        if (spin != 0.0F) {
            pose.mulPose(Axis.YP.rotationDegrees(age * spin));
            pose.mulPose(Axis.XP.rotationDegrees(age * spin * 0.6F));
        }
        pose.scale(scale, scale, scale);
        for (int i = 0; i < states.length; i++) {
            BlockState state = Block.stateById(states[i]);
            if (state.isAir()) {
                continue;
            }
            int[] o = MassCodec.unpack(offsets[i]);
            pose.pushPose();
            pose.translate(o[0] - 0.5F, o[1] - 0.5F, o[2] - 0.5F);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
        pose.popPose();
        return states.length;
    }
}

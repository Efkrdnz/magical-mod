package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.finish.Anatomy;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A little block of what is inside, where a body has come open: {@code size.y} along {@code axis}. */
record Core(BlockState state, Vec3 at, Vec3 axis, Vec3 size) {
    Core turned(double yaw) {
        return new Core(state, Anatomy.turned(at, yaw), Anatomy.turned(axis, yaw), size);
    }

    Core moved(Vec3 by) {
        return new Core(state, at.add(by), axis, size);
    }

    void draw(PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), axis.toVector3f()));
        pose.scale((float) size.x, (float) size.y, (float) size.z);
        pose.translate(-0.5F, -0.5F, -0.5F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
